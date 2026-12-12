package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The human-form werewolf's rank-coloured eyes on a skin like the owner's: a dark fringe down to row 3, eyes a row lower than Steve's (rows 5 and 6, two rows tall),
 * white on the outside, dark on the inside. The eyes are painted from the {@link FaceMap} of the skin with the player's {@link FaceFit} applied, as every other face mark.
 */
class WolfGlowEyesOnTheOwnersSkinTest {
    private static final int RIM = 0xFFC21A;
    private static final int CORE = 0xFFFFC21A;

    private static final int[] OWNER = Faces.of(
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHH..HHH",
            "........",
            ".wd..dw.",
            ".wd..dw.",
            "...mm...");

    @AfterEach
    void unhook() {
        StudioHooks.installFaces(null);
    }

    private static Set<String> lit(int[] mask) {
        Set<String> out = new TreeSet<>();
        for (int i = 0; i < mask.length; i++) {
            if (mask[i] != 0) {
                out.add(i % 64 + "," + i / 64);
            }
        }
        return out;
    }

    @Test
    void theFinderReadsTheOwnersEyesAsTwoRowsTallOnRowFive() {
        FaceMap.Eyes e = FaceMap.of(OWNER, NO_OVERLAY).eyes();
        assertTrue(e.found());
        assertEquals(5, e.row());
        assertEquals(2, e.height());
        assertEquals(1, e.leftSclera(), "white on the outside");
        assertEquals(2, e.leftIris(), "dark on the inside");
        assertEquals(6, e.rightSclera());
        assertEquals(5, e.rightIris());
    }

    @Test
    void theGlowIsOnTheEyePixelsOnlyNotOnTheFringeOrTheBrowLine() {
        int[] mask = FaceMask.glowEyes(FaceMap.of(OWNER, NO_OVERLAY), false, 0xFFC21A, 0xFFC21A);
        // face x 8 to 15, y 8 to 15: the eyes are face columns 1, 2, 5, 6 on face rows 5 and 6
        assertEquals(Set.of("9,13", "10,13", "13,13", "14,13", "9,14", "10,14", "13,14", "14,14"), lit(mask));
        assertEquals(CORE, mask[13 * 64 + 10], "the iris is the core");
        assertEquals(CORE, mask[14 * 64 + 13]);
        assertEquals(0xFF000000 | RIM, mask[13 * 64 + 9], "the white round it is the rim");
    }

    @Test
    void theFaceFitOfThePlayerMovesAndResizesTheGlowLikeEveryOtherMark() {
        FaceMap found = FaceMap.of(OWNER, NO_OVERLAY);
        FaceMap oneRow = found.fitted(new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 1));
        assertEquals(Set.of("9,13", "10,13", "13,13", "14,13"), lit(FaceMask.glowEyes(oneRow, false, 0xFFC21A, 0xFFC21A)), "eye height 1 paints one row");
        FaceMap higher = found.fitted(new FaceFit(-1, 0, 0, 0, 0, 0, 0, 0, 0));
        assertEquals(4, higher.eyes().row());
        assertTrue(lit(FaceMask.glowEyes(higher, false, 0xFFC21A, 0xFFC21A)).contains("10,12"), "an eye row nudged up one lands on row 4");
    }

    @Test
    void theHooksFittedFaceIsTheFoundFaceWithThePlayersFitApplied() {
        FaceMap found = FaceMap.of(OWNER, NO_OVERLAY);
        StudioHooks.installFaces(id -> Optional.of(found));
        FaceFit oneRow = new FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 1);
        FaceMap fitted = StudioHooks.fittedFaceOf(java.util.UUID.randomUUID(), oneRow).orElseThrow();
        assertEquals(1, fitted.eyes().height(), "the preview paints from the fitted face, not the found one");
        assertEquals(2, StudioHooks.faceOf(java.util.UUID.randomUUID()).orElseThrow().eyes().height(), "what was found stays as found");
        assertEquals(found, StudioHooks.fittedFaceOf(java.util.UUID.randomUUID(), FaceFit.AUTO).orElseThrow(), "no fit: the found face");
        StudioHooks.installFaces(null);
        assertTrue(StudioHooks.fittedFaceOf(java.util.UUID.randomUUID(), oneRow).isEmpty());
    }
}
