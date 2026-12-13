package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RiteUnlockTableTest {
    @Test
    void theNumbersOfThePlan() {
        // eighteen: ten, with the two Locator rites that take a bottle as one (batch B, R369), and the eight family rites of the race forms
        assertEquals(18, RiteUnlockTable.OPEN.size());
        // 27, the twelve rites of plan 19 (eight evolutions, four masteries) and the four of plan 21 (two wards, two curses)
        // plus the three grand rites and the two coven ring rites of plan 20b (kind only)
        // plus the four rites that give a gene (kind only, R513, R515)
        // plus the two hunter rites (R827, R828; kind only)
        // plus the three ring rites of 2026-12-13 (two forged rings, kind only; the Binding of Return, kind or lore as the Ward of Return)
        // plus the nine jewellery rites (plan task 4): the vervain ward and seven forged pieces (kind only), the black stone's fusion (kind or lore)
        assertEquals(73, RiteUnlockTable.GATED.size());
        assertEquals(49, RiteUnlockTable.GATED.values().stream().filter(g -> g.lore().isEmpty()).count(), "kind only");
        assertEquals(8, RiteUnlockTable.GATED.values().stream().filter(g -> g.kinds().isEmpty()).count(), "lore only (the four line and Ultimate rites of Finn's eclipse, the four curses; R610 gave the rest a kind)");
        assertEquals(16, RiteUnlockTable.GATED.values().stream().filter(g -> !g.kinds().isEmpty() && !g.lore().isEmpty()).count(), "kind or lore");
    }

    @Test
    void theFamilyRitesAreOpen() {
        for (String rite : List.of("moon_bound", "feast", "cocoon", "carved_body", "flesh", "shrink", "shed_skin", "second_shape")) {
            assertTrue(RiteUnlockTable.OPEN.contains("rite_of_" + rite), rite);
            assertFalse(RiteUnlockTable.isGated("rite_of_" + rite), rite);
        }
    }

    @Test
    void aRiteIsOpenOrGatedNeverBoth() {
        for (String open : RiteUnlockTable.OPEN) {
            assertFalse(RiteUnlockTable.isGated(open), open);
        }
        assertEquals(RiteUnlockTable.OPEN.size(), Set.copyOf(RiteUnlockTable.OPEN).size(), "an open rite twice");
    }

    @Test
    void everyGatedRiteHasASource() {
        RiteUnlockTable.GATED.forEach((rite, gate) -> assertTrue(!gate.kinds().isEmpty() || !gate.lore().isEmpty(), rite + " can never be learned"));
    }

    @Test
    void anOpenRiteIsKnownToAnyone() {
        for (String open : RiteUnlockTable.OPEN) {
            assertTrue(RiteUnlockTable.knows(open, Set.of(), Set.of()), open);
        }
    }

    @Test
    void aKindKnowsItsRitesAndNoOthers() {
        assertTrue(RiteUnlockTable.knows("alpha_trial", Set.of(RiteKind.WEREWOLF), Set.of()));
        assertFalse(RiteUnlockTable.knows("alpha_trial", Set.of(RiteKind.VAMPIRE, RiteKind.WITCH), Set.of()));
        assertFalse(RiteUnlockTable.knows("alpha_trial", Set.of(), Set.of()));
        assertFalse(RiteUnlockTable.knows("no_such_rite", Set.of(RiteKind.values()), Set.of("kol", "esther", "finn", "elijah", "old_rites", "curses", "beast")));
    }

    @Test
    void loreAloneTeachesALoreRite() {
        assertFalse(RiteUnlockTable.knows("rite_of_the_broken_line", Set.of(RiteKind.values()), Set.of()), "no kind knows the Broken Line");
        assertTrue(RiteUnlockTable.knows("rite_of_the_broken_line", Set.of(), Set.of(RiteUnlockTable.FINN)));
        assertTrue(RiteUnlockTable.knows("rite_of_the_broken_line", Set.of(), Set.of(RiteUnlockTable.OLD_RITES)), "the second road: an old page");
        assertFalse(RiteUnlockTable.knows("rite_of_the_broken_line", Set.of(), Set.of(RiteUnlockTable.KOL)));
    }

    @Test
    void aWitchTypeKnowsCloakingAndKolsGrimoireStillTeachesIt() {
        for (RiteKind k : List.of(RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID)) {
            assertTrue(RiteUnlockTable.knows("rite_of_cloaking", Set.of(k), Set.of()), k.toString());
        }
        assertFalse(RiteUnlockTable.knows("rite_of_cloaking", Set.of(RiteKind.VAMPIRE, RiteKind.HUNTER), Set.of(RiteUnlockTable.ESTHER)));
        assertTrue(RiteUnlockTable.knows("rite_of_cloaking", Set.of(RiteKind.HUNTER), Set.of(RiteUnlockTable.KOL)));
    }

    @Test
    void kindOrLoreIsEither() {
        assertTrue(RiteUnlockTable.knows("rite_of_the_cure", Set.of(RiteKind.WITCH), Set.of()));
        assertTrue(RiteUnlockTable.knows("rite_of_the_cure", Set.of(), Set.of(RiteUnlockTable.ELIJAH)));
        assertTrue(RiteUnlockTable.knows("rite_of_the_cure", Set.of(RiteKind.SIPHONER), Set.of()), "R610: a siphoner casts it too");
        assertFalse(RiteUnlockTable.knows("rite_of_the_cure", Set.of(RiteKind.HUNTER), Set.of(RiteUnlockTable.FINN)));
    }

    @Test
    void whatEachLoreSourceTeaches() {
        assertEquals(List.of("rite_of_cloaking"), RiteUnlockTable.taughtBy(RiteUnlockTable.KOL));
        assertEquals(List.of("rite_of_linking", "rite_of_severance"), RiteUnlockTable.taughtBy(RiteUnlockTable.ESTHER));
        assertEquals(List.of("evolve_blood_sovereign", "evolve_raphael", "rite_of_the_broken_line", "rite_of_the_imprisoned_original", "rite_of_elemental_communion_fire",
                "rite_of_elemental_communion_water", "rite_of_elemental_communion_wind", "rite_of_elemental_communion_earth", "rite_of_elemental_communion_light",
                "rite_of_elemental_communion_dark", "rite_of_the_hero_egg"), RiteUnlockTable.taughtBy(RiteUnlockTable.FINN));
        assertEquals(List.of("rite_of_the_cure"), RiteUnlockTable.taughtBy(RiteUnlockTable.ELIJAH));
        assertEquals(List.of("evolve_blood_sovereign", "evolve_raphael", "rite_of_the_broken_line", "rite_of_the_imprisoned_original", "immortality", "ward_of_return", "bind_resurrection_ring", "fuse_resurrection_stone"),
                RiteUnlockTable.taughtBy(RiteUnlockTable.OLD_RITES));
        assertEquals(List.of("curse_magicule_drain", "curse_skill_seal", "curse_insanity", "curse_susceptibility"), RiteUnlockTable.taughtBy(RiteUnlockTable.CURSES));
        assertEquals(List.of("rite_of_the_valet_pike"), RiteUnlockTable.taughtBy(RiteUnlockTable.BEAST));
        assertEquals(List.of(), RiteUnlockTable.taughtBy("nothing"));
    }

    @Test
    void everyLoreIdTeachesSomething() {
        for (String lore : RiteUnlockTable.loreIds()) {
            assertFalse(RiteUnlockTable.taughtBy(lore).isEmpty(), lore);
        }
        assertEquals(Set.of("kol", "esther", "finn", "elijah", "old_rites", "curses", "beast"), RiteUnlockTable.loreIds());
    }

    @Test
    void thePagesAreTheLoreThatIsNotAGrimoire() {
        assertFalse(RiteUnlockTable.isPage(RiteUnlockTable.KOL));
        assertFalse(RiteUnlockTable.isPage(RiteUnlockTable.ESTHER));
        for (String page : List.of("finn", "elijah", "old_rites", "curses")) {
            assertTrue(RiteUnlockTable.isPage(page), page);
        }
    }

    @Test
    void knownByKindsIsTheKindsRites() {
        assertEquals(Set.of(), RiteUnlockTable.knownByKinds(Set.of()));
        assertTrue(RiteUnlockTable.knownByKinds(Set.of(RiteKind.WITCH)).containsAll(Set.of("rite_of_severance", "ward_of_return", "rite_of_the_cure")));
        assertTrue(RiteUnlockTable.knownByKinds(Set.of(RiteKind.WITCH)).contains("rite_of_cloaking"));
        assertFalse(RiteUnlockTable.knownByKinds(Set.of(RiteKind.WITCH)).contains("rite_of_the_broken_line"));
        assertNotNull(RiteUnlockTable.GATED.get("silver_moon"));
        assertNull(RiteUnlockTable.GATED.get("purification"));
    }

    @Test
    void theChoicesAreAllEachGatedRiteAndEachLore() {
        List<String> choices = RiteUnlockTable.choices();
        assertEquals("all", choices.get(0));
        assertTrue(choices.containsAll(RiteUnlockTable.GATED.keySet()), "a gated rite is not offered");
        assertTrue(choices.containsAll(RiteUnlockTable.loreIds()), "a lore id is not offered");
        assertEquals(1 + RiteUnlockTable.GATED.size() + RiteUnlockTable.loreIds().size(), choices.size());
        assertFalse(choices.contains("purification"), "an open rite is not a choice: it cannot be learned or forgotten");
    }

    @Test
    void cursedDaggerRiteIsKnownToWitches() {
        for (RiteKind k : List.of(RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID)) {
            assertTrue(RiteUnlockTable.knows("cursed_dagger", Set.of(k), Set.of()), k.toString());
        }
        assertFalse(RiteUnlockTable.knows("cursed_dagger", Set.of(RiteKind.VAMPIRE, RiteKind.WEREWOLF, RiteKind.HUNTER, RiteKind.ORIGINAL, RiteKind.HYBRID), Set.of()));
        assertTrue(RiteUnlockTable.GATED.get("cursed_dagger").lore().isEmpty(), "no lore teaches it: a sealed entry says only the kinds");
    }

    /** Plan task 4: each form is forged under its stone's ward gate; vervain is any witch type's, the black stone Esther's era as the Ward of Return. */
    @Test
    void theJewelleryRitesFollowTheirStonesWard() {
        Set<RiteKind> witches = Set.of(RiteKind.WITCH, RiteKind.SIPHONER, RiteKind.TRIBRID);
        for (String form : List.of("necklace", "bracelet")) {
            assertEquals(RiteUnlockTable.GATED.get("ward_of_daylight"), RiteUnlockTable.GATED.get("bind_forge_sun_" + form), form);
            assertEquals(RiteUnlockTable.GATED.get("ward_of_the_moon"), RiteUnlockTable.GATED.get("bind_forge_moon_" + form), form);
        }
        for (String rite : List.of("ward_of_vervain", "bind_forge_vervain_ring", "bind_forge_vervain_necklace", "bind_forge_vervain_bracelet")) {
            assertEquals(witches, RiteUnlockTable.GATED.get(rite).kinds(), rite);
            assertTrue(RiteUnlockTable.GATED.get(rite).lore().isEmpty(), rite);
        }
        assertEquals(RiteUnlockTable.GATED.get("ward_of_return"), RiteUnlockTable.GATED.get("fuse_resurrection_stone"));
    }

    @Test
    void theFrequencyIsAWerewolfTypesAndThePikeAWitchsOrTheBeastsLore() {
        assertTrue(RiteUnlockTable.knows("rite_of_the_frequency", Set.of(RiteKind.WEREWOLF), Set.of()));
        assertFalse(RiteUnlockTable.knows("rite_of_the_frequency", Set.of(RiteKind.WITCH, RiteKind.VAMPIRE), Set.of(RiteUnlockTable.BEAST)), "the Beast's lore does not teach the Frequency");
        assertTrue(RiteUnlockTable.knows("rite_of_the_valet_pike", Set.of(RiteKind.WITCH), Set.of()));
        assertTrue(RiteUnlockTable.knows("rite_of_the_valet_pike", Set.of(), Set.of(RiteUnlockTable.BEAST)));
        assertFalse(RiteUnlockTable.knows("rite_of_the_valet_pike", Set.of(RiteKind.WEREWOLF, RiteKind.VAMPIRE), Set.of(RiteUnlockTable.KOL)));
    }
}
