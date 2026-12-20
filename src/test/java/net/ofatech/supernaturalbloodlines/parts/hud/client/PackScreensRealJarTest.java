package net.ofatech.supernaturalbloodlines.parts.hud.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.ChunkPos;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * The classes, constructors and methods {@link PackScreens} calls are in the pack's real jars, and every key the audited badges hide is a key those jars
 * register. {@code -PpackMods=<mods folder>} says where the jars are and makes a missing one a failure; without it the owner's client instance is tried and
 * a machine without it (CI) skips, as the Infinity Stones real-jar tests do.
 */
class PackScreensRealJarTest {
    private static final String DEFAULT = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";

    private static File mods() {
        String given = System.getProperty("pack.mods");
        File dir = new File(given != null ? given : DEFAULT);
        if (Boolean.getBoolean("pack.mods.required")) {
            assertTrue(dir.isDirectory(), "-PpackMods points at " + dir + ", which is not a folder");
        } else {
            Assumptions.assumeTrue(dir.isDirectory(), "no pack mods folder here");
        }
        return dir;
    }

    private static File jar(String prefix) {
        File[] hits = mods().listFiles((d, n) -> n.startsWith(prefix) && n.endsWith(".jar"));
        assertTrue(hits != null && hits.length == 1, "one jar named " + prefix + "*.jar in the mods folder: " + (hits == null ? "none" : Arrays.toString(hits)));
        return hits[0];
    }

    private static ClassLoader loader(String... prefixes) throws IOException {
        List<URL> urls = new ArrayList<>();
        for (String p : prefixes) {
            urls.add(jar(p).toURI().toURL());
        }
        return new URLClassLoader(urls.toArray(URL[]::new), PackScreensRealJarTest.class.getClassLoader());
    }

    private static Class<?> cls(ClassLoader l, String name) throws ClassNotFoundException {
        return Class.forName(name, false, l);
    }

    private static void screenCtor(String jarPrefix, String name, Class<?>... params) throws Exception {
        Class<?> c = cls(loader(jarPrefix), name);
        assertTrue(Screen.class.isAssignableFrom(c), name + " is not a screen");
        c.getConstructor(params);
    }

    @Test
    void infinityCodexAndControlPanelAreNoArgumentScreens() throws Exception {
        screenCtor("infinity-stones-tensura-", PackScreens.INFINITY_CODEX);
        screenCtor("infinity-stones-tensura-", PackScreens.INFINITY_PANEL);
    }

    @Test
    void justEnoughStructuresBrowserAndItsCommandOnlyFlag() throws Exception {
        ClassLoader l = loader("JustEnoughStructures-");
        screenCtor("JustEnoughStructures-", PackScreens.JES_SCREEN);
        assertEquals(boolean.class, cls(l, PackScreens.JES_STATE).getMethod("isCommandOnly").getReturnType());
    }

    @Test
    void betterModListAndOreExcavationScreens() throws Exception {
        screenCtor("better_modlist-", PackScreens.MOD_MENU, Screen.class);
        screenCtor("OreExcavation-", PackScreens.ORE_SHAPES);
    }

    @Test
    void chunkLoadersMapScreenItsWrapperAndItsConfigSwitch() throws Exception {
        ClassLoader l = loader("chunkloaders-", "supermartijn642corelib-");
        Class<?> widget = cls(l, PackScreens.WIDGET);
        assertTrue(widget.isAssignableFrom(cls(l, PackScreens.CHUNK_SCREEN)));
        cls(l, PackScreens.CHUNK_SCREEN).getConstructor(ChunkPos.class, UUID.class, int.class, int.class, int.class);
        assertTrue(Screen.class.isAssignableFrom(cls(l, PackScreens.WIDGET_SCREEN).getMethod("of", widget).getReturnType()));
        Field f = cls(l, PackScreens.CHUNK_CONFIG).getField("canPlayersUseMap");
        assertTrue(Modifier.isStatic(f.getModifiers()) && f.getType() == Supplier.class);
    }

