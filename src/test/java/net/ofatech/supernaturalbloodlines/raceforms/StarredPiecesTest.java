package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import org.junit.jupiter.api.Test;

/** Owner 2026-12-12: a show character's own features are starred gallery options sorted first, never a race's default. */
class StarredPiecesTest {
    private static final String DATA = """
            {"dragons": [], "drake": {}, "bodies": {"spirit": {"names": ["gnome"], "offer": "tree", "starred": ["gnome"]}},
             "pieces": {"crest": {"slot": "HEAD", "starred": true}, "ring": {"slot": "HEAD"}},
             "shows": {"s": ["crest", "ring", "gnome"]},
             "races": {"r": {"show": "s", "defaults": {"TRUE": {"set": [%s]}}}}}""";

    @Test
    void theDataRefusesACharactersFeatureAsARaceDefault() {
        assertDoesNotThrow(() -> ShowData.parse(DATA.formatted("\"ring\"")));
        assertThrows(IllegalArgumentException.class, () -> ShowData.parse(DATA.formatted("\"crest\"")));
        assertThrows(IllegalArgumentException.class, () -> ShowData.parse(DATA.formatted("\"gnome\"")), "a starred body is refused too");
    }

    @Test
    void starredTilesComeFirstAndTheRestKeepTheirOrder() {
        var race = new SlotLooks.Tile(SlotLooks.Kind.RACE, "");
        var none = new SlotLooks.Tile(SlotLooks.Kind.NONE, "");
        var plain = new SlotLooks.Tile(SlotLooks.Kind.PIECE, "horns_curved");
        var a = new SlotLooks.Tile(SlotLooks.Kind.PIECE, "ifrit_horns");
        var b = new SlotLooks.Tile(SlotLooks.Kind.PIECE, "ifrit_horns_swept");
        assertEquals(List.of(a, b, race, plain, none), ShowLooks.starredFirst(List.of(race, plain, a, b, none)));
    }

    @Test
    void noRaceInTheModsDataStartsWithAStarredPiece() {
        // the real file loads (ShowData.get() would throw), and no default names a starred piece
        ShowData.get().races().forEach((race, r) -> r.defaults().values().forEach(d -> d.set().forEach(p -> assertFalse(ShowLooks.starred(p), race + " starts with " + p))));
    }
}
