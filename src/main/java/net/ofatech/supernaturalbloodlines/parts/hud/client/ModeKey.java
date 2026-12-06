package net.ofatech.supernaturalbloodlines.parts.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.ofatech.supernaturalbloodlines.core.hud.ModeKeyRule;
import net.ofatech.supernaturalbloodlines.core.hud.ModeKeyRule.Bind;
import org.jetbrains.annotations.Nullable;

/**
 * Whether the player is holding the key that changes a Tensura skill's mode: their binding of Tensura's own "next ability mode" and "previous ability mode"
 * keys, found by name in the game's options (so this links nothing of Tensura and answers with the Alt fallback when Tensura is not there). The key's state is
 * read from the keyboard, not from the mapping: a mapping with no modifier of its own does not report itself held while Shift is ({@link HudInput}).
 * The rules are {@link ModeKeyRule}.
 */
public final class ModeKey {
    static final String NEXT = "tensura.keybinding.next_mode";
    static final String PREVIOUS = "tensura.keybinding.previous_mode";
    private static final int LEFT_ALT = 342;
    private static final int RIGHT_ALT = 346;

    private static KeyMapping next;
    private static KeyMapping previous;

    private ModeKey() {
    }

    public static boolean nextHeld() {
        Minecraft mc = Minecraft.getInstance();
        look(mc);
        return ModeKeyRule.next(bind(next), down(mc, next), Screen.hasAltDown());
    }

    public static boolean previousHeld() {
        Minecraft mc = Minecraft.getInstance();
        look(mc);
        return ModeKeyRule.previous(bind(previous), down(mc, previous), Screen.hasAltDown());
    }

    /** Either mode key: what makes the slot keys reach through Shift, and what shows the modes. */
    public static boolean anyHeld() {
        return nextHeld() || previousHeld();
    }

    private static void look(Minecraft mc) {
        if ((next != null && previous != null) || mc.options == null) {
            return;
        }
        for (KeyMapping km : mc.options.keyMappings) {
            if (NEXT.equals(km.getName())) {
                next = km;
            } else if (PREVIOUS.equals(km.getName())) {
                previous = km;
            }
        }
    }

    static Bind bind(@Nullable KeyMapping km) {
        if (km == null || km.isUnbound()) {
            return Bind.UNBOUND;
        }
        InputConstants.Key key = km.getKey();
        boolean alt = key.getType() == InputConstants.Type.KEYSYM && (key.getValue() == LEFT_ALT || key.getValue() == RIGHT_ALT) && km.getKeyModifier() == KeyModifier.NONE;
        return alt ? Bind.ALT : Bind.OTHER;
    }

    private static boolean down(Minecraft mc, @Nullable KeyMapping km) {
        return km != null && HudInput.physicallyDown(mc, km);
    }
}
