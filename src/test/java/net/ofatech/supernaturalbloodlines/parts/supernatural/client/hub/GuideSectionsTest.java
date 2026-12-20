package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import org.junit.jupiter.api.Test;

class GuideSectionsTest {
    private static final Map<String, List<String>> BOOKS = Map.of(LoreBooks.VAMPIRISM, List.of(LoreBooks.id(LoreBooks.VAMPIRISM, "hunterdiary1"), LoreBooks.id(LoreBooks.VAMPIRISM, "hunterdiary2")));

    private static GuideSections.Inputs all() {
        return new GuideSections.Inputs(SupernaturalRace.TRIBRID, Optional.of(SupernaturalRace.WITCH), true, true, true, true, true, BOOKS);
    }

    private static GuideSections.Inputs with(SupernaturalRace creature, boolean werewolves, boolean enchanted, boolean loadout, boolean bosses, boolean vampirism, Map<String, List<String>> books) {
        return new GuideSections.Inputs(creature, Optional.empty(), werewolves, enchanted, loadout, bosses, vampirism, books);
    }

    private static List<String> sectionIds(GuideSections.Inputs in) {
        return GuideSections.visible(in).stream().map(GuideSections.Section::id).toList();
    }

    private static List<String> entries(GuideSections.Inputs in, String section) {
        return GuideSections.visible(in).stream().filter(s -> s.id().equals(section)).flatMap(s -> s.entries().stream()).map(GuideSections.Entry::id).toList();
    }

    @Test
    void everyOldChapterInExactlyOneSection() {
        List<String> old = new ArrayList<>(GuideChapters.forRaces(SupernaturalRace.TRIBRID, Optional.of(SupernaturalRace.WITCH), true, true, true, true));
        old.addAll(FactionGuide.ids(true, true));
        old.removeAll(List.of("bosses", "diaries"));
        List<String> ids = GuideSections.visibleIds(all());
        for (String id : old) {
            assertEquals(1, Collections.frequency(ids, id), id);
        }
        assertEquals(ids.size(), ids.stream().distinct().count(), "an entry appears twice: " + ids);
    }

    @Test
    void sectionOrder() {
        assertEquals(List.of("start", "kind", "powers", "factions", "bestiary", "lore"), sectionIds(all()));
        assertEquals(List.of("hub", "path", "out_cold", "moon", "loadout"), entries(all(), "start"));
        assertEquals(List.of("race_tribrid", "race_witch"), entries(all(), "kind"));
        assertEquals(List.of("skills", "quests", "rites", "bloodline", "pack", "trial"), entries(all(), "powers"));
        assertEquals(GuideSections.BOSSES, entries(all(), "bestiary"));
        assertEquals(List.of("book:vampirism/hunterdiary1", "book:vampirism/hunterdiary2", "rule:cloaking", "rule:linking_spell", "rule:valet_pike", "rule:white_oak"), entries(all(), "lore"));
    }

    @Test
    void groupsAndKinds() {
        GuideSections.Inputs in = all();
        assertEquals(new GuideSections.Entry("hub", "start", null, GuideSections.Kind.TEXT), GuideSections.find(in, "hub").orElseThrow());
        assertEquals(new GuideSections.Entry("werewolves_cure", "factions", "werewolves", GuideSections.Kind.FACTION), GuideSections.find(in, "werewolves_cure").orElseThrow());
        assertEquals(new GuideSections.Entry("supernaturalbloodlines:klaus", "bestiary", "bosses", GuideSections.Kind.BOSS), GuideSections.find(in, "supernaturalbloodlines:klaus").orElseThrow());
        assertEquals(new GuideSections.Entry("book:vampirism/hunterdiary1", "lore", "diaries", GuideSections.Kind.BOOK), GuideSections.find(in, "book:vampirism/hunterdiary1").orElseThrow());
        assertEquals(new GuideSections.Entry("rule:white_oak", "lore", "rules", GuideSections.Kind.RULE), GuideSections.find(in, "rule:white_oak").orElseThrow());
        assertTrue(GuideSections.find(in, "bosses").isEmpty());
        GuideSections.Section start = GuideSections.visible(in).get(0);
        assertEquals("supernaturalbloodlines.hub.guide.section.start", start.titleKey());
        assertEquals("supernaturalbloodlines.hub.guide.section.start.intro", start.introKey());
    }

    @Test
    void bossesFollowBossIdOrder() {
        assertEquals(Arrays.stream(BossId.values()).map(b -> "supernaturalbloodlines:" + b.id()).toList(), GuideSections.BOSSES);
        assertEquals(9, GuideSections.BOSSES.size());
    }

