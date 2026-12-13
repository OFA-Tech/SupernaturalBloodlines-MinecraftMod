package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel;
import org.junit.jupiter.api.Test;

/** Owner rule 2026-12-13: a gallery slot lists each piece once; when the race's look is a piece, that piece's own tile is the race's tile, with no second copy. */
class GalleryNoDuplicateTilesTest {
    /** The piece a tile shows: the race tile its piece, or its pieces together (GalleryParts.raceName), a piece tile its piece, None nothing. */
    private static String shows(SlotLooks.Tile t, List<String> raceIn) {
        return switch (t.kind()) {
            case RACE -> String.join(" + ", raceIn.stream().distinct().toList());
            case PIECE -> t.piece();
            case NONE -> "";
        };
    }

    @Test
    void noSlotOfAnyRaceListsAPieceTwice() throws Exception {
        var table = CosmeticsDataTest.table();
        LookAssets.Looks looks = CosmeticsDataTest.looks();
        List<String> twice = new ArrayList<>();
        int slots = 0;
        for (String race : CosmeticsDataTest.rows().keySet()) {
            String family = table.resolve(race).map(r -> r.family().id()).orElse("");
            LookAssets.LookSpec spec = looks.families().get(family);
            List<String> own = (spec == null ? looks.worn().getOrDefault(race, List.of()) : spec.of(race).pieces()).stream().map(LookAssets.PieceRef::name)
                    .filter(PieceNames.ALL::contains).distinct().toList();
            boolean humanBodied = spec == null || spec.of(race).humanBodied();
            List<String> tree = SlotOffer.treePieces(List.of(race + "|" + family), (r, f) -> LookAssets.piecesOf(looks, r, f), own);
            for (Form form : List.of(Form.HUMAN, Form.TRUE)) {
                for (Slot slot : SlotOffer.tabs()) {
                    List<String> variants = SlotOffer.variants(slot, tree, List.of());
                    List<String> raceIn = GalleryModel.raceInSlot(slot, own, form == Form.HUMAN, humanBodied);
                    String star = ShowLooks.star(race, form, slot);
                    boolean noneIsLook = star.isEmpty() && !variants.isEmpty() && ShowLooks.resetsToNone(race, form, slot);
                    List<SlotLooks.Tile> tiles = SlotLooks.raceTiles(slot, false, star, noneIsLook, raceIn, variants);
                    Set<String> seen = new HashSet<>();
                    for (SlotLooks.Tile t : tiles) {
                        String p = shows(t, raceIn);
                        if (!p.isEmpty() && !seen.add(p)) {
                            twice.add(race + " " + form + " " + slot + ": " + p + " in " + tiles);
                        }
                    }
                    slots++;
                }
            }
        }
        assertTrue(slots > 10_000, "every race and slot was checked: " + slots);
        assertTrue(twice.isEmpty(), twice.size() + " slots list a piece twice, e.g. " + twice.subList(0, Math.min(8, twice.size())));
    }
}
