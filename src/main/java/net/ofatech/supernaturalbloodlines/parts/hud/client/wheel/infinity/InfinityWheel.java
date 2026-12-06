package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import java.lang.reflect.Constructor;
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

/**
 * The wheel choice {@code INFINITY}: our wheel key opens Infinity Stones' own wheel screen (client only, by reflection, his mod unchanged, nothing of it copied). His screen
 * is hold-to-open and reads his own wheel key to know when it is released; his key is hidden, so while his screen is open from ours it reads our key
 * ({@link KeyLoan}), and gets its own back when the screen is no longer the open one. If his classes are not what we read, one warning, and our own wheel opens.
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
        if (!chosen()) {
            return false;
        }
        try {
            Screen screen = (Screen) screenConstructor.newInstance();
            LOAN.lend(theirKey, HudKeys.WHEEL.getKey());
            open = screen;
            mc.setScreen(screen);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            giveBack();
            usable = false;
            SupernaturalBloodlines.LOGGER.warn("Infinity's wheel could not be opened from our key, our wheel opens instead: {}", e.toString());
            return false;
        }
    }

    private static void giveBack() {
        open = null;
        LOAN.giveBack();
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
