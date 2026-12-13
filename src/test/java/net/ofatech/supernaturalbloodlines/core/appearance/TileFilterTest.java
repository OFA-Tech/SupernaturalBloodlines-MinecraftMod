package net.ofatech.supernaturalbloodlines.core.appearance;

import static net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.GLOWS;
import static net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.RACE;
import static net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.STARRED;
import static net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.STYLE;
import static net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.WORN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Entry;
import net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State;
import org.junit.jupiter.api.Test;

class TileFilterTest {
    /** The Eyes slot of a vampire True Dragonewt, cut down: race pieces, a show piece, a glowing mark, None and Vampirism's styles. */
    private static final List<Entry> EYES = List.of(
            new Entry("Wolf eyes", TileFilter.flags(true, false, false, true, true)),
            new Entry("Eye stalk", TileFilter.flags(true, false, false, false, false)),
            new Entry("Pale slit eyes", TileFilter.flags(false, false, true, false, false)),
            new Entry("None", TileFilter.flags(false, false, false, false, false)),
            new Entry("Iris colour", TileFilter.flags(false, true, false, true, false)),
            new Entry("Iris colour, dark sclera", TileFilter.flags(false, true, false, false, false)),
            new Entry("Slit pupil on colour", TileFilter.flags(false, true, false, false, false)));

    private static List<Integer> kept(State s) {
        return TileFilter.kept(EYES, s);
    }

    @Test
    void noFilterKeepsEveryTile() {
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), kept(State.EMPTY));
        assertTrue(State.EMPTY.isEmpty());
        assertTrue(State.EMPTY.withQuery("   ").isEmpty(), "spaces are no search");
    }

    @Test
    void searchMatchesTheShownNameIgnoringCaseAndSpaces() {
        assertEquals(List.of(2, 6), kept(State.EMPTY.withQuery("slit")));
        assertEquals(List.of(2, 6), kept(State.EMPTY.withQuery("  SLIT ")));
        assertEquals(List.of(4, 5, 6), kept(State.EMPTY.withQuery("colour")));
    }

    @Test
    void eachChipKeepsOnlyItsTiles() {
        assertEquals(List.of(0, 1), kept(State.EMPTY.toggle(RACE)));
        assertEquals(List.of(4, 5, 6), kept(State.EMPTY.toggle(STYLE)), "the eye styles are one chip away");
        assertEquals(List.of(2), kept(State.EMPTY.toggle(STARRED)));
        assertEquals(List.of(0, 4), kept(State.EMPTY.toggle(WORN)));
        assertEquals(List.of(0), kept(State.EMPTY.toggle(GLOWS)));
    }

    @Test
    void chipsAndSearchCombineWithAnd() {
        assertEquals(List.of(4), kept(State.EMPTY.toggle(STYLE).toggle(WORN)));
        assertEquals(List.of(0), kept(State.EMPTY.toggle(RACE).toggle(GLOWS)));
        assertEquals(List.of(6), kept(State.EMPTY.toggle(STYLE).withQuery("slit")));
        assertEquals(List.of(), kept(State.EMPTY.toggle(STARRED).toggle(STYLE)));
    }

    @Test
    void aChipTurnsOffAgain() {
        State on = State.EMPTY.toggle(STYLE);
        assertEquals(Set.of(STYLE), on.chips());
        assertTrue(on.toggle(STYLE).isEmpty());
    }

    @Test
    void theEmptyStateIsOnlyForASlotWithTilesThatNoneMatch() {
        assertTrue(TileFilter.emptyState(EYES, State.EMPTY.withQuery("zzz")));
        assertTrue(TileFilter.emptyState(EYES, State.EMPTY.toggle(STARRED).toggle(GLOWS)));
        assertFalse(TileFilter.emptyState(EYES, State.EMPTY.withQuery("slit")));
        assertFalse(TileFilter.emptyState(List.of(), State.EMPTY.withQuery("zzz")), "a slot with no tiles at all is not a filter's empty state");
    }

    @Test
    void onlyTheChipsTheSlotHasAreShownPlusAnyThatIsOn() {
        assertEquals(List.of(RACE, STYLE, STARRED, WORN, GLOWS), TileFilter.shown(EYES, State.EMPTY));
        List<Entry> horns = List.of(new Entry("Large horns", TileFilter.flags(true, false, false, true, false)), new Entry("Ogre pair", TileFilter.flags(false, false, true, false, false)));
        assertEquals(List.of(RACE, STARRED, WORN), TileFilter.shown(horns, State.EMPTY), "no Style or Glows chip where no tile has them");
        assertEquals(List.of(RACE, STARRED, WORN, GLOWS), TileFilter.shown(horns, State.EMPTY.toggle(GLOWS)), "a chip that is on stays so it can be turned off");
    }
}