    @Test
    void factionsHiddenWithoutVampirism() {
        GuideSections.Inputs in = with(SupernaturalRace.VAMPIRE, true, true, true, true, false, BOOKS);
        assertFalse(sectionIds(in).contains("factions"));
        assertEquals(FactionGuide.ids(true, false), entries(with(SupernaturalRace.VAMPIRE, false, true, true, true, true, BOOKS), "factions"));
    }

    @Test
    void wolfBossesHiddenWithoutWerewolves() {
        List<String> bosses = entries(with(SupernaturalRace.VAMPIRE, false, true, true, true, true, BOOKS), "bestiary");
        assertEquals(List.of("supernaturalbloodlines:mikael", "supernaturalbloodlines:elijah", "supernaturalbloodlines:kol", "supernaturalbloodlines:rebekah", "supernaturalbloodlines:finn"), bosses);
    }

    @Test
    void bestiaryAndRulesHiddenWithoutBossesPart() {
        GuideSections.Inputs in = with(SupernaturalRace.VAMPIRE, true, true, true, false, true, BOOKS);
        assertFalse(sectionIds(in).contains("bestiary"));
        assertEquals(List.of("book:vampirism/hunterdiary1", "book:vampirism/hunterdiary2"), entries(in, "lore"));
    }

    @Test
    void loreHiddenWhenNoBooksAndNoBosses() {
        assertFalse(sectionIds(with(SupernaturalRace.VAMPIRE, true, true, true, false, true, Map.of())).contains("lore"));
        assertFalse(sectionIds(with(SupernaturalRace.VAMPIRE, true, true, true, false, true, Map.of(LoreBooks.VAMPIRISM, List.of()))).contains("lore"), "a group with no books is no section");
        assertEquals(List.of("rule:cloaking", "rule:linking_spell", "rule:valet_pike", "rule:white_oak"), entries(with(SupernaturalRace.VAMPIRE, true, true, true, true, true, Map.of()), "lore"));
    }

    @Test
    void packAndTrialOnlyForWolfWithWerewolves() {
        assertTrue(entries(with(SupernaturalRace.WEREWOLF, true, true, true, true, true, BOOKS), "powers").containsAll(List.of("pack", "trial")));
        assertFalse(entries(with(SupernaturalRace.WEREWOLF, false, true, true, true, true, BOOKS), "powers").contains("pack"));
        assertFalse(entries(with(SupernaturalRace.VAMPIRE, true, true, true, true, true, BOOKS), "powers").contains("trial"));
    }

    @Test
    void ritesOnlyWithEnchanted() {
        assertTrue(entries(with(SupernaturalRace.VAMPIRE, true, true, true, true, true, BOOKS), "powers").contains("rites"));
        assertFalse(entries(with(SupernaturalRace.VAMPIRE, true, false, true, true, true, BOOKS), "powers").contains("rites"));
    }

    @Test
    void loadoutOnlyWithHud() {
        assertTrue(entries(with(SupernaturalRace.VAMPIRE, true, true, true, true, true, BOOKS), "start").contains("loadout"));
        assertFalse(entries(with(SupernaturalRace.VAMPIRE, true, true, false, true, true, BOOKS), "start").contains("loadout"));
    }

    @Test
    void sectionOfLegacyIds() {
        assertEquals("bestiary", GuideSections.sectionOf("bosses"));
        assertEquals("lore", GuideSections.sectionOf("diaries"));
        assertEquals("powers", GuideSections.sectionOf("powers"));
        assertEquals("start", GuideSections.sectionOf("hub"));
        assertEquals("kind", GuideSections.sectionOf("race_vampire"));
        assertEquals("powers", GuideSections.sectionOf("trial"));
        assertEquals("factions", GuideSections.sectionOf("werewolves_cure"));
        assertEquals("bestiary", GuideSections.sectionOf("supernaturalbloodlines:klaus"));
        assertEquals("lore", GuideSections.sectionOf("rule:white_oak"));
        assertEquals("lore", GuideSections.sectionOf("book:vampirism/hunterdiary1"));
        assertEquals(null, GuideSections.sectionOf("nonsense"));
    }

    @Test
    void bookIdFromLoreId() {
        assertEquals("book:twilightforest/lichtower", GuideSections.bookEntry(LoreBooks.id(LoreBooks.TWILIGHT, "lichtower")));
        assertEquals(LoreBooks.id(LoreBooks.TWILIGHT, "lichtower"), GuideSections.loreId("book:twilightforest/lichtower"));
    }
}
