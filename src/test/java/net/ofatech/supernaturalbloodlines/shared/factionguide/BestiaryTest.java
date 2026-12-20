package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import org.junit.jupiter.api.Test;

class BestiaryTest {
    private static final Predicate<String> ALL = s -> true;
    private static final Set<String> KNOWN_MODS = Set.of("vampirism", "werewolves", "enchanted", "tensura", "geckolib");

    private static Predicate<String> without(String... off) {
        Set<String> gone = Set.of(off);
        return s -> !gone.contains(s);
    }

    private static List<String> ids(List<Bestiary.Entry> entries) {
        return entries.stream().map(Bestiary.Entry::id).toList();
    }

    @Test
    void vampirismTextsFillTheirHoles() {
        // Vampirism's lang has "drops %s. Also drops %s if killed with a %s." for the vampire: three items, in order
        assertEquals(List.of("vampirism:vampire_fang", "vampirism:vampire_blood_bottle", "vampirism:stake"),
                Bestiary.modTextItems("guide.vampirism.entity.vampire.text"));
        assertEquals(List.of(), Bestiary.modTextItems("guide.vampirism.entity.minion.text"));
    }

    @Test
    void idsUnique() {
        List<String> members = Bestiary.ENTRIES.stream().flatMap(e -> e.members().stream()).toList();
        assertEquals(members.size(), new HashSet<>(members).size());
        assertEquals(Bestiary.ENTRIES.size(), new HashSet<>(ids(Bestiary.ENTRIES)).size());
        Bestiary.ENTRIES.forEach(e -> assertEquals(e.id(), e.members().get(0), "an entry's id is its first member"));
    }

    @Test
    void thirtySixWithEverything() {
        // spec 7.2 counted 38; the two Vampirism experts are villager professions, not entity types (B6 check of the 1.10.13 jar)
        assertEquals(36, Bestiary.visible(ALL, ALL).size());
        assertEquals(16, Bestiary.ENTRIES.stream().filter(e -> e.id().startsWith("supernaturalbloodlines:")).count());
        assertEquals(16, Bestiary.ENTRIES.stream().filter(e -> e.id().startsWith("vampirism:")).count());
        assertEquals(4, Bestiary.ENTRIES.stream().filter(e -> e.id().startsWith("werewolves:")).count());
    }

    @Test
    void bossesFirstInBossIdOrder() {
        List<String> want = new ArrayList<>();
        for (BossId b : BossId.values()) {
            want.add("supernaturalbloodlines:" + b.id());
        }
        want.add("supernaturalbloodlines:gevaudan_host");
        want.add("supernaturalbloodlines:gevaudan_spirit");
        assertEquals(want, ids(Bestiary.ENTRIES.subList(0, want.size())));
        assertEquals(Set.copyOf(want), Bestiary.BOSS_IDS);
        Bestiary.ENTRIES.forEach(e -> assertEquals(e.group().equals("bosses"), Bestiary.BOSS_IDS.contains(e.id()), e.id()));
    }

