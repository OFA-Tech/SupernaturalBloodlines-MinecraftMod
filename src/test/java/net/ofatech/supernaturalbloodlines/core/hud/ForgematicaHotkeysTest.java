package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Forgematica's and its printer's hotkeys (MaFgLib configs, docs/compat/other-mods-audit.md section C) and which of them we turn off: the main menu,
 * and every hotkey whose default lands on a key the owner's pack or we bind (owner decision 2026-12-20).
 */
class ForgematicaHotkeysTest {
    /** Our keys' default names, by GLFW code (HudKeyDefaults has the codes, the pack snapshot has names). */
    private static final Map<Integer, String> OUR_NAMES = Map.of(HudKeyDefaults.GLFW_R, "key.keyboard.r", HudKeyDefaults.GLFW_F, "key.keyboard.f",
            HudKeyDefaults.GLFW_V, "key.keyboard.v", HudKeyDefaults.GLFW_Z, "key.keyboard.z", HudKeyDefaults.GLFW_X, "key.keyboard.x",
            HudKeyDefaults.GLFW_C, "key.keyboard.c", HudKeyDefaults.GLFW_CAPS_LOCK, "key.keyboard.caps.lock", HudKeyDefaults.GLFW_HOME, "key.keyboard.home",
            HudKeyDefaults.GLFW_G, "key.keyboard.g", HudKeyDefaults.GLFW_K, "key.keyboard.k");

    /** Hotkey name -> default, from the pack key list. */
    static Map<String, String> hotkeys() throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        for (String line : read("/plan23/pack-key-ids.txt")) {
            if (line.startsWith("malilib:litematica.")) {
                String[] p = line.trim().split(" ");
                assertEquals(3, p.length, "a malilib row is: id, jar, default: " + line);
                out.put(p[0].substring("malilib:litematica.".length()), p[2]);
            }
        }
        return out;
    }

    /** The keys bound in the owner's pack (pack-bound-keys.txt) plus our defaults, as vanilla key names. */
    static Set<String> bound() throws IOException {
        Set<String> out = new HashSet<>();
        for (String line : read("/plan23/pack-bound-keys.txt")) {
            if (!line.isBlank() && !line.startsWith("#")) {
                out.add(line.trim().split(" ")[1].split(":")[0]);
            }
        }
        assertTrue(out.size() > 50, "the pack's bound keys did not load");
        for (HudKeyDefaults.Key k : HudKeyDefaults.ALL) {
            assertTrue(OUR_NAMES.containsKey(k.glfwKey()), k.id() + " has a default this test cannot name: add it");
            out.add(OUR_NAMES.get(k.glfwKey()));
        }
        return out;
    }

    /** A MaFgLib storage string (M,PAGE_UP) as vanilla key names (key.keyboard.m, key.keyboard.page.up); mouse buttons as key.mouse.*. */
    static List<String> vanillaNames(String malilib) {
        if (malilib.equals("-")) {
            return List.of();
        }
        return Arrays.stream(malilib.split(",")).map(n -> n.startsWith("BUTTON_") ? "key.mouse." + n.substring(7)
                : "key.keyboard." + n.toLowerCase().replace("kp_", "keypad_").replace('_', '.')).toList();
    }

    private static List<String> read(String resource) throws IOException {
        try (InputStream in = ForgematicaHotkeysTest.class.getResourceAsStream(resource)) {
            assertTrue(in != null, resource + " is missing");
            return List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n"));
        }
    }

    @Test
    void theListHasEveryHotkeyOfBothJars() throws IOException {
        Map<String, String> keys = hotkeys();
        assertEquals(80, keys.size(), "78 Forgematica hotkeys and the printer's 2");
        assertEquals("M", keys.get("openGuiMainMenu"));
        assertEquals("M,C", keys.get("openGuiSettings"));
        assertEquals("V", keys.get("print"));
        assertEquals("CAPS_LOCK", keys.get("togglePrintingMode"));
    }

    @Test
    void theClearedDefaultsAreTheMainMenuAndTheClashesWithThePackAndOurs() throws IOException {
        Set<String> bound = bound();
        Set<String> cleared = new TreeSet<>();
        hotkeys().forEach((name, def) -> {
            if (ForgematicaClashes.turnOff(name, vanillaNames(def), bound)) {
                cleared.add(name);
            }
        });
        // a new clash (a new default, or a pack key moved) fails here: check it against the audit, section C, and update both
        assertEquals(new TreeSet<>(Set.of("openGuiMainMenu",
                // M is Xaero's World Map
                "addSelectionBox", "layerModeNext", "layerModePrevious", "openGuiMaterialList", "openGuiSchematicPlacements", "openGuiSchematicVerifier",
                "openGuiSelectionManager", "openGuiSettings", "pickBlockToggle", "rerenderSchematic", "selectionModeCycle", "toggleAllRendering",
                "toggleSchematicRendering", "toolEnabledToggle",
                // S is walk back
                "saveAreaAsSchematicToFile",
                // V is our slot 3, Caps Lock our HUD mode key
                "print", "togglePrintingMode")), cleared);
    }

    @Test
    void theKeptDefaultsAreFreeKeysHeldModifiersAndMouseButtons() throws IOException {
        Set<String> bound = bound();
        Map<String, String> freeKeys = new LinkedHashMap<>();
        hotkeys().forEach((name, def) -> {
            if (!def.equals("-") && !ForgematicaClashes.turnOff(name, vanillaNames(def), bound)
                    && !def.startsWith("BUTTON_") && !def.matches("(LEFT|RIGHT)_(CONTROL|ALT|SHIFT)")) {
                freeKeys.put(name, def);
            }
        });
        // kept besides these: the tool's mouse buttons and the modifiers held with it (they act only while the tool is held)
        assertEquals(Map.of("renderInfoOverlay", "I", "layerNext", "PAGE_UP", "layerPrevious", "PAGE_DOWN", "openGuiAreaSettings", "KP_MULTIPLY",
                "openGuiPlacementSettings", "KP_SUBTRACT"), freeKeys, "free keys kept");
    }
}
