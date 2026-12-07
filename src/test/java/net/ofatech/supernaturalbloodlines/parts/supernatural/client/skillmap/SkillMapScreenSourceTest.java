package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** The map's screen files never name another mod's classes (only the linked package does), name no hidden gene, and every literal lang key they use exists. */
class SkillMapScreenSourceTest {
    private static final String DIR = "src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/skillmap";
    private static final String LANG = "src/main/resources/assets/supernaturalbloodlines/lang/en_us.json";

    private static List<Path> files(boolean linked) throws IOException {
        try (Stream<Path> s = Files.walk(SourceTree.root().resolve(DIR))) {
            return s.filter(p -> p.toString().endsWith(".java")).filter(p -> p.toString().replace('\\', '/').contains("/vampirism/") == linked).toList();
        }
    }

    @Test
    void theScreenFilesNameNoOtherModsClasses() throws IOException {
        for (Path p : files(false)) {
            String src = Files.readString(p);
            assertFalse(src.contains("de.teamlapen"), p + " names a Vampirism or Werewolves class: put it in the vampirism package");
        }
    }

    @Test
    void theMapKnowsNothingOfHiddenGenesOrOtherPlayers() throws IOException {
        List<Path> all = new ArrayList<>(files(false));
        all.addAll(files(true));
        for (Path p : all) {
            String src = Files.readString(p).toLowerCase();
            assertFalse(src.contains("ripper") || src.contains("hiddengene") || src.contains("hidden_gene"), p + " reads a hidden gene");
            assertFalse(src.contains("getplayers") || src.contains("playerlist") || src.contains("otherplayer"), p + " reads other players");
        }
    }

    @Test
    void everyLiteralLangKeyExists() throws IOException {
        JsonObject lang = JsonParser.parseString(SourceTree.read(LANG)).getAsJsonObject();
        Pattern lit = Pattern.compile("KEY \\+ \"([a-z_.]+)\"(?! \\+)");
        List<Path> all = new ArrayList<>(files(false));
        for (Path p : all) {
            Matcher m = lit.matcher(Files.readString(p));
            while (m.find()) {
                String k = m.group(1);
                if (!k.endsWith(".")) {
                    assertTrue(lang.has("supernaturalbloodlines.skillmap." + k), "missing lang key supernaturalbloodlines.skillmap." + k);
                }
            }
        }
    }

    @Test
    void theDynamicKeysAreAllThere() throws IOException {
        JsonObject lang = JsonParser.parseString(SourceTree.read(LANG)).getAsJsonObject();
        for (String r : List.of("vampire", "hunter", "werewolf", "supernatural")) {
            for (String p : List.of("kind.", "region.", "needs.")) {
                assertTrue(lang.has("supernaturalbloodlines.skillmap." + p + r), p + r);
            }
        }
        for (String s : List.of("vampirism", "werewolves", "supernatural")) {
            assertTrue(lang.has("supernaturalbloodlines.skillmap.source." + s), s);
            // the details' kind line is "Passive · <source>": one short word, the point type is in the cost line
            assertTrue(lang.get("supernaturalbloodlines.skillmap.source." + s).getAsString().length() <= 14, s);
        }
        for (String k : List.of("credit_tip", "tab_tip_preview")) {
            assertTrue(lang.has("supernaturalbloodlines.skillmap." + k), k);
        }
        for (String k : List.of("node_kind.passive", "node_kind.action", "node_kind.attribute", "state.preview", "state.owned_name", "state.available_name", "state.locked_name",
                "panel.requires", "panel.either_or", "unlock_preview", "unlock_locked", "full_screen", "cost_label")) {
            assertTrue(lang.has("supernaturalbloodlines.skillmap." + k), k);
        }
        for (String k : List.of("full_screen", "map_pick", "map_empty", "tab.map", "tab.loadout", "tab.mastery")) {
            assertTrue(lang.has("supernaturalbloodlines.hub.skills." + k), "hub.skills." + k);
        }
        for (net.ofatech.supernaturalbloodlines.core.skillmap.LockReason l : net.ofatech.supernaturalbloodlines.core.skillmap.LockReason.values()) {
            assertTrue(lang.has("supernaturalbloodlines.skillmap.lock." + l.name().toLowerCase()), "lock." + l);
        }
    }
}