    @Test
    void needsAreKnownPartsOrMods() {
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            Part part = List.of(Part.values()).stream().filter(p -> p.configKey().equals(e.part())).findFirst().orElse(null);
            assertTrue(part != null, e.id() + ": unknown part " + e.part());
            assertTrue(KNOWN_MODS.containsAll(e.mods()), e.id() + ": unknown mod in " + e.mods());
            assertTrue(e.mods().containsAll(part.requiredMods()), e.id() + ": misses its part's mods");
            String ns = e.id().substring(0, e.id().indexOf(':'));
            assertTrue(ns.equals("supernaturalbloodlines") || e.mods().contains(ns), e.id() + ": its own mod is not needed");
        }
    }

    @Test
    void peacefulHaveNoSlain() {
        Bestiary.Entry host = entry("supernaturalbloodlines:gevaudan_host");
        assertTrue(host.peaceful());
        assertEquals(Bestiary.Tier.UNKNOWN, Bestiary.tier(host, List.of(Bestiary.slain(host.id()))));
        assertEquals(Bestiary.Tier.SEEN, Bestiary.tier(host, List.of(FactionGuide.met(host.id()), Bestiary.slain(host.id()))));
        assertFalse(Bestiary.creditsKill("vampirism:task_master_vampire", ALL, ALL));
        assertFalse(Bestiary.creditsKill("supernaturalbloodlines:werewolf_villager", ALL, ALL));
    }

    @Test
    void slainWithoutMetIsDefeated() {
        Bestiary.Entry wolf = entry("werewolves:werewolf_beast");
        assertEquals(Bestiary.Tier.DEFEATED, Bestiary.tier(wolf, List.of(Bestiary.slain("werewolves:werewolf_survivalist"))));
        assertEquals(Bestiary.Tier.SEEN, Bestiary.tier(wolf, List.of(FactionGuide.met("werewolves:werewolf_survivalist"))));
        assertEquals(Bestiary.Tier.UNKNOWN, Bestiary.tier(wolf, List.of(FactionGuide.met("werewolves:human_werewolf"))));
    }

    @Test
    void bossesAreCreditedOnlyByTheirOwnPaths() {
        Bestiary.BOSS_IDS.forEach(id -> assertFalse(Bestiary.creditsKill(id, ALL, ALL), id));
        assertTrue(Bestiary.creditsKill("supernaturalbloodlines:hybrid_mob", ALL, ALL));
        assertTrue(Bestiary.creditsKill("vampirism:converted_goat", ALL, ALL));
        assertFalse(Bestiary.creditsKill("vampirism:vampire", without("vampirism"), ALL));
    }

    @Test
    void vampirismEntriesHiddenWithoutVampirism() {
        List<String> shown = ids(Bestiary.visible(without("vampirism", "werewolves"), ALL));
        assertTrue(shown.stream().noneMatch(id -> id.startsWith("vampirism:") || id.startsWith("werewolves:")), shown.toString());
        assertTrue(Bestiary.watched(without("vampirism", "werewolves"), ALL).stream().noneMatch(id -> id.startsWith("vampirism:") || id.startsWith("werewolves:")));
    }

    @Test
    void spiritsNeedOnlyEnchantedAndTensura() {
        Predicate<String> mods = s -> s.equals("enchanted") || s.equals("tensura");
        assertEquals(List.of("supernaturalbloodlines:light_spirit", "supernaturalbloodlines:darkness_spirit"), ids(Bestiary.visible(mods, ALL)));
        assertTrue(ids(Bestiary.visible(mods, without("enchantedTensura"))).isEmpty());
    }

    @Test
    void wolfBossesHiddenWithoutWerewolves() {
        List<String> shown = ids(Bestiary.visible(without("werewolves"), ALL));
        for (String gone : List.of("klaus", "deucalion", "peter_hale", "beast_of_gevaudan", "gevaudan_host", "gevaudan_spirit")) {
            assertFalse(shown.contains("supernaturalbloodlines:" + gone), gone);
        }
        for (String kept : List.of("mikael", "elijah", "kol", "rebekah", "finn")) {
            assertTrue(shown.contains("supernaturalbloodlines:" + kept), kept);
        }
        assertTrue(ids(Bestiary.visible(ALL, without("bosses"))).stream().noneMatch(Bestiary.BOSS_IDS::contains));
    }

    @Test
    void bossParagraphsFollowTheSplitTable() {
        assertEquals(List.of(false, false, true, true), entry("supernaturalbloodlines:peter_hale").paras().stream().map(Bestiary.Para::defeatedOnly).toList());
        assertEquals(List.of(false, false, false, true), entry("supernaturalbloodlines:beast_of_gevaudan").paras().stream().map(Bestiary.Para::defeatedOnly).toList());
        assertEquals("supernaturalbloodlines.hub.guide.boss.finn.p3", entry("supernaturalbloodlines:finn").paras().get(2).key());
        assertTrue(entry("supernaturalbloodlines:finn").paras().get(2).defeatedOnly());
        assertFalse(entry("supernaturalbloodlines:mikael").paras().get(0).defeatedOnly());
    }

    @Test
    void defeatedParagraphsAndFactsWaitForDefeat() {
        Bestiary.Entry klaus = entry("supernaturalbloodlines:klaus");
        assertEquals(List.of(), Bestiary.shown(klaus, Bestiary.Tier.UNKNOWN), "nothing of an Unknown entry is read or searched");
        assertEquals(List.of("supernaturalbloodlines.hub.guide.boss.klaus.p1"), Bestiary.shown(klaus, Bestiary.Tier.SEEN).stream().map(Bestiary.Para::key).toList());
        assertEquals(klaus.paras(), Bestiary.shown(klaus, Bestiary.Tier.DEFEATED));
        assertFalse(Bestiary.complete(klaus, Bestiary.Tier.SEEN));
        assertTrue(Bestiary.complete(klaus, Bestiary.Tier.DEFEATED));
        Bestiary.Entry host = entry("supernaturalbloodlines:gevaudan_host");
        assertTrue(Bestiary.complete(host, Bestiary.Tier.SEEN), "a peaceful entry is complete at Seen");
        assertFalse(Bestiary.complete(host, Bestiary.Tier.UNKNOWN));
        assertEquals(host.paras(), Bestiary.shown(host, Bestiary.Tier.SEEN));
    }

    @Test
    void worstCaseFitsTheSyncCap() {
        int worst = Bestiary.worstCaseIds();
        assertTrue(worst <= FactionGuideSaved.CAP, "worst case " + worst + " of " + FactionGuideSaved.CAP);
        assertTrue(worst > LoreBooks.worstCaseIds() + FactionGuide.WATCHED_CREATURES.size(), "worst case " + worst);
        assertEquals(61, LoreBooks.worstCaseIds(), "ours 1, Vampirism 16, Twilight 8, Graveyard 36 (docs/compat/lore-library-audit.md)");
    }

    @Test
    void aFullListKeepsWhatFitsAndNeverPassesTheCap() {
        assertEquals(List.of("a", "b", "c"), FactionGuide.merge(List.of("b"), List.of("c", "a"), 5));
        // one slot left: the first new id takes it, the rest wait; ids already held never count as new
        assertEquals(List.of("a", "b", "x"), FactionGuide.merge(List.of("a", "b"), List.of("x", "a", "y", "z"), 3));
        assertEquals(List.of("a", "b"), FactionGuide.merge(List.of("a", "b"), List.of("y"), 2));
    }

    /** Every key the Bestiary draws: hint and where for each entry, our own p1, the boss paragraphs and the UI words. */
    static List<String> keys() {
        List<String> out = new ArrayList<>();
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            out.add(Bestiary.key(e.id(), "hint"));
            out.add(Bestiary.key(e.id(), "where"));
            e.paras().forEach(p -> out.add(p.key()));
        }
        String g = "supernaturalbloodlines.hub.guide.";
        for (String f : List.of("health", "health_base", "attack", "drops", "reward", "where", "scaled")) {
            out.add(g + "facts." + f);
        }
        for (String t : List.of("unknown", "seen", "defeated")) {
            out.add(Bestiary.KEYS + "tier." + t);
        }
        out.add(Bestiary.KEYS + "narrate.unknown");
        out.add(Bestiary.KEYS + "tensura.unknown");
        out.add(Bestiary.KEYS + "tensura.failed");
        out.add(g + "group.creatures");
        return out;
    }

    private static JsonObject lang(String name) throws Exception {
        try (var in = new InputStreamReader(BestiaryTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/" + name + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        }
    }

    @Test
    void everyKeyInBothLanguages() throws Exception {
        JsonObject en = lang("en_us");
        JsonObject pt = lang("pt_br");
        List<String> missing = keys().stream().filter(k -> !en.has(k) || !pt.has(k)).toList();
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }

    @Test
    void modTextOnlyOnVampirismEntriesWithoutOwnText() {
        for (Bestiary.Entry e : Bestiary.ENTRIES) {
            if (e.modText() != null) {
                assertTrue(e.id().startsWith("vampirism:") && e.modText().startsWith("guide.vampirism.entity.") && e.paras().isEmpty(), e.id());
            } else {
                assertFalse(e.paras().isEmpty(), e.id());
            }
        }
    }

    private static Bestiary.Entry entry(String id) {
        return Bestiary.ENTRIES.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
    }
}