    @Test
    void xaerosWaypointMenuIsAKeyFunctionWithAPress() throws Exception {
        ClassLoader l = loader("xaerominimap-");
        Field f = cls(l, PackScreens.XAERO_FUNCTIONS).getField("WAYPOINT_MENU");
        assertTrue(Modifier.isStatic(f.getModifiers()));
        assertEquals(cls(l, PackScreens.XAERO_FUNCTION), f.getType());
        cls(l, PackScreens.XAERO_FUNCTION).getMethod("onPress");
    }

    @Test
    void bothOpenPartiesAndClaimsBuildsHaveTheirMenus() throws Exception {
        for (String prefix : List.of("open-parties-and-claims-", "opac-team-claims-")) {
            screenCtor(prefix, PackScreens.OPAC_MAIN, Screen.class, Screen.class);
            screenCtor(prefix, PackScreens.OPAC_PARTY, Screen.class, Screen.class);
        }
        // the Team Claims build opens its tabbed hub from both its keys, as its tick handler does
        cls(loader("opac-team-claims-"), PackScreens.OPAC_HUB).getMethod("openLast", Minecraft.class, Screen.class, Screen.class);
        try {
            cls(loader("open-parties-and-claims-"), PackScreens.OPAC_HUB);
            throw new AssertionError("plain Open Parties and Claims has the Team Claims hub: the build test in PackScreens.opacTeam() no longer tells them apart");
        } catch (ClassNotFoundException expected) {
            // plain build
        }
    }

    /**
     * Forgematica's main menu is {@code new GuiMainMenu()}, as its main menu hotkey makes it; neither jar registers a vanilla key, so every hotkey is
     * MaFgLib's (left visible); the printer has no screen of its own (its options are a tab of Forgematica's config screen), so it gets no badge; and every
     * hotkey row of the pack key list is in its jar with its default.
     */
    @Test
    void forgematicaMenuItsMalilibHotkeysAndThePrinterWithoutAScreen() throws Exception {
        ClassLoader l = loader("forgematica-", "mafglib-", "NeoForgematicaPrinter-");
        Class<?> menu = cls(l, PackScreens.LITEMATICA_MENU);
        assertTrue(Screen.class.isAssignableFrom(menu), "GuiMainMenu is not a screen");
        menu.getConstructor();
        try (ZipFile z = new ZipFile(jar("forgematica-"))) {
            byte[] callbacks = z.getInputStream(z.getEntry("fi/dy/masa/litematica/event/KeyCallbacks$KeyCallbackHotkeys.class")).readAllBytes();
            assertTrue(has(callbacks, "OPEN_GUI_MAIN_MENU") && has(callbacks, "fi/dy/masa/litematica/gui/GuiMainMenu"), "the main menu hotkey no longer makes GuiMainMenu");
        }
        for (String prefix : List.of("forgematica-", "mafglib-", "NeoForgematicaPrinter-")) {
            try (ZipFile z = new ZipFile(jar(prefix))) {
                // they read vanilla keys (use, attack) but register none: a key reaches Key Binds only through this event
                assertTrue(!contains(z, "net/neoforged/neoforge/client/event/RegisterKeyMappingsEvent", true),
                        prefix + " registers a vanilla key now: hide it through Key Binds like the others");
            }
        }
        try (ZipFile z = new ZipFile(jar("NeoForgematicaPrinter-"))) {
            for (ZipEntry en : java.util.Collections.list(z.entries())) {
                String n = en.getName();
                if (n.endsWith(".class") && !n.contains("/mixin/")) {
                    Class<?> c = cls(l, n.substring(0, n.length() - 6).replace('/', '.'));
                    assertTrue(!Screen.class.isAssignableFrom(c), n + " is a screen: the printer has its own settings screen now, give it a badge");
                }
            }
        }
        Map<String, String> rows = new java.util.LinkedHashMap<>();
        for (String line : SourceTree.read("src/test/resources/plan23/pack-key-ids.txt").split("\n")) {
            if (line.startsWith("malilib:litematica.")) {
                rows.put(line.trim(), line.trim().split(" ")[1]);
            }
        }
        int lite = 0;
        int printer = 0;
        for (var row : rows.entrySet()) {
            String[] p = row.getKey().split(" ");
            boolean isPrinter = row.getValue().startsWith("NeoForgematicaPrinter-");
            String hotkeys = isPrinter ? "me/aleksilassila/litematica/printer/config/Hotkeys.class" : "fi/dy/masa/litematica/config/Hotkeys.class";
            try (ZipFile z = new ZipFile(jar(isPrinter ? "NeoForgematicaPrinter-" : "forgematica-"))) {
                byte[] data = z.getInputStream(z.getEntry(hotkeys)).readAllBytes();
                // shortcut: the default is checked to be a string of the class, not tied to its own hotkey; a swap between two hotkeys would pass
                assertTrue(has(data, p[0].substring("malilib:litematica.".length())), p[0] + " is not a hotkey of " + row.getValue());
                assertTrue(p[2].equals("-") || has(data, p[2]), p[0] + "'s default " + p[2] + " is not in " + row.getValue());
            }
            if (isPrinter) {
                printer++;
            } else {
                lite++;
            }
        }
        Class<?> hotkey = cls(l, "fi.dy.masa.malilib.config.options.ConfigHotkey");
        assertEquals(hotkeyFields(cls(l, "fi.dy.masa.litematica.config.Hotkeys"), hotkey), lite, "Forgematica's hotkeys and the pack key list differ");
        assertEquals(hotkeyFields(cls(l, "me.aleksilassila.litematica.printer.config.Hotkeys"), hotkey), printer, "the printer's hotkeys and the pack key list differ");
    }

