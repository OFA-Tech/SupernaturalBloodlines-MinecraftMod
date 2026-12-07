package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeenAsTest {
    @Test
    void anOrdinaryPlayerIsShown() {
        assertEquals(SeenAs.SHOWN, SeenAs.of(false, false, false, false));
    }

    @Test
    void theViewerIsAlwaysShownToThemself() {
        assertEquals(SeenAs.SHOWN, SeenAs.of(true, true, true, true));
    }

    @Test
    void aCreatureCopyIsACreature() {
        assertEquals(SeenAs.CREATURE, SeenAs.of(false, true, false, false));
    }

    @Test
    void anInvisiblePlayerWithACreatureStandingInIsACreature() {
        assertEquals(SeenAs.CREATURE, SeenAs.of(false, true, true, false), "Tensura's spiritual form is invisible and the creature stands in for it");
    }

    @Test
    void anInvisiblePlayerWithNoCopyIsInvisible() {
        assertEquals(SeenAs.INVISIBLE, SeenAs.of(false, false, true, false));
        assertEquals(SeenAs.INVISIBLE, SeenAs.of(false, false, true, true), "invisible beats cloaked");
    }

    @Test
    void aCloakedPlayerIsCloaked() {
        assertEquals(SeenAs.CLOAKED, SeenAs.of(false, false, false, true));
    }

    @Test
    void aCloakedCreatureIsACreature() {
        assertEquals(SeenAs.CREATURE, SeenAs.of(false, true, false, true));
    }

    @Test
    void onlyAShownPlayerIsOnTheRadar() {
        assertTrue(SeenAs.SHOWN.onRadar());
        assertFalse(SeenAs.CREATURE.onRadar(), "the radar cannot draw the creature, so it draws nothing");
        assertFalse(SeenAs.INVISIBLE.onRadar());
        assertFalse(SeenAs.CLOAKED.onRadar());
    }

    @Test
    void jadeHidesACreatureAndAnInvisiblePlayerButNotACloakedOne() {
        assertTrue(SeenAs.SHOWN.jadeTooltip());
        assertFalse(SeenAs.CREATURE.jadeTooltip());
        assertFalse(SeenAs.INVISIBLE.jadeTooltip());
        assertTrue(SeenAs.CLOAKED.jadeTooltip(), "a cloaked player is plainly in view; the cloak hides only from the compass, the sense and the radar");
    }

    @Test
    void aPingLabelNamesOnlyAShownAuthor() {
        assertTrue(SeenAs.SHOWN.pingAuthorNamed());
        assertFalse(SeenAs.CREATURE.pingAuthorNamed());
        assertFalse(SeenAs.INVISIBLE.pingAuthorNamed());
        assertFalse(SeenAs.CLOAKED.pingAuthorNamed());
    }

    @Test
    void aPingFollowsEveryoneButAnInvisibleEntity() {
        assertTrue(SeenAs.SHOWN.pingFollows());
        assertTrue(SeenAs.CREATURE.pingFollows());
        assertTrue(SeenAs.CLOAKED.pingFollows());
        assertFalse(SeenAs.INVISIBLE.pingFollows());
    }
}
