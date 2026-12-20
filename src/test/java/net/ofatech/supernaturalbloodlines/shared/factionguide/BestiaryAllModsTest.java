package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The every-mod Bestiary's pure rules: which registry types get an entry, their order, and the move of old ids out of the faction guide. */
class BestiaryAllModsTest {
    @Test
    void onlyLivingSummonableNewTypesAreIncluded() {
        assertTrue(Bestiary.includes("minecraft:zombie", true, true));
        assertTrue(Bestiary.includes("othermod:drake", true, true));
        assertFalse(Bestiary.includes("minecraft:arrow", false, true), "a projectile is not living");
        assertFalse(Bestiary.includes("minecraft:player", true, false), "the player cannot be summoned");
        assertFalse(Bestiary.includes("minecraft:armor_stand", true, true), "skipped");
        assertFalse(Bestiary.includes("vampirism:vampire", true, true), "a curated member is not added again");
        assertFalse(Bestiary.includes("supernaturalbloodlines:mikael", true, true), "a curated boss is not added again, even gated off");
    }

    @Test
    void autoEntriesHaveNoLoreAndNoPart() {
        Bestiary.Entry e = Bestiary.auto("othermod:drake", true);
        assertFalse(e.curated());
        assertTrue(e.boss());
        assertEquals("bosses", e.group());
        assertTrue(e.shown(m -> true, p -> false), "no part gates another mod's creature");
        assertEquals(Bestiary.Tier.SEEN, Bestiary.tier(e, List.of(FactionGuide.met("othermod:drake"))));
        assertEquals(Bestiary.Tier.DEFEATED, Bestiary.tier(e, List.of(Bestiary.slain("othermod:drake"))));
        Bestiary.ENTRIES.forEach(c -> assertTrue(c.curated(), c.id()));
    }

    @Test
    void orderIsOursFirstThenByModBossesFirst() {
        List<Bestiary.Entry> all = new ArrayList<>(List.of(Bestiary.auto("zeta:a", false), Bestiary.auto("alpha:b", false), Bestiary.auto("alpha:z", true),
                Bestiary.ENTRIES.get(0)));
        all.sort(Bestiary.ORDER);
        assertEquals(List.of(Bestiary.ENTRIES.get(0).id(), "alpha:z", "alpha:b", "zeta:a"), all.stream().map(Bestiary.Entry::id).toList());
    }

    @Test
    void splitMovesBestiaryIdsAndKeepsFactionOnes() {
        String watched = FactionGuide.met(FactionGuide.WATCHED_CREATURES.iterator().next());
        BestiarySaved.Split s = BestiarySaved.split(List.of("faction:vampirism:vampire", "item:x:y", "lore:a/b", watched, "met:minecraft:zombie", "slain:minecraft:zombie"));
        assertEquals(List.of("faction:vampirism:vampire", "item:x:y", "lore:a/b", watched), s.keep());
        assertEquals(List.of(watched, "met:minecraft:zombie", "slain:minecraft:zombie"), s.moved());
        assertTrue(BestiarySaved.split(List.of("item:x:y")).moved().isEmpty(), "nothing to move");
    }
}
