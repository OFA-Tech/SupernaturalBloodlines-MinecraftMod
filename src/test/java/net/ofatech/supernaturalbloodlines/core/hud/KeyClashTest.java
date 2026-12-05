package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** No key that stays visible in Controls has the default of one of our six slot keys. */
class KeyClashTest {
    /** The defaults of the other mods' keys that matter (GLFW codes), as the pack's mods ship them (research note P10, P11). */
    private static final Map<String, Integer> DEFAULTS = Map.of(
            "tensura.keybinding.main_gui", 66,
            "tensura.keybinding.name", 78,
            "tensura.keybinding.dodge", HudKeyDefaults.GLFW_V,
            "keys.vampirism.select_ammo", HudKeyDefaults.GLFW_C,
            "tensura.keybinding.next_mode", HudKeyDefaults.GLFW_LEFT_ALT);

    private static Set<String> everything() {
        Set<String> all = new java.util.HashSet<>(KeyPlan.MENU);
        all.addAll(KeyPlan.CONTEXT);
        all.addAll(KeyPlan.DEBUG);
        return all;
    }

    @Test
    void theClashesTheOwnerNamedAreCoveredKeys() {
        List<String> covered = KeyPlan.covered(everything());
        assertTrue(covered.contains("tensura.keybinding.dodge"), "Tensura's dodge (V) clashes with slot 3");
        assertTrue(covered.contains("keys.vampirism.select_ammo"), "Vampirism's select ammo (C) clashes with slot 6");
    }

    @Test
    void noVisibleKeyHasTheDefaultOfASlotKey() {
        List<String> covered = KeyPlan.covered(everything());
        List<String> clash = new ArrayList<>();
        for (var slot : HudKeyDefaults.SLOTS) {
            DEFAULTS.forEach((id, code) -> {
                if (code == slot.glfwKey() && slot.modifier().equals("NONE") && !covered.contains(id)) {
                    clash.add(id + " vs " + slot.id());
                }
            });
        }
        assertEquals(List.of(), clash);
    }
}
