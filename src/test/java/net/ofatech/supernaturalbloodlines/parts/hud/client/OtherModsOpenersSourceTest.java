package net.ofatech.supernaturalbloodlines.parts.hud.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.hud.KeyPlan;
import org.junit.jupiter.api.Test;

/**
 * The page's menus open the mods' screens themselves: a key press does not reach a mod that reads the raw key event, so no menu entry may press one.
 * The mods are not on the test classpath, so this reads the source.
 */
class OtherModsOpenersSourceTest {
    private static final String OPENERS = "src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/OtherModsOpeners.java";
    private static final String LANG = "src/main/resources/assets/supernaturalbloodlines/lang/en_us.json";

    private static String install() {
        String src = SourceTree.read(OPENERS);
        return src.substring(src.indexOf("public static void install()"));
    }

    @Test
    void noMenuEntryPressesAKey() {
        String src = SourceTree.read(OPENERS);
        String withoutToggles = src.replace(src.substring(src.indexOf("private static OtherMods.Opener toggle("), src.indexOf("private static OtherMods.Entry otherModsEntry(")), "");
        assertFalse(withoutToggles.contains("KeyPress."), "a menu entry presses a key; open the screen or send the mod's own packet");
        assertFalse(src.contains("ClientTickEvent"), "a menu is opened on a later tick again");
        assertEquals(2, count(install(), "toggle("), "only the two debug toggles press a key");
        assertEquals(7 + AUDITED.length, count(install(), "menu("),
                "the menus of Tensura, Vampirism, Ascension, Horizons, Simple Voice Chat's three (the skill tree badge is gone: the hub's Skills page is the map) and the audited ones");
    }

    /** The menus the 2026-12-14 audit brought in (docs/compat/other-mods-audit.md), with the mod each is guarded by. */
    static final String[][] AUDITED = {{"infinity_codex", "infinity"}, {"infinity_panel", "infinity"}, {"infinity_fear", "infinity"}, {"jade_config", "jade"},
            {"jes_browser", "justenoughstructures"}, {"pingwheel_settings", "pingwheel"}, {"voicephysics_settings", "vc_audio_distance"}, {"iris_shaders", "iris"},
            {"modernfix_config", "modernfix"}, {"configured_mods", "configured"}, {"modmenu_mods", "mod_menu"}, {"chunkloaders_map", "chunkloaders"},
            {"xaero_minimap_settings", "xaerominimap"}, {"xaero_waypoints", "xaerominimap"}, {"xaero_worldmap_settings", "xaeroworldmap"},
            {"opac_menu", "openpartiesandclaims"}, {"opac_party", "openpartiesandclaims"}, {"oreexcavation_shapes", "oreexcavation"},
            {"litematica_menu", "forgematica"}};

    @Test
    void everyEntryIsBehindItsModsIsLoadedGuard() {
        String body = install();
        List<String[]> all = new ArrayList<>(List.of(new String[][] {{"tensura_status", "tensura"}, {"vampirism_skills", "vampirism"}, {"ascension_codex", "ascension"},
                {"horizons_journal", "tensurahorizons"}, {"voicechat_menu", "voicechat"}, {"voicechat_groups", "voicechat"}, {"voicechat_settings", "voicechat"}, {"tensura_reload", "tensura"}, {"magic_growth_hud", "tensura_magic_growth"}}));
        all.addAll(List.of(AUDITED));
        for (String[] e : all) {
            int at = body.indexOf("\"" + e[0] + "\"");
            assertTrue(at > 0, e[0] + " is not installed");
            int guard = body.lastIndexOf("isLoaded(\"" + e[1] + "\")", at);
            assertTrue(guard >= 0 && body.indexOf("}", guard) > at, e[0] + " is not inside an isLoaded(\"" + e[1] + "\") block");
        }
    }

    @Test
    void everyEntryHasItsNamesAndItsModsNameInTheLanguageFile() throws IOException {
        JsonObject lang = JsonParser.parseString(SourceTree.read(LANG)).getAsJsonObject();
        List<String> ids = new ArrayList<>();
        Matcher m = Pattern.compile("(?:\\botherModsEntry\\(|OtherMods\\.Entry\\()\\s*\"(\\w+)\",\\s*\"(\\w+)\"").matcher(install());
        while (m.find()) {
            if (!m.group(1).equals("tensura_reload") && !m.group(1).equals("magic_growth_hud")) {
                ids.add(m.group(1));
                assertTrue(lang.has("supernaturalbloodlines.hub.other_mods.mod." + m.group(2)), "no name for the mod " + m.group(2));
            }
        }
        ids.add("enchanted_book");
        assertEquals(8 + AUDITED.length, ids.size());
        for (String id : ids) {
            assertTrue(net.ofatech.supernaturalbloodlines.shared.hub.OtherMods.iconPath(id) != null, id + " has no badge art");
            for (String suffix : List.of("", ".short", ".tip")) {
                assertTrue(lang.has("supernaturalbloodlines.hub.other_mods." + id + suffix), id + suffix + " has no text");
            }
        }
        assertTrue(lang.has("supernaturalbloodlines.hub.other_mods.mod.enchanted"));
        for (String why : List.of("no_faction", "codex_asleep", "jes_command_only", "chunkloaders_off")) {
            assertTrue(lang.has("supernaturalbloodlines.hub.other_mods." + why), why);
        }
    }

    /** A menu's key is hidden only through {@link KeyPlan#MENU}: a key an entry names but the plan does not list would stay in Controls for nothing. */
    @Test
    void everyKeyAMenuEntryReplacesIsAMenuKeyOfThePlan() {
        String body = install();
        int seen = 0;
        for (int at = body.indexOf("otherModsEntry("); at >= 0; at = body.indexOf("otherModsEntry(", at + 1)) {
            int depth = 0;
            int end = body.indexOf('(', at);
            do {
                char c = body.charAt(end++);
                depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            } while (depth > 0);
            Matcher lit = Pattern.compile("\"([^\"]*)\"").matcher(body.substring(at, end));
            lit.find();
            lit.find(); // the id and the mod
            while (lit.find()) {
                for (String key : lit.group(1).split(" ")) {
                    if (key.isEmpty()) {
                        continue; // a menu that hides no key (Forgematica: its hotkeys are not in Key Binds)
                    }
                    seen++;
                    assertTrue(KeyPlan.MENU.contains(key), key + " is replaced by a badge but is not in KeyPlan.MENU");
                }
            }
        }
        assertTrue(seen >= 7 + AUDITED.length, "the scan read too few keys: " + seen);
    }

    @Test
    void theRoundBadgesUnderTheHubBookAreGone() {
        for (String file : SourceTree.javaFiles("main")) {
            String src = SourceTree.read(file);
            assertFalse(src.contains("addLauncher(") || src.contains("drawLauncher(") || src.contains("drawSeal(") || src.contains("HubHooks.Launcher") || src.contains("HubHooks.launchers"),
                    file + " still draws or registers a hub launcher badge: the Other mods page does that job now");
        }
        String lang = SourceTree.read(LANG);
        for (String gone : List.of("hub.launcher.short.", "hub.launcher.hint", "hub.launcher.enchanted\"", "hub.launcher.tensura\"", "hub.launcher.vampirism\"", "hub.launcher.werewolves\"")) {
            assertFalse(lang.contains("supernaturalbloodlines." + gone), gone + " is still in the language file");
        }
    }

    private static int count(String text, String what) {
        int n = 0;
        for (int i = text.indexOf(what); i >= 0; i = text.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }
}
