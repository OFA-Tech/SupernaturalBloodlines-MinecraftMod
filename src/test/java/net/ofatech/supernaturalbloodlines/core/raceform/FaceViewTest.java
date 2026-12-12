package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import org.junit.jupiter.api.Test;

class FaceViewTest {
    private static final int RED = 0xFFE01010;

    private static int px(int[] pixels, int x, int y) {
        return pixels[y * 8 + x];
    }

    @Test
    void theFaceIsDrawnAsItIsWithNothingOverIt() {
        int[] out = FaceView.compose(Faces.STEVE, null, true, List.of(), List.of());
        assertEquals(Faces.STEVE[4 * 8 + 1] | 0xFF000000, px(out, 1, 4));
        assertEquals(64, out.length);
    }

    @Test
    void aMarkMadeForTheFaceLayerLandsOnTheRowFitPutsItOn() {
        FaceMap m = FaceMap.of(Faces.FRINGE_LOW_EYES, NO_OVERLAY).fitted(FaceFit.AUTO.with(FaceFit.EYE_ROW, 1));
        int[] kak = FaceMask.paint("kakugan", m, false);
        int[] out = FaceView.compose(Faces.FRINGE_LOW_EYES, NO_OVERLAY, true, List.of(kak), List.of());
        assertEquals(6, m.eyes().row());
        assertEquals(RED, px(out, 2, 6));
        assertEquals(Faces.FRINGE_LOW_EYES[5 * 8 + 2] | 0xFF000000, px(out, 2, 5), "and not on the skin's own eyes any more");
    }

    @Test
    void theHatLayerCoversAMarkOfTheFaceLayerButNotOneMadeForItself() {
        int[] shades = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, shades);
        int[] onFace = FaceMask.paint("kakugan", m, false);
        int[] onHat = FaceMask.paint("kakugan", m, true);
        assertEquals(0xFF0A0A0A, px(FaceView.compose(Faces.STEVE, shades, true, List.of(onFace), List.of()), 2, 4), "the solid hat pixel hides the mark under it");
        assertEquals(RED, px(FaceView.compose(Faces.STEVE, shades, true, List.of(), List.of(onHat)), 2, 4), "a mark made for the hat layer is over it");
        assertEquals(RED, px(FaceView.compose(Faces.STEVE, shades, false, List.of(onFace), List.of()), 2, 4), "with the hat layer off the face's mark shows");
    }

    @Test
    void vampirismsEyesFittedToTheSkinShowOnTheSkinsEyes() {
        int[] eyes0 = new int[64 * 64];
        for (int x : new int[] {1, 2, 5, 6}) {
            eyes0[(8 + 4) * 64 + 8 + x] = RED;
        }
        FaceMap m = FaceMap.of(Faces.FRINGE_LOW_EYES, NO_OVERLAY);
        int[] out = FaceView.compose(Faces.FRINGE_LOW_EYES, NO_OVERLAY, true, List.of(VampireFace.eyes(eyes0, m, false, false)), List.of());
        for (int x : new int[] {1, 2, 5, 6}) {
            assertEquals(RED, px(out, x, 5), "the red sits on row 5, where this skin's eyes are");
            assertEquals(Faces.FRINGE_LOW_EYES[4 * 8 + x] | 0xFF000000, px(out, x, 4), "and the fringe on row 4 stays clear of it");
        }
    }

    @Test
    void aHalfSeeThroughMarkBlendsWithWhatIsUnderIt() {
        int[] veil = new int[64 * 64];
        veil[(8 + 3) * 64 + 8 + 3] = 0x80FFFFFF;
        int below = Faces.STEVE[3 * 8 + 3] | 0xFF000000;
        int shown = px(FaceView.compose(Faces.STEVE, null, true, List.of(veil), List.of()), 3, 3);
        assertEquals(0xFF, shown >>> 24);
        assertEquals(((below >> 16 & 0xFF) * 127 + 255 * 128) / 255, shown >> 16 & 0xFF);
    }

    @Test
    void aMissingFaceIsBlackNotACrash() {
        assertEquals(0xFF000000, px(FaceView.compose(null, null, true, List.of(), List.of()), 0, 0));
    }
}
