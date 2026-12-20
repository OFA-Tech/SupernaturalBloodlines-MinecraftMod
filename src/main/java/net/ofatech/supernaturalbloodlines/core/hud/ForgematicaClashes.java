package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.List;
import java.util.Set;

/**
 * Which Forgematica hotkeys (MaFgLib configs) we turn off at each client start (owner decision 2026-12-20, docs/compat/other-mods-audit.md section C):
 * the main menu, whose only way in is our hub badge, and every hotkey with a key that a key mapping is bound to (the pack's or ours). Keys are vanilla
 * key names ({@code key.keyboard.m}). The modifiers held with the schematic tool and the tool's mouse buttons never count: they act only while the tool
 * is held.
 */
public final class ForgematicaClashes {
    public static final String MAIN_MENU = "openGuiMainMenu";
    private static final Set<String> HELD = Set.of("key.keyboard.left.control", "key.keyboard.right.control", "key.keyboard.left.alt",
            "key.keyboard.right.alt", "key.keyboard.left.shift", "key.keyboard.right.shift");

    private ForgematicaClashes() {
    }

    public static boolean turnOff(String hotkey, List<String> keys, Set<String> bound) {
        if (keys.isEmpty()) {
            return false;
        }
        if (hotkey.equals(MAIN_MENU)) {
            return true;
        }
        return keys.stream().anyMatch(k -> !k.startsWith("key.mouse.") && !HELD.contains(k) && bound.contains(k));
    }
}
