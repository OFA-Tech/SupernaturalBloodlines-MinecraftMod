package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Skin Layers 3D's voxel shell, as our paint and pieces have to meet it. */
class SkinShellTest {
    private static final SkinShell.Sizes DEFAULTS = SkinShell.Sizes.DEFAULT;

    @Test
    void aFaceMaskKeepsItsOwnPixelsAndGetsACopyOnTheHat() {
        int[] mask = FaceMask.paint("kakugan", FaceMap.of(Faces.STEVE, Faces.NO_OVERLAY), false);
        int[] out = SkinShell.withOuterCopy(mask);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 32; x++) {
                assertEquals(mask[y * 64 + x], out[y * 64 + x], "a base pixel changed at " + x + "," + y);
            }
        }
        // the kakugan's four pixels (9..14, 12) are also on the hat's front face, 32 to the right
        for (int x : new int[] {9, 10, 13, 14}) {
            assertEquals(mask[12 * 64 + x], out[12 * 64 + x + 32], "no hat copy at " + (x + 32) + ",12");
        }
        assertEquals(8, java.util.Arrays.stream(out).filter(p -> p != 0).count(), "only the copies were added");
    }

    @Test
    void withTheSkinTheHatGetsPaintOnlyWhereItHasAVoxel() {
        int[] mask = FaceMask.paint("kakugan", FaceMap.of(Faces.STEVE, Faces.NO_OVERLAY), false);
        int[] skin = new int[64 * 64];
        skin[12 * 64 + 9 + 32] = 0xFF3C281E; // a strand of hair in front of the left eye's outer pixel: a voxel there
        int[] out = SkinShell.withOuterCopy(mask, skin);
        assertEquals(mask[12 * 64 + 9], out[12 * 64 + 9 + 32], "the voxel in front of the eye did not take the paint");
        for (int x : new int[] {10, 13, 14}) {
            assertEquals(0, out[12 * 64 + x + 32], "paint floats on an empty hat pixel at " + (x + 32));
        }
        for (int i = 0; i < 64 * 32; i++) {
            if (i % 64 < 32) {
                assertEquals(mask[i], out[i], "a base pixel changed");
            }
        }
    }

    @Test
    void aPieceOnTheOuterLayerIsClearedWhereTheSkinHasNoVoxel() {
        int[] texture = new int[64 * 64];
        java.util.Arrays.fill(texture, 0xFF00FF00);
        int[] skin = new int[64 * 64];
        skin[(32 + 4 + 5) * 64 + 16 + 4 + 2] = 0xFF963C3C; // one jacket pixel on the front
        SkinShell.onlyWhereVoxels(texture, skin, false);
        assertEquals(0xFF00FF00, texture[(32 + 4 + 5) * 64 + 16 + 4 + 2], "the jacket's voxel lost its paint");
        assertEquals(0, texture[(32 + 4 + 5) * 64 + 16 + 4 + 3], "paint left where the jacket has no voxel");
        assertEquals(0xFF00FF00, texture[(16 + 4 + 5) * 64 + 16 + 4 + 2], "the base body was cleared");
    }

    @Test
    void aMaskMadeForTheHatIsCopiedDownToTheFaceAndTheHatsOwnPixelsWin() {
        int[] mask = new int[64 * 64];
        mask[12 * 64 + 41] = 0xFF112233;          // on the hat
        mask[13 * 64 + 9] = 0xFF445566;           // on the face
        mask[13 * 64 + 41] = 0xFF778899;          // on the hat, over a face pixel that is also painted
        int[] out = SkinShell.withOuterCopy(mask);
        assertEquals(0xFF112233, out[12 * 64 + 9], "the hat's paint was not copied to the face");
        assertEquals(0xFF445566, out[13 * 64 + 9], "a face pixel painted on its own was overwritten");
        assertEquals(0xFF778899, out[13 * 64 + 41]);
        assertEquals(mask.length, out.length);
    }

    @Test
    void aPieceNetIsCopiedOntoTheOuterLayerOfItsPart() {
        // a 64x32 piece texture whose body cube (uv 16,16, 8x12x4) is filled with one colour, an arm cube (uv 40,16) with another
        int[] src = new int[64 * 32];
        SkinShell.Box body = new SkinShell.Box(16, 16, 8, 12, 4);
        SkinShell.Box arm = new SkinShell.Box(40, 16, 4, 12, 4);
        fill(src, 64, body, 0xFF00FF00);
        fill(src, 64, arm, 0xFF0000FF);
        int[] out = new int[64 * 64];
        SkinShell.copyNet(src, 64, 32, body, SkinShell.outer("body", false), out);
        SkinShell.copyNet(src, 64, 32, arm, SkinShell.outer("right_arm", false), out);
        SkinShell.copyNet(src, 64, 32, arm, SkinShell.outer("left_arm", false), out);
        assertEquals(0xFF00FF00, out[(32 + 4) * 64 + 16 + 4], "the jacket's front is not the piece's body front");
        assertEquals(0xFF0000FF, out[(32 + 4) * 64 + 40 + 4], "the right sleeve is not the piece's arm");
        assertEquals(0xFF0000FF, out[(48 + 4) * 64 + 48 + 4], "the left sleeve is not the piece's arm");
        assertEquals(0, out[(16 + 4) * 64 + 16 + 4], "the base body was painted");
        // a slim sleeve is three wide: its net is two pixels narrower and still fully painted
        int[] slim = new int[64 * 64];
        SkinShell.copyNet(src, 64, 32, arm, SkinShell.outer("right_arm", true), slim);
        SkinShell.Box s = SkinShell.outer("right_arm", true);
        assertEquals(3, s.w());
        assertEquals(0xFF0000FF, slim[(s.v() + s.d()) * 64 + s.u() + 2 * (s.w() + s.d()) - 1], "the slim sleeve's back is not painted to its end");
        assertEquals(0, slim[(s.v() + s.d()) * 64 + s.u() + 2 * (s.w() + s.d())], "painted past the slim sleeve's net");
    }

    private static void fill(int[] px, int w, SkinShell.Box b, int argb) {
        for (int y = b.v(); y < b.v() + b.d() + b.h(); y++) {
            for (int x = b.u(); x < b.u() + 2 * (b.w() + b.d()); x++) {
                px[y * w + x] = argb;
            }
        }
    }

    @Test
    void theShellStandsOutAsSkinLayersScalesItsVoxels() {
        // the hat's top stands 0.33 over the head (read off shots), its face 0.72 forward (1.18 about the head's middle)
        assertEquals(0.33f, SkinShell.protrusion("head", SkinShell.Face.TOP, DEFAULTS), 1e-4f);
        assertEquals(0.72f, SkinShell.protrusion("head", SkinShell.Face.FRONT, DEFAULTS), 1e-4f);
        // the jacket: 0.3 at the chest and back, 0.2 at the sides; a sleeve 0.3 all round
        assertEquals(0.3f, SkinShell.protrusion("body", SkinShell.Face.BACK, DEFAULTS), 1e-4f);
        assertEquals(0.2f, SkinShell.protrusion("body", SkinShell.Face.LEFT, DEFAULTS), 1e-4f);
        // a sleeve is scaled about the shoulder: 0.45 on the outside of a classic arm, 0.3 on a slim one, 0.15 inside, 0.3 front and back
        assertEquals(0.45f, SkinShell.protrusion("right_arm", SkinShell.Face.RIGHT, DEFAULTS), 1e-4f);
        assertEquals(0.3f, SkinShell.protrusion("left_arm", SkinShell.Face.LEFT, DEFAULTS, true), 1e-4f);
        assertEquals(0.15f, SkinShell.protrusion("right_arm", SkinShell.Face.LEFT, DEFAULTS), 1e-4f);
        assertEquals(0.3f, SkinShell.protrusion("right_arm", SkinShell.Face.FRONT, DEFAULTS), 1e-4f);
    }

    @Test
    void aPieceOnAVoxelIsPushedOutByTheShellAndOneOnBareSkinStays() {
        int[] skin = new int[64 * 64];
        // the hat's top face (x 40..47, y 0..7) is hair; the hat's front is empty
        for (int y = 0; y < 8; y++) {
            for (int x = 40; x < 48; x++) {
                skin[y * 64 + x] = 0xFF3C281E;
            }
        }
        // a horn rooted on the top of the head, over hair: pushed up (y is down in model space) by the head's top protrusion
        Optional<float[]> horn = SkinShell.push("head", 2f, -9f, 0f, skin, false, DEFAULTS);
        assertTrue(horn.isPresent(), "a horn on hair voxels stays buried");
        assertArrayEquals(new float[] {0f, -0.43f, 0f}, horn.get(), 1e-4f);
        // tusks in front of the mouth, where the hat has no pixels: no voxels there, so they stay on the face
        assertTrue(SkinShell.push("head", 0f, -1f, -4.5f, skin, false, DEFAULTS).isEmpty(), "a piece over bare skin moved");
        // a wing on the back of a jacket with a back: pushed back by the jacket's 0.3, and just past it (CLEAR) so no face of it flickers against the voxels'
        int[] jacket = new int[64 * 64];
        SkinShell.Box j = SkinShell.outer("body", false);
        for (int y = j.v() + j.d(); y < j.v() + j.d() + j.h(); y++) {
            for (int x = j.u() + 2 * j.d() + j.w(); x < j.u() + 2 * (j.d() + j.w()); x++) {
                jacket[y * 64 + x] = 0xFF963C3C;
            }
        }
        Optional<float[]> wing = SkinShell.push("body", 3f, 4f, 5f, jacket, false, DEFAULTS);
        assertTrue(wing.isPresent(), "a wing over the jacket's back stays buried");
        assertArrayEquals(new float[] {0f, 0f, 0.4f}, wing.get(), 1e-4f);
        // Souka's horns are rooted on the sides of the head (pivots at x = -4 and 4, three pixels down): over a hood's sides they move out sideways
        int[] hood = new int[64 * 64];
        for (int y = 8; y < 16; y++) {
            for (int x = 32; x < 64; x++) {
                hood[y * 64 + x] = 0xFF963C3C;
            }
        }
        assertArrayEquals(new float[] {-0.82f, 0f, 0f}, SkinShell.push("head", -4f, -5f, 0f, hood, false, DEFAULTS).orElseThrow(), 1e-4f);
        assertArrayEquals(new float[] {0.82f, 0f, 0f}, SkinShell.push("head", 4f, -5f, 0f, hood, false, DEFAULTS).orElseThrow(), 1e-4f);
        // a horn already standing 0.2 off the top moves only what the shell still buries; one standing clear of it does not move
        assertArrayEquals(new float[] {0f, -0.23f, 0f}, SkinShell.push("head", 2f, -9f, 0f, skin, false, DEFAULTS, f -> 0.2f).orElseThrow(), 1e-4f);
        assertTrue(SkinShell.push("head", 2f, -9f, 0f, skin, false, DEFAULTS, f -> 1f).isEmpty(), "a horn clear of the shell moved");
        // a part with no outer layer of its own (none in the table) is never pushed
        assertTrue(SkinShell.push("tail", 0f, 0f, 5f, jacket, false, DEFAULTS).isEmpty());
    }

    @Test
    void aSkinPieceIsThinnedToJustOverTheSkinSoTheVoxelsStandOutOfIt() {
        // the scales' body cube: origin (-4, 0, -2), 8x12x4, inflated 0.35; thinned to 0.08
        SkinShell.Thin t = SkinShell.thin(-4f, 0f, -2f, 8f, 12f, 4f, 0.35f);
        assertArrayEquals(new float[] {0f, 6f, 0f}, new float[] {t.cx(), t.cy(), t.cz()}, 1e-5f);
        assertEquals((4f + SkinShell.THIN) / 4.35f, t.sx(), 1e-5f);
        assertEquals((6f + SkinShell.THIN) / 6.35f, t.sy(), 1e-5f);
        assertEquals((2f + SkinShell.THIN) / 2.35f, t.sz(), 1e-5f);
        // the thin skin sits under the shell's outside on every face, so the voxels show through it
        assertTrue(2f + SkinShell.THIN < 2f + SkinShell.protrusion("body", SkinShell.Face.FRONT, DEFAULTS));
        assertTrue(4f + SkinShell.THIN < 4f + SkinShell.protrusion("body", SkinShell.Face.LEFT, DEFAULTS));
    }
}
