package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class PhoenixDataTest {
    private static final UUID HUNTER = UUID.randomUUID();
    private static final UUID PREY = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    @Test
    void everythingSurvivesASave() {
        PhoenixData d = new PhoenixData();
        d.mark(PREY, HUNTER);
        d.hide(PREY, 500);
        d.trap(OTHER, 100);
        d.haunt(OTHER, 900);
        d.queueHeavy(PREY, 4000);
        d.curse(HUNTER, 7000);

        PhoenixData back = PhoenixData.load(d.save(new CompoundTag(), null), null);

        assertEquals(HUNTER, back.markOf(PREY).marker());
        assertEquals(500, back.markOf(PREY).hiddenUntil());
        assertTrue(back.takeTrap(OTHER, 150), "the trap is still inside its window");
        assertEquals(900, back.hauntedUntil(OTHER));
        assertEquals(List.of(PREY), List.copyOf(back.pendingIds()));
        assertEquals(7000, back.cursedUntil(HUNTER));
    }

    @Test
    void aTrapIsTakenOnceAndExpires() {
        PhoenixData d = new PhoenixData();
        d.trap(PREY, 100);
        assertTrue(d.takeTrap(PREY, 100 + 12000 - 1));
        assertFalse(d.takeTrap(PREY, 100 + 12000 - 1), "taken once");
        d.trap(PREY, 100);
        assertFalse(d.takeTrap(PREY, 100 + 12000), "the window is over");
    }

    @Test
    void aMarkBelongsToTheLastMarkerAndEndsWithItsTarget() {
        PhoenixData d = new PhoenixData();
        d.mark(PREY, HUNTER);
        d.mark(PREY, OTHER);
        assertEquals(OTHER, d.markOf(PREY).marker());
        assertTrue(d.targetsOf(HUNTER).isEmpty());
        assertEquals(List.of(PREY), d.targetsOf(OTHER));
        d.unmark(PREY);
        assertNull(d.markOf(PREY));
    }

    @Test
    void hidingNeedsAMark() {
        PhoenixData d = new PhoenixData();
        assertFalse(d.hide(PREY, 100));
        d.mark(PREY, HUNTER);
        assertTrue(d.hide(PREY, 100));
    }

    @Test
    void unmarkAllReturnsTheTargetsOfOneMarkerOnly() {
        PhoenixData d = new PhoenixData();
        UUID second = UUID.randomUUID();
        d.mark(PREY, HUNTER);
        d.mark(second, HUNTER);
        d.mark(OTHER, UUID.randomUUID());
        assertEquals(2, d.unmarkAll(HUNTER).size());
        assertNull(d.markOf(PREY));
        assertTrue(d.markOf(OTHER) != null);
    }
}
