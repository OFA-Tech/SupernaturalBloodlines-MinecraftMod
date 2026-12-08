package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudKeys;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Opening Infinity Stones' own wheel screen from ours (client only, by reflection, his mod unchanged, nothing of it copied): the wheel choice {@code INFINITY} (our wheel key
 * opens it) and the Infinity Stones category of our wheel (selecting it closes ours and opens his). His screen is hold-to-open and reads his own wheel key to know when it is
 * released; while his screen is open from ours it reads our key ({@link KeyLoan}), and gets its own back when the screen is no longer the open one. If his classes are not
 * what we read, one warning, and our own wheel stays.
 */
public final class InfinityWheel {
    private static final String ROOT = "com.infinitystones.tensura.client.wheel.";
    private static final KeyLoan LOAN = new KeyLoan();

    @Nullable
    private static Boolean usable;
    @Nullable
    private static Constructor<?> screenConstructor;
    @Nullable
    private static KeyMapping theirKey;
    @Nullable
    private static Screen open;
    @Nullable
    private static java.lang.reflect.Method onWheelKey;

    private InfinityWheel() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (open != null && Minecraft.getInstance().screen != open) {
                giveBack();
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> giveBack());
    }

    /** Whether the wheel key opens Infinity's wheel now: the choice, his mod, and his screen readable ({@link WheelChoice#opensInfinity}). */
    public static boolean chosen() {
        WheelChoice choice = HudClientConfig.wheelChoice();
        boolean loaded = ModList.get().isLoaded(InfinityCompat.MOD);
        return WheelChoice.opensInfinity(choice, loaded, choice == WheelChoice.INFINITY && loaded && screenReadable());
    }

    /** Opens his wheel from our key, true when it opened (false: the caller opens ours). */
    public static boolean open(Minecraft mc) {
        return chosen() && (hisKeyConsumed(mc) || show(mc, true));
    }

    /**
     * What his own key does before it opens his wheel ({@code GatherClient.onWheelKey}): with no stone carried it prays, and while the player is locked in a gathering it does
     * nothing. His key is hidden here (ours opens his wheel), so the same call is made on our key, or a player with no stone could never pray. A version without it opens the wheel.
     */
    private static boolean hisKeyConsumed(Minecraft mc) {
        if (onWheelKey == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(onWheelKey.invoke(null, mc));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * Opens his wheel from the Infinity Stones category of ours, which closes ours. Still holding our wheel key: his screen reads that key (lent to it) and closes when it is let
     * go. Not holding it (a click, or the key was let go over the category): his screen is told its opening key is already up, so it stays open until closed and is not taken
     * for a tap of the key (which would repeat his last power).
     */
    public static boolean openFromCategory(Minecraft mc) {
        return readable() && show(mc, false);
    }

    private static boolean show(Minecraft mc, boolean ourKeyOpened) {
        try {
            Screen screen = (Screen) screenConstructor.newInstance();
            if (ourKeyOpened || physicallyDown(mc, HudKeys.WHEEL)) {
                LOAN.lend(theirKey, HudKeys.WHEEL.getKey());
                open = screen;
            } else {
                Field held = screen.getClass().getDeclaredField("openKeyHeld");
                held.setAccessible(true);
                held.setBoolean(screen, false);
            }
            mc.setScreen(screen);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            giveBack();
            usable = false;
            SupernaturalBloodlines.LOGGER.warn("Infinity's wheel could not be opened from our wheel, ours stays: {}", e.toString());
            return false;
        }
    }

    /** Whether the key is down on the keyboard or mouse itself: while a screen is open the game's own down state is cleared. */
    private static boolean physicallyDown(Minecraft mc, KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        long window = mc.getWindow().getWindow();
        if (key.getType() == InputConstants.Type.KEYSYM) {
            return InputConstants.isKeyDown(window, key.getValue());
        }
        return key.getType() == InputConstants.Type.MOUSE && GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
    }

    private static void giveBack() {
        open = null;
        LOAN.giveBack();
    }

    /** His mod is there and his wheel screen is the shape we read. */
    public static boolean readable() {
        return ModList.get().isLoaded(InfinityCompat.MOD) && screenReadable();
    }

    private static boolean screenReadable() {
        if (usable == null) {
            usable = false;
            try {
                Class<?> screen = Class.forName(ROOT + "WheelScreen");
                Object key = Class.forName(ROOT + "WheelKeys").getField("WHEEL").get(null);
                if (Screen.class.isAssignableFrom(screen) && key instanceof KeyMapping mapping) {
                    screenConstructor = screen.getConstructor();
                    theirKey = mapping;
                    usable = true;
                    try {
                        onWheelKey = Class.forName("com.infinitystones.tensura.skill.ability.extra.space.client.GatherClient").getMethod("onWheelKey", Minecraft.class);
                    } catch (ReflectiveOperationException | RuntimeException | LinkageError older) {
                        onWheelKey = null; // an Infinity without the prayer: his key only opens the wheel
                    }
                } else {
                    SupernaturalBloodlines.LOGGER.warn("Infinity's wheel is not the shape we read (a Screen and a wheel KeyMapping), our wheel opens instead");
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Infinity's wheel is not there as we read it, our wheel opens instead: {}", e.toString());
            }
        }
        return usable;
    }
}