    /**
     * The turn-off runs on the real hotkeys of both jars, against the keys the owner's pack binds and ours: the main menu and every clashing default end
     * up empty, everything else keeps its default, and the set is the one the audit names (a new clash in a later Forgematica fails here).
     */
    @Test
    @SuppressWarnings("unchecked")
    void forgematicaClashesAreTurnedOffThroughMafgLibAndTheRestKeepTheirDefaults() throws Exception {
        ClassLoader l = loader("forgematica-", "mafglib-", "NeoForgematicaPrinter-");
        java.util.Set<String> bound = new java.util.HashSet<>();
        for (String line : SourceTree.read("src/test/resources/plan23/pack-bound-keys.txt").split("\n")) {
            if (!line.isBlank() && !line.startsWith("#")) {
                bound.add(line.trim().split(" ")[1].split(":")[0]);
            }
        }
        for (var k : net.ofatech.supernaturalbloodlines.core.hud.HudKeyDefaults.ALL) {
            bound.add(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(k.glfwKey()).getName());
        }
        List<Object> hotkeys = ForgematicaHotkeys.all(l);
        assertEquals(80, hotkeys.size(), "Forgematica's 78 hotkeys and the printer's 2");
        java.util.Set<String> off = new java.util.TreeSet<>(ForgematicaHotkeys.turnOff(l, bound));
        assertEquals(new java.util.TreeSet<>(List.of("openGuiMainMenu", "addSelectionBox", "layerModeNext", "layerModePrevious", "openGuiMaterialList",
                "openGuiSchematicPlacements", "openGuiSchematicVerifier", "openGuiSelectionManager", "openGuiSettings", "pickBlockToggle", "rerenderSchematic",
                "selectionModeCycle", "toggleAllRendering", "toggleSchematicRendering", "toolEnabledToggle", "saveAreaAsSchematicToFile", "print",
                "togglePrintingMode")), off, "turned off: a new clash? check it against the audit, section C");
        for (Object h : hotkeys) {
            String name = (String) h.getClass().getMethod("getName").invoke(h);
            String value = (String) h.getClass().getMethod("getStringValue").invoke(h);
            Object keybind = h.getClass().getMethod("getKeybind").invoke(h);
            List<Integer> keys = (List<Integer>) keybind.getClass().getMethod("getKeys").invoke(keybind);
            if (off.contains(name)) {
                assertEquals("", value, name + " still has a bind");
                assertTrue(keys.isEmpty(), name + "'s keybind still holds keys");
            } else {
                assertEquals(h.getClass().getMethod("getDefaultStringValue").invoke(h), value, name + " lost its default");
            }
        }
        assertEquals(List.of(), ForgematicaHotkeys.turnOff(l, bound), "a second start turns off nothing more");
    }

    private static long hotkeyFields(Class<?> owner, Class<?> type) {
        return Arrays.stream(owner.getDeclaredFields()).filter(f -> Modifier.isStatic(f.getModifiers()) && f.getType() == type).count();
    }

