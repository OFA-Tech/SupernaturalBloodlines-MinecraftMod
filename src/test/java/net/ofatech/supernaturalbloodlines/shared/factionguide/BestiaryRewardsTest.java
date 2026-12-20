package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** The Bestiary's boss rewards are the items the boss code hands out ({@code reward()}, {@code extraRewards()}, the pay methods), read as text. */
class BestiaryRewardsTest {
    private static final String ENTITY = "src/main/java/net/ofatech/supernaturalbloodlines/parts/bosses/entity/";
    private static final String DIRECTOR = "src/main/java/net/ofatech/supernaturalbloodlines/parts/bosses/director/";
    private static final Pattern BOSS_ITEM = Pattern.compile("BossItems\\.([A-Z_]+)\\.get\\(\\)");

    /** Boss → file → the methods whose bodies hold its reward. */
    private static final Map<String, Map<String, List<String>>> SOURCES = Map.of(
            "mikael", Map.of(ENTITY + "MikaelEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "klaus", Map.of(ENTITY + "KlausEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "elijah", Map.of(ENTITY + "ElijahEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "kol", Map.of(ENTITY + "KolEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "rebekah", Map.of(ENTITY + "RebekahEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "finn", Map.of(ENTITY + "FinnEntity.java", List.of("ItemStack reward()", "extraRewards()")),
            "deucalion", Map.of(ENTITY + "DeucalionEvents.java", List.of("boolean payReward(")),
            "peter_hale", Map.of(ENTITY + "PeterEvents.java", List.of("boolean pay(")),
            "beast_of_gevaudan", Map.of(DIRECTOR + "BeastDirector.java", List.of("boolean pay(", "void give(")));

    /** The body of the method whose declaration contains {@code signature}, or "" when the class does not declare it. */
    static String body(String source, String signature) {
        int at = source.indexOf(signature);
        if (at < 0) {
            return "";
        }
        int end = source.indexOf("\n    }", at);
        return source.substring(at, end < 0 ? source.length() : end);
    }

    static Set<String> itemsIn(String code) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = BOSS_ITEM.matcher(code);
        while (m.find()) {
            out.add("supernaturalbloodlines:" + m.group(1).toLowerCase(Locale.ROOT));
        }
        if (code.contains("BloodMigration.klaus(")) {
            out.add("supernaturalbloodlines:vampire_blood");
        }
        if (code.contains("RitePageItem.of(")) {
            out.add("supernaturalbloodlines:rite_page");
        }
        return out;
    }

    @Test
    void bossDropsMatchTheBossCode() {
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            if (!e.boss()) {
                continue;
            }
            String boss = e.id().substring(e.id().indexOf(':') + 1);
            Map<String, List<String>> files = SOURCES.get(boss);
            assertTrue(files != null, "no source listed for " + boss);
            Set<String> found = new LinkedHashSet<>();
            files.forEach((file, methods) -> {
                String src = SourceTree.read(file);
                methods.forEach(sig -> found.addAll(itemsIn(body(src, sig))));
            });
            assertEquals(found, new LinkedHashSet<>(e.drops()), boss);
        }
    }

    @Test
    void readerFindsAKnownReward() {
        assertTrue(itemsIn(body(SourceTree.read(ENTITY + "KolEntity.java"), "ItemStack reward()")).contains("supernaturalbloodlines:kol_grimoire"));
    }
}
