package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Forgematica's and its printer's hotkeys live in MaFgLib's own config, not in Key Binds, so our cover cannot free them (docs/compat/other-mods-audit.md,
 * section C). This pins which of their single-key defaults land on one of our keys: a new clash fails here by name, and the two known ones stay
 * written down until the owner moves them.
 */
class ForgematicaHotkeysTest {
    /** malilib key names (fi.dy.masa.malilib.hotkeys.KeyCodes) of the single-key defaults in the list, as GLFW codes. */
    private static final Map<String, Integer> GLFW = Map.ofEntries(Map.entry("M", 77), Map.entry("I", 73), Map.entry("V", 86), Map.entry("CAPS_LOCK", 280),
            Map.entry("PAGE_UP", 266), Map.entry("PAGE_DOWN", 267), Map.entry("KP_MULTIPLY", 332), Map.entry("KP_SUBTRACT", 333), Map.entry("RIGHT_CONTROL", 345),
            Map.entry("LEFT_CONTROL", 341), Map.entry("LEFT_ALT", 342), Map.entry("LEFT_SHIFT", 340));

    /** Hotkey name -> default, from the pack key list. */
    static Map<String, String> hotkeys() throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        try (InputStream in = ForgematicaHotkeysTest.class.getResourceAsStream("/plan23/pack-key-ids.txt")) {
            assertTrue(in != null, "the pack key list is missing");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (line.startsWith("malilib:litematica.")) {
                    String[] p = line.trim().split(" ");
                    assertEquals(3, p.length, "a malilib row is: id, jar, default: " + line);
                    out.put(p[0].substring("malilib:litematica.".length()), p[2]);
                }
            }
        }
        return out;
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
    void onlyThePrintersTwoKeysLandOnOneOfOurs() throws IOException {
        Set<String> clash = new TreeSet<>();
        hotkeys().forEach((name, def) -> {
            if (def.equals("-") || def.contains(",") || def.startsWith("BUTTON_")) {
                return; // unbound, a combo (needs its first key held) or a mouse button
            }
            Integer code = GLFW.get(def);
            assertTrue(code != null, name + " has the default " + def + ", which this test cannot read: add its GLFW code");
            for (HudKeyDefaults.Key ours : HudKeyDefaults.ALL) {
                if (ours.glfwKey() == code && ours.modifier().equals("NONE")) {
                    clash.add(name + " vs " + ours.id());
                }
            }
        });
        // known and left as they are: they are MaFgLib hotkeys, which we neither hide nor rewrite (owner question in the audit)
        assertEquals(Set.of("print vs key.supernaturalbloodlines.slot_3", "togglePrintingMode vs key.supernaturalbloodlines.hud_mode"), clash);
    }
}