    private static boolean has(byte[] data, String text) {
        return new String(data, StandardCharsets.ISO_8859_1).contains(text);
    }

    /** The mods opened through NeoForge's config screen factory: their mod id is ours, and the jar registers a factory (whose screen is the one its key opens). */
    @Test
    void theConfigScreenModsRegisterAFactoryUnderTheModIdWeAsk() throws IOException {
        String openers = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/OtherModsOpeners.java");
        for (Map.Entry<String, String> e : Map.of("Jade-", "jade", "Ping-Wheel-", "pingwheel", "voice-physics-", "vc_audio_distance", "iris-", "iris", "modernfix-", "modernfix",
                "xaerominimap-", "xaerominimap", "xaeroworldmap-", "xaeroworldmap").entrySet()) {
            try (ZipFile z = new ZipFile(jar(e.getKey()))) {
                String toml = new String(z.getInputStream(z.getEntry("META-INF/neoforge.mods.toml")).readAllBytes(), StandardCharsets.UTF_8);
                Matcher m = Pattern.compile("(?m)^\\s*modId\\s*=\\s*\"([^\"]+)\"").matcher(toml);
                assertTrue(m.find() && m.group(1).equals(e.getValue()), e.getKey() + " has the mod id " + e.getValue());
                assertTrue(contains(z, "net/neoforged/neoforge/client/gui/IConfigScreenFactory", true), e.getKey() + " registers no config screen factory");
            }
            assertTrue(openers.contains("PackScreens.config(\"" + e.getValue() + "\")"), e.getValue() + " is not opened through its config screen");
        }
    }

    /** Every key an audited badge hides is a key its jar names (in its code or its lang file): a renamed key would stay in Controls with a badge beside it. */
    @Test
    void everyAuditedKeyIsNamedInItsJar() throws IOException {
        Map<String, String> keys = new java.util.LinkedHashMap<>();
        keys.put("key.infinity.codex", "infinity-stones-tensura-");
        keys.put("key.infinity.control_panel", "infinity-stones-tensura-");
        keys.put("key.jade.config", "Jade-");
        keys.put("key.justenoughstructures.open", "JustEnoughStructures-");
        keys.put("key.pingwheel.open_settings", "Ping-Wheel-");
        keys.put("key.vc-audio-distance.open_settings", "voice-physics-");
        keys.put("iris.keybind.shaderPackSelection", "iris-");
        keys.put("key.modernfix.config", "modernfix-");
        keys.put("key.configured.open_mod_list", "configured-");
        keys.put("key.better_modlist.open_menu", "better_modlist-");
        keys.put("chunkloaders.keys.open_screen", "chunkloaders-");
        keys.put("gui.xaero_minimap_settings", "xaerominimap-");
        keys.put("gui.xaero_waypoints_key", "xaerominimap-");
        keys.put("gui.xaero_open_settings", "xaeroworldmap-");
        keys.put("gui.xaero_pac_key_open_menu", "open-parties-and-claims-");
        keys.put("gui.xaero_pac_key_open_party_screen", "open-parties-and-claims-");
        keys.put("gui.xaero_pac_key_open_hub_menu", "opac-team-claims-");
        keys.put("oreexcavation.key.shape_edit", "OreExcavation-");
        keys.put("key.voice_chat", "voicechat-");
        keys.put("key.voice_chat_group", "voicechat-");
        keys.put("key.voice_chat_settings", "voicechat-");
        for (var e : keys.entrySet()) {
            try (ZipFile z = new ZipFile(jar(e.getValue()))) {
                assertTrue(contains(z, e.getKey(), false), e.getKey() + " is not in " + z.getName());
            }
        }
    }

    private static boolean contains(ZipFile z, String text, boolean classesOnly) throws IOException {
        byte[] needle = text.getBytes(StandardCharsets.UTF_8);
        for (ZipEntry en : java.util.Collections.list(z.entries())) {
            String n = en.getName();
            if (n.endsWith(".class") || (!classesOnly && n.endsWith(".json"))) {
                byte[] data = z.getInputStream(en).readAllBytes();
                outer:
                for (int i = 0; i + needle.length <= data.length; i++) {
                    for (int j = 0; j < needle.length; j++) {
                        if (data[i + j] != needle[j]) {
                            continue outer;
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }
}
