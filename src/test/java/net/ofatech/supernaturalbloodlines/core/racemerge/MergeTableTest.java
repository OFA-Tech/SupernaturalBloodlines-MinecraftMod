package net.ofatech.supernaturalbloodlines.core.racemerge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The real data files: what the owner approved on 2026-12-07 (44 -> 35 start races, groups A1-A12 and the Phantom line A14 merged, A13 and the wisps not); 2026-12-09: SlimeThrone Extras 2.1.5's pixie and insect join the pool (46 -> 36), the Horizons Dryad (A15) and every SlimeThrone insect (A16) merge; 2026-12-10: Restricted Human becomes the Bound Enlightenment branch of Human (A13, 46 -> 35). */
class MergeTableTest {
    private static Optional<String> read(String name) {
        try (InputStream in = MergeTableTest.class.getResourceAsStream("/data/supernaturalbloodlines/race_merge/" + name)) {
            return in == null ? Optional.empty() : Optional.of(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    static MergeTable all() {
        MergeTable t = MergeTable.load(MergeTableTest::read, mod -> true);
        assertTrue(t.problems().isEmpty(), t.problems().toString());
        return t;
    }

    private static Set<String> startPool44() throws IOException {
        Set<String> out = new HashSet<>();
        try (InputStream in = MergeTableTest.class.getResourceAsStream("/race_merge/start_pool_44.txt")) {
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (!l.isBlank() && !l.startsWith("#")) {
                    out.add(l.trim());
                }
            }
        }
        return out;
    }

    @Test
    void thereAre88MergedIdsInSixteenGroups() {
        MergeTable t = all();
        assertEquals(88, t.merged().size());
        assertEquals(16, t.groups().stream().filter(g -> g.id().matches("A\\d+")).count());
    }

    @Test
    void everyMergedIdMapsToAKeptStageOfTheSameFamily() {
        MergeTable t = all();
        t.merged().forEach((merged, kept) -> {
            assertFalse(t.isMerged(kept), kept + " (kept for " + merged + ") is itself merged: the redirect would take two hops");
            assertFalse(merged.equals(kept), merged);
        });
        // the family is the line of the audit's group: every merged id of a group names a kept id listed in that group's own union or edge table, or a plain stage of the kept line
        for (MergeTable.Group g : t.groups()) {
            for (String kept : g.merge().values()) {
                assertTrue(kept.contains(":"), kept);
                assertFalse(g.merge().containsKey(kept), g.id() + ": " + kept);
            }
        }
    }

    @Test
    void noStartRaceIsMidLine() throws IOException {
        MergeTable t = all();
        Set<String> pool = startPool44();
        assertEquals(46, pool.size());
        Map<String, String> removed = t.startRemoved();
        assertEquals(11, removed.size());
        // a removed start is replaced by a first stage that stays in the pool, and that first stage has no previous stage in the audit graph
        Set<String> firstStages = Set.of("tensura:lizardman", "tensurahorizons:lesser_wyvern", "tensura_kumodesu:small_lesser_taratect", "tensura:ghoul",
                "mysticism:lesser_angel", "mysticism:lesser_elemental", "tensura:goblin", "tensura:wight", "mysticism:phantom", "mysticism:insect", "tensura:human");
        removed.forEach((id, first) -> {
            assertTrue(pool.contains(id), id);
            assertTrue(firstStages.contains(first), id + " -> " + first);
            assertTrue(pool.contains(first) && !removed.containsKey(first), first);
        });
        assertEquals(35, pool.stream().filter(id -> !removed.containsKey(id)).count());
        assertEquals(Set.of("tensura:ogre", "ascension:zombie", "mysticism:dragonoid", "ascension:angel", "ascension:fledgling_bloodfiend", "ascension:whisper_djinn",
                "mysticism:attuned_wyrm", "tensurahorizons:arachnid", "mysticism:forgotten", "stextras:insect", "mysticism:restricted_human"), removed.keySet());
        assertEquals("mysticism:phantom", removed.get("mysticism:forgotten"));
    }

    @Test
    void unionListsAreNonEmptyWhereTheAuditSays() {
        MergeTable t = all();
        assertEquals(95, t.unionStages().size(), "50 rows over 49 stages: mysticism:fallen is in A8 and A9; the five Phantom stages are A14; A15 adds the Dryad; A16 adds 6 insect bases, 13 insectars, 13 soul insects and 13 divine insects");
        assertTrue(t.union("tensura:dragonewt").tags().contains("tensura:has_creative_flight"));
        for (String wolf : List.of("mysticism:black_fang", "mysticism:red_fang", "mysticism:scorch_wolf", "mysticism:frost_wolf")) {
            assertFalse(t.union(wolf).skills().isEmpty(), wolf);
        }
        for (String angel : List.of("mysticism:lesser_angel", "mysticism:arch_angel", "mysticism:seraph", "mysticism:fallen")) {
            assertTrue(t.union(angel).skills().contains("ascension:angel_wings"), angel);
            assertFalse(t.union(angel).resistances().isEmpty(), angel);
        }
        for (String vampire : List.of("tensura:ghoul", "tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire")) {
            assertFalse(t.union(vampire).skills().isEmpty() && t.union(vampire).resistances().isEmpty(), vampire);
        }
        assertTrue(t.union("tensurahorizons:greater_wyvern").resistances().containsAll(List.of("tensura:flame_attack_resistance", "tensura:cold_resistance")));
        assertTrue(t.union("tensurahorizons:flame_dragon").resistances().contains("tensura:flame_attack_resistance"));
        assertTrue(t.union("tensurahorizons:ice_dragon").resistances().contains("tensura:cold_resistance"));
        for (String fox : List.of("stextras:mystic_fox", "stextras:ninetail", "stextras:divine_fox")) {
            assertFalse(t.union(fox).resistances().isEmpty(), fox);
        }
        assertFalse(t.union("mysticism:lesser_elemental").skills().isEmpty());
        assertFalse(t.union("tensura:wicked_oni").skills().isEmpty());
        // owner 2026-12-09: no skill is lost in a merge, so Horizons' arachnid skills go to the Kumodesu stages too
        assertTrue(t.union("tensura_kumodesu:arachne").skills().contains("tensurahorizons:silk_thread"));
    }

    @Test
    void groupIsDeadWithoutItsMods() {
        MergeTable none = MergeTable.load(MergeTableTest::read, mod -> mod.equals("tensura"));
        assertTrue(none.merged().isEmpty() && none.unionStages().isEmpty(), "with Tensura alone no race is merged");
        assertEquals(Set.of("tensura:ogre"), none.startRemoved().keySet(), "the ogre is stage 3 of its line whatever addons are there");
        assertEquals(List.of("tensura:mystic_oni"), none.evolutions("tensura:hobgoblin_saint", List.of("tensura:divine_oni")));
        MergeTable angelsOnly = MergeTable.load(MergeTableTest::read, mod -> mod.equals("mysticism") || mod.equals("ascension"));
        assertTrue(angelsOnly.isMerged("ascension:archangel"));
        assertTrue(angelsOnly.isMerged("ascension:kindred_bloodfiend") == false, "A4 needs Tensura");
        assertTrue(angelsOnly.startRemoved().keySet().containsAll(Set.of("ascension:angel", "ascension:whisper_djinn")));
        assertFalse(angelsOnly.startRemoved().containsKey("mysticism:attuned_wyrm"), "A2 needs Horizons");
    }

    @Test
    void anAddonThatDroppedARaceCostsOnlyThatRow() {
        MergeTable t = all().onlyExisting(id -> !id.equals("mysticism:arch_angel"));
        assertFalse(t.isMerged("ascension:archangel"));
        assertTrue(t.isMerged("ascension:seraphim"));
    }

    @Test
    void theWispsTrueDragonoidAndTheRestrictedBranchAreNotMerged() {
        MergeTable t = all();
        for (String id : List.of("mysticism:bound_enlightenment", "mysticism:heavenly_restriction",
                "stextras:wispfolk", "stextras:gale_wisp", "stextras:zephyr_wisp", "stextras:divine_wisp", "mysticism:true_dragonoid")) {
            assertFalse(t.isMerged(id), id);
        }
        assertTrue(t.evolutions("tensura:dragonewt", List.of("tensura:true_dragonewt")).contains("mysticism:true_dragonoid"));
    }

    @Test
    void evolutionsAreRedirectedAndKeepTheirRealSuccessors() {
        MergeTable t = all();
        assertEquals(List.of("tensura:vampire"), t.evolutions("tensura:ghoul", List.of("ascension:kindred_bloodfiend")));
        assertEquals(List.of("mysticism:magic_spirit_wolf"), t.evolutions("mysticism:black_fang", List.of("mysticism:mystical_black_fang")));
        assertEquals(Set.of("mysticism:fallen", "ascension:divine_angel"), Set.copyOf(t.evolutions("mysticism:seraph", List.of())));
        assertFalse(t.evolutions("tensura:ogre", List.of("tensura:kijin", "tensura_kumodesu:ogre_shaman")).contains("tensura_kumodesu:ogre_shaman"));
    }

    @Test
    void tenguFoxAndHobgoblinSaintFixes() {
        MergeTable t = all();
        assertTrue(t.evolutions("tensura:beastfolk", List.of("tensura:beast_lord")).contains("mysticism:tengu"));
        assertTrue(t.evolutions("stextras:mystic_fox", List.of("stextras:soul_beast")).containsAll(List.of("stextras:ninetail")));
        assertEquals(List.of("tensura:mystic_oni"), t.evolutions("tensura:hobgoblin_saint", List.of("tensura:divine_oni")));
    }

    @Test
    void theForgottenLineIsMergedIntoThePhantomLine() {
        MergeTable t = all();
        assertEquals(Map.of("mysticism:forgotten", "mysticism:phantom", "mysticism:remnant", "mysticism:field_officer", "mysticism:whole", "mysticism:general",
                "mysticism:ascended", "mysticism:staff_officer", "mysticism:divine_excelsius", "mysticism:mystic_angel"),
                Map.copyOf(t.groups().stream().filter(g -> g.id().equals("A14")).findFirst().orElseThrow().merge()));
        for (String kept : List.of("mysticism:empty", "mysticism:revenant", "mysticism:divine_inferius")) {
            assertFalse(t.isMerged(kept), kept + " stays: it is the second path of the Phantom line");
        }
        assertEquals(Optional.of("mysticism:phantom"), t.startTarget("mysticism:forgotten"));
    }

    @Test
    void theFieldOfficerOffersTheGeneralAndTheEmptyAndTheEmptyLineKeepsItsOwnSteps() {
        MergeTable t = all();
        assertEquals(List.of("mysticism:general", "mysticism:empty"), t.evolutions("mysticism:field_officer", List.of("mysticism:general")));
        assertEquals(List.of("mysticism:revenant"), t.evolutions("mysticism:empty", List.of("mysticism:revenant")));
        assertEquals(List.of("mysticism:divine_inferius"), t.evolutions("mysticism:revenant", List.of("mysticism:divine_inferius")));
        // what pointed at the merged stages goes to the kept ones; the old remnant choice [empty, whole] is the field officer's [general, empty]
        assertEquals(List.of("mysticism:field_officer", "mysticism:empty"), t.evolutions("mysticism:phantom", List.of("mysticism:remnant", "mysticism:empty")));
        assertEquals(List.of("mysticism:general"), t.evolutions("x:other", List.of("mysticism:whole")));
        assertEquals(List.of("mysticism:staff_officer"), t.evolutions("x:other", List.of("mysticism:ascended")));
        assertEquals(List.of("mysticism:mystic_angel"), t.evolutions("x:other", List.of("mysticism:divine_excelsius")));
        assertEquals(List.of("mysticism:phantom"), t.evolutions("x:other", List.of("mysticism:forgotten")));
        assertEquals(List.of("mysticism:mystic_angel"), t.evolutions("mysticism:staff_officer", List.of("mysticism:mystic_angel")));
    }

    @Test
    void thePhantomStagesGainWhatTheForgottenStagesHad() {
        MergeTable t = all();
        for (String kept : List.of("mysticism:phantom", "mysticism:field_officer", "mysticism:general", "mysticism:staff_officer", "mysticism:mystic_angel")) {
            assertEquals(List.of("mysticism:relapse"), t.union(kept).skills(), kept);
            assertEquals(List.of("tensura:spiritual_attack_resistance"), t.union(kept).resistances(), kept);
        }
        // spirit body: the Forgotten line is spiritual, the Phantom, Field Officer, General and Mystic Angel are not (the Staff Officer is)
        for (String kept : List.of("mysticism:phantom", "mysticism:field_officer", "mysticism:general", "mysticism:mystic_angel")) {
            assertEquals(List.of("tensura:spiritual"), t.union(kept).tags(), kept);
        }
        assertTrue(t.union("mysticism:staff_officer").tags().isEmpty());
        for (String own : List.of("mysticism:empty", "mysticism:revenant", "mysticism:divine_inferius")) {
            assertTrue(t.union(own).isEmpty(), own + " is not a kept stage of the merge");
        }
    }

    @Test
    void phantomDecisions() {
        MergeTable t = all();
        assertEquals(RedirectRules.Decision.to("mysticism:phantom"), RedirectRules.decide(t, Optional.empty(), "mysticism:forgotten", false, true));
        assertEquals(RedirectRules.Decision.to("mysticism:field_officer"), RedirectRules.decide(t, Optional.of("mysticism:phantom"), "mysticism:remnant", true, false));
        assertEquals(RedirectRules.Decision.LEAVE, RedirectRules.decide(t, Optional.of("mysticism:field_officer"), "mysticism:empty", true, false));
        assertEquals(RedirectRules.Decision.LEAVE, RedirectRules.decide(t, Optional.of("mysticism:empty"), "mysticism:revenant", true, false));
    }

    @Test
    void horizonsDryadMergesIntoStextrasDryadAndKeepsItsLine() {
        MergeTable t = all();
        assertEquals("stextras:dryad", t.merged().get("tensurahorizons:dryad"));
        assertTrue(t.evolutions("tensurahorizons:treant", List.of("tensurahorizons:dryad")).contains("stextras:dryad"), "the treant still reaches the Dryad");
        assertTrue(t.evolutions("stextras:dryad", List.of("stextras:divine_dryad")).containsAll(List.of("stextras:divine_dryad", "tensurahorizons:ancient_nature_spirit")));
        assertFalse(t.isMerged("stextras:pixie"), "the pixie is the fairy line's first stage");
    }

    @Test
    void everyStextrasInsectStageMergesIntoMysticism() {
        MergeTable t = all();
        assertEquals("mysticism:insect", t.merged().get("stextras:insect"));
        assertEquals("mysticism:hardshell_ant_insectar", t.merged().get("stextras:insectar"));
        assertEquals("mysticism:earth_soul_insect", t.merged().get("stextras:soul_insect"));
        assertEquals("mysticism:divine_hardshell_ant", t.merged().get("stextras:divine_insect"));
        for (String id : List.of("stextras:insect", "stextras:insectar", "stextras:soul_insect", "stextras:divine_insect")) {
            assertFalse(t.merged().get(id).endsWith("_savant"), id + " maps to a savant, which A7 merges away");
        }
    }

    @Test
    void everyMysticismInsectBaseHasStextrasInsectSkills() {
        MergeTable t = all();
        for (String base : List.of("ant", "beetle", "centipede", "mantis", "scorpion", "wasp")) {
            assertTrue(t.union("mysticism:" + base).skills().containsAll(List.of("stextras:exoskeleton", "tensura:magic_jamming")), base);
            assertTrue(t.union("mysticism:" + base).resistances().contains("tensura:magic_resistance"), base);
        }
        assertTrue(t.union("mysticism:insect").isEmpty(), "no player stays on mysticism:insect (audit B7)");
        assertTrue(t.union("mysticism:wind_soul_insect").skills().contains("stextras:exoskeleton"));
        assertTrue(t.union("mysticism:divine_army_wasp").skills().contains("tensura:divine_ki_release"));
    }

    @Test
    void sevenAwakeningTargetsAndTheFoxDefaultAreFixed() {
        MergeTable t = all();
        assertEquals(8, t.awakeningFixes().size(), "seven Mysticism races whose awakening leaves their line, and the fox whose default was the soul beast");
        assertEquals(Optional.of("stextras:ninetail"), t.awakeningFix("stextras:mystic_fox", "stextras:soul_beast"));
        assertEquals(Optional.of("mysticism:flame_soul_insect"), t.awakeningFix("mysticism:fire_ant", "mysticism:earth_soul_insect"));
        assertEquals(Optional.of("mysticism:divine_majin_elemental"), t.awakeningFix("mysticism:majin_lord", "mysticism:elemental_lord"));
        assertEquals(Optional.empty(), t.awakeningFix("mysticism:fire_ant", "mysticism:flame_soul_insect"));
    }

    @Test
    void redirectDecisions() {
        MergeTable t = all();
        assertEquals(RedirectRules.Decision.to("mysticism:lesser_angel"), RedirectRules.decide(t, Optional.empty(), "ascension:angel", false, true));
        assertEquals(RedirectRules.Decision.to("tensura:vampire"), RedirectRules.decide(t, Optional.of("tensura:ghoul"), "ascension:kindred_bloodfiend", true, false));
        assertEquals(RedirectRules.Decision.to("mysticism:magic_spirit_wolf"), RedirectRules.decide(t, Optional.of("mysticism:black_fang"), "mysticism:mystical_black_fang", true, false));
        assertEquals(RedirectRules.Decision.to("tensura:goblin"), RedirectRules.decide(t, Optional.empty(), "tensura:ogre", false, true));
        assertEquals(RedirectRules.Decision.to("tensura:lizardman"), RedirectRules.decide(t, Optional.empty(), "mysticism:dragonoid", false, true), "a new Dragonoid is a Lizardman");
        assertEquals(RedirectRules.Decision.to("tensura:dragonewt"), RedirectRules.decide(t, Optional.empty(), "mysticism:dragonoid", false, false), "a Dragonoid set another way is a Dragonewt");
        assertEquals(RedirectRules.Decision.LEAVE, RedirectRules.decide(t, Optional.of("tensura:hobgoblin"), "tensura:ogre", true, false), "evolving into the ogre stays allowed");
        assertEquals(RedirectRules.Decision.LEAVE, RedirectRules.decide(t, Optional.of("tensura:ghoul"), "tensura:vampire", true, false));
        assertEquals(RedirectRules.Decision.to("mysticism:lightning_soul_insect"), RedirectRules.decide(t, Optional.of("mysticism:drone_beetle"), "mysticism:fantasy_soul_insect", true, false));
        assertEquals(RedirectRules.Decision.REFUSE, RedirectRules.decide(t, Optional.of("mysticism:lesser_fallen"), "mysticism:fallen_lesser_angel", true, false),
                "a merged stage that is the race the player already is, with no step the table adds below it, is refused");
    }

    @Test
    void unionRulesGrantOnlyWhatIsMissingAndReleaseOnlyOurs() {
        MergeTable.Union u = new MergeTable.Union(List.of("a:one", "a:two"), List.of("a:res"), List.of());
        assertEquals(List.of("a:two", "a:res"), UnionRules.toGrant(u, "a:one"::equals));
        assertEquals(List.of("a:one"), UnionRules.toRelease(Set.of("a:two"), List.of("a:one", "a:two", "a:three"), id -> !id.equals("a:three")));
    }

    /** Owner 2026-12-10: Human is the start; it branches into Enlightened Human or Bound Enlightenment, and Restricted stays on that branch. */
    @Test
    void restrictedHumanIsTheBoundBranchOfHuman() {
        MergeTable t = all();
        assertEquals("tensura:human", t.merged().get("mysticism:restricted_human"));
        assertEquals("mysticism:bound_enlightenment", t.merged().get("mysticism:restricted_saint"));
        assertFalse(t.isMerged("mysticism:bound_enlightenment"));
        assertFalse(t.isMerged("mysticism:heavenly_restriction"));
        assertEquals(List.of("tensura:enlightened_human", "mysticism:bound_enlightenment"), t.evolutions("tensura:human", List.of("tensura:enlightened_human")));
        assertEquals(Optional.of("mysticism:bound_enlightenment"), t.branchOf("mysticism:restricted"));
        assertTrue(t.union("tensura:human").isEmpty(), "every Human would be barred from learning skills");
    }
}
