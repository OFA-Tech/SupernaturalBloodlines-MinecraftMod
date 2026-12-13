package net.ofatech.supernaturalbloodlines.parts.artifacts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** One test per row of the table in art/items/RING_RENDER.md, so a typo in an offset or a file name fails by name. */
class RingPoseTest {
    @Test
    void classicRight() {
        assertEquals(-1.0f, RingPose.offsetX(false, false));
        assertEquals("curio/sun_ring", RingPose.modelFile("sun_ring", false, false));
    }

    @Test
    void classicLeft() {
        assertEquals(1.0f, RingPose.offsetX(false, true));
        assertEquals("curio/sun_ring_left", RingPose.modelFile("sun_ring", false, true));
    }

    @Test
    void slimRight() {
        assertEquals(-0.5f, RingPose.offsetX(true, false));
        assertEquals("curio/moon_ring_slim", RingPose.modelFile("moon_ring", true, false));
    }

    @Test
    void slimLeft() {
        assertEquals(0.5f, RingPose.offsetX(true, true));
        assertEquals("curio/resurrection_ring_slim_left", RingPose.modelFile("resurrection_ring", true, true));
    }

    @Test
    void theRingIsMeasuredFromTheEndFaceOfTheArmCube() {
        assertEquals(10f, RingPose.END_Y, "the arm cube of a vanilla arm part runs from y -2 to y 10; its end (fist) face is at 10");
    }

    @Test
    void theTurnPutsTheStoneOfEveryModelOnTheOutwardSideOfTheEndFace() throws Exception {
        for (String ring : RingPose.RINGS) {
            for (int v = 0; v < 4; v++) {
                boolean slim = (v & 1) != 0;
                boolean left = (v & 2) != 0;
                float[] x = xRange(ring, slim, left);
                float stoneSide = (8f - x[0]) > (x[1] - 8f) ? -1f : 1f;
                double a = Math.toRadians(RingPose.turnDegrees(left));
                assertEquals(0.0, stoneSide * Math.cos(a), 1e-6, ring + " slim=" + slim + " left=" + left + ": the stone no longer points sideways");
                assertEquals(1.0, stoneSide * Math.sin(a), 1e-6, ring + " slim=" + slim + " left=" + left + ": the stone points down the arm (+y), away from it");
            }
        }
    }



    @Test
    void firstSlotIsTheRightArmSecondIsTheLeftAndASingleRingGoesRight() {
        assertFalse(RingPose.left(0));
        assertTrue(RingPose.left(1));
    }

    @Test
    void everyVariantOfEveryRingShips() {
        for (String ring : RingPose.RINGS) {
            for (int v = 0; v < 4; v++) {
                String path = "/assets/supernaturalbloodlines/models/" + RingPose.modelFile(ring, (v & 1) != 0, (v & 2) != 0) + ".json";
                assertNotNull(RingPoseTest.class.getResource(path), "missing worn model " + path);
            }
        }
    }

    @Test
    void everyRingHasItsWornTextureAndTheModelsPointAtIt() throws Exception {
        for (String ring : RingPose.RINGS) {
            String texture = "/assets/supernaturalbloodlines/textures/item/3d/curio_" + ring + ".png";
            assertNotNull(RingPoseTest.class.getResource(texture), "missing worn texture " + texture);
            for (int v = 0; v < 4; v++) {
                String path = "/assets/supernaturalbloodlines/models/" + RingPose.modelFile(ring, (v & 1) != 0, (v & 2) != 0) + ".json";
                try (var in = RingPoseTest.class.getResourceAsStream(path)) {
                    String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    assertTrue(json.contains("supernaturalbloodlines:item/3d/curio_" + ring + "\""), path + " does not use " + texture);
                }
            }
        }
    }

    @Test
    void theHandOfAnIndexAndTheIndexOfAHandAgree() {
        for (int index = 0; index < 6; index++) {
            assertEquals(index % 2 == 1, RingPose.left(index));
        }
        assertEquals(0, RingPose.firstIndex(false));
        assertEquals(1, RingPose.firstIndex(true));
    }

    @Test
    void onlyTheLowestSlotOfAHandIsDrawn() {
        assertEquals(0, RingPose.drawnIndex(java.util.List.of(0, 1, 2, 3), false));
        assertEquals(1, RingPose.drawnIndex(java.util.List.of(0, 1, 2, 3), true));
        assertEquals(3, RingPose.drawnIndex(java.util.List.of(2, 3), true));
        assertEquals(-1, RingPose.drawnIndex(java.util.List.of(0, 2), true));
        assertEquals(-1, RingPose.drawnIndex(java.util.List.of(), false));
    }

    @Test
    void curiosHidesTheRealRingWhenItsEyeIsOffButAlwaysShowsTheCosmeticOne() {
        assertEquals(RingPose.Show.REAL, RingPose.show(true, true, false));
        assertEquals(RingPose.Show.NONE, RingPose.show(true, false, false));
        assertEquals(RingPose.Show.COSMETIC, RingPose.show(false, false, false));
        assertEquals(RingPose.Show.COSMETIC, RingPose.show(false, true, false));
    }

    @Test
    void accessoriesToggleHidesTheCosmeticRingToo() {
        assertEquals(RingPose.Show.NONE, RingPose.show(false, false, true));
        assertEquals(RingPose.Show.COSMETIC, RingPose.show(false, true, true));
        assertEquals(RingPose.Show.REAL, RingPose.show(true, true, true));
        assertEquals(RingPose.Show.NONE, RingPose.show(true, false, true));
    }

    private static float[] xRange(String ring, boolean slim, boolean left) throws Exception {
        String json;
        try (var in = RingPoseTest.class.getResourceAsStream("/assets/supernaturalbloodlines/models/" + RingPose.modelFile(ring, slim, left) + ".json")) {
            json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"from\":\\s*\\[\\s*([-\\d.]+),[^\\]]*\\],\\s*\"to\":\\s*\\[\\s*([-\\d.]+),").matcher(json);
        float min = 99, max = -99;
        while (m.find()) {
            min = Math.min(min, Float.parseFloat(m.group(1)));
            max = Math.max(max, Float.parseFloat(m.group(2)));
        }
        return new float[] {min, max};
    }

    /** Extents of a worn model from its json, in model pixels about the centre (8, 8, 8): {outward x of the stone, z span, y span}. */
    private static float[] extents(String ring, boolean slim, boolean left) throws Exception {
        String path = "/assets/supernaturalbloodlines/models/" + RingPose.modelFile(ring, slim, left) + ".json";
        String json;
        try (var in = RingPoseTest.class.getResourceAsStream(path)) {
            json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "\"from\":\\s*\\[\\s*([-\\d.]+),\\s*([-\\d.]+),\\s*([-\\d.]+)\\s*\\],\\s*\"to\":\\s*\\[\\s*([-\\d.]+),\\s*([-\\d.]+),\\s*([-\\d.]+)\\s*\\]").matcher(json);
        float minX = 99, maxX = -99, minY = 99, maxY = -99, minZ = 99, maxZ = -99;
        while (m.find()) {
            minX = Math.min(minX, Float.parseFloat(m.group(1)));
            minY = Math.min(minY, Float.parseFloat(m.group(2)));
            minZ = Math.min(minZ, Float.parseFloat(m.group(3)));
            maxX = Math.max(maxX, Float.parseFloat(m.group(4)));
            maxY = Math.max(maxY, Float.parseFloat(m.group(5)));
            maxZ = Math.max(maxZ, Float.parseFloat(m.group(6)));
        }
        return new float[] {left ? maxX - 8f : 8f - minX, maxZ - minZ, maxY - minY};
    }

    @Test
    void theConstantsDescribeTheShippedModels() throws Exception {
        for (String ring : RingPose.RINGS) {
            for (int v = 0; v < 4; v++) {
                boolean slim = (v & 1) != 0;
                boolean left = (v & 2) != 0;
                float[] e = extents(ring, slim, left);
                assertEquals((slim ? 1.5f : 2f) + RingPose.MODEL_STONE_OUT, e[0], 0.05f, ring + " stone plane (the highlight pixels stand 0.03 px proud of the stone)");
                assertEquals(RingPose.MODEL_SPAN, e[1], 1e-3f, ring + " z span");
                assertTrue(e[2] <= RingPose.MODEL_HEIGHT + 1e-3f, ring + " height");
            }
        }
    }

    /** The ring seen from the end of the arm: it spans {@code MODEL_HEIGHT * scale} across the arm (x) and {@code MODEL_SPAN * scale} front to back (z), centred at (0, z). */
    private static void assertInsideFace(RingPose.Placement p, float width, float depth, String what) {
        assertTrue(RingPose.MODEL_HEIGHT * p.scale() / 2f <= width / 2f, what + ": inside the face across the arm");
        assertTrue(Math.abs(p.z()) + RingPose.MODEL_SPAN * p.scale() / 2f <= depth / 2f + 1e-4f, what + ": inside the face front to back");
    }

    @Test
    void theStoneStandsSixTenthsOfAPixelOffTheEndFaceOnEveryPlayerArm() {
        for (boolean slim : new boolean[] {false, true}) {
            float hx = slim ? 1.5f : 2f;
            RingPose.Placement p = RingPose.onPlayer(slim);
            assertEquals(0.6f, p.out() + (hx + RingPose.MODEL_STONE_OUT) * p.scale(), 1e-4f, "slim=" + slim + ": the stone plane, beyond the end face (+y)");
            float bandOuter = p.out() + (hx + 0.7f) * p.scale();
            assertTrue(bandOuter > 0.25f, "the band clears the 0.25 px sleeve layer, which covers the end face too");
            assertTrue(bandOuter < 0.6f);
        }
    }

    @Test
    void theRingLiesOnTheEndFaceInsideItsRectangleAndNeverOnASideFace() {
        for (boolean slim : new boolean[] {false, true}) {
            RingPose.Placement p = RingPose.onPlayer(slim);
            assertInsideFace(p, slim ? 3f : 4f, 4f, "slim=" + slim);
            assertTrue(p.z() <= 0f, "centred or toward the front (-z), never behind the middle");
        }
    }

    @Test
    void theRingIsSmallItsFootprintOnTheEndFaceIsAtMostThreePixels() {
        RingPose.Placement p = RingPose.onPlayer(false);
        float footprint = RingPose.MODEL_SPAN * p.scale();
        assertTrue(footprint <= 3f, "footprint " + footprint);
        assertTrue(footprint < 4f, "never as wide as the arm: the band does not surround it");
        assertTrue(RingPose.MODEL_HOLE * p.scale() <= 2f, "the band's hole fits about one finger");
        assertTrue(RingPose.MODEL_HOLE * p.scale() >= 1f);
        assertEquals(0.4f, RingPose.SCALE, "the owner liked this size");
    }

    @Test
    void theRingIsJustOffCentreTowardTheFrontOfTheFist() {
        assertEquals(-0.5f, RingPose.onPlayer(false).z());
    }

    @Test
    void aCreatureArmAsWideAsThePlayersGetsThePlayersRing() {
        RingPose.Placement c = RingPose.onCreature(4f, 4f);
        RingPose.Placement p = RingPose.onPlayer(false);
        assertEquals(p.scale(), c.scale(), 1e-6f);
        assertEquals(p.out(), c.out(), 1e-6f);
        assertEquals(p.z(), c.z(), 1e-6f);
    }

    @Test
    void theCreatureRingStaysSmallAndOnItsEndFaceWhateverTheArmSize() {
        for (float size : new float[] {0.5f, 1f, 2f, 3f, 4f, 6f, 8f, 16f, 64f, 500f}) {
            RingPose.Placement p = RingPose.onCreature(size, size);
            float footprint = RingPose.MODEL_SPAN * p.scale();
            assertTrue(footprint <= 0.75f * size + 1e-4f, "size " + size + ": footprint " + footprint + " is over 3/4 of the face");
            assertTrue(footprint <= RingPose.MAX_FOOTPRINT + 1e-4f, "size " + size + ": footprint " + footprint);
            assertTrue(p.scale() > 0f);
            assertInsideFace(p, size, size, "size " + size);
            float stone = p.out() + (2f + RingPose.MODEL_STONE_OUT) * p.scale();
            assertEquals(0.6f, stone, 1e-3f, "size " + size + ": the stone is 0.6 px off the end face");
        }
    }

    @Test
    void aBiggerCreatureGetsABiggerRingUpToTheLimit() {
        assertTrue(RingPose.onCreature(8f, 8f).scale() > RingPose.onCreature(4f, 4f).scale());
        assertEquals(RingPose.onCreature(16f, 16f).scale(), RingPose.onCreature(500f, 500f).scale(), 1e-6f);
    }

    @Test
    void theNarrowerSideOfTheArmSetsTheSize() {
        assertEquals(RingPose.onCreature(4f, 4f).scale(), RingPose.onCreature(12f, 4f).scale(), 1e-6f);
        assertInsideFace(RingPose.onCreature(12f, 4f), 12f, 4f, "a wide, shallow hand");
        assertInsideFace(RingPose.onCreature(4f, 12f), 4f, 12f, "a narrow, deep hand");
    }

    @Test
    void anArmWithNoSizeGetsThePlayersRing() {
        for (float size : new float[] {0f, -3f, Float.NaN}) {
            RingPose.Placement p = RingPose.onCreature(size, size);
            assertEquals(RingPose.onPlayer(false).scale(), p.scale());
            assertTrue(Float.isFinite(p.out()) && Float.isFinite(p.z()));
        }
    }

    /** Plan task 6: each worn model has one child per metal, pointing at that metal's sprite of its palette (decoded by ItemRampsSource). */
    @Test
    void everyWornPieceHasAChildPerMetalThatUsesThatMetalsSprite() throws Exception {
        assertEquals(java.util.List.of("silver", "iron", "gold", "netherite"), RingPose.METALS, "the order of the metal item property and the item_ramps palette");
        java.util.List<String> arms = new java.util.ArrayList<>(RingPose.RINGS);
        arms.addAll(RingPose.BRACELETS);
        for (String metal : RingPose.METALS) {
            for (String piece : arms) {
                for (int v = 0; v < 4; v++) {
                    assertChild(RingPose.modelFile(piece, (v & 1) != 0, (v & 2) != 0, metal), piece, metal);
                }
            }
            for (String piece : RingPose.NECKLACES) {
                assertEquals("curio/" + piece + "_" + metal, RingPose.modelFile(piece, true, true, metal), "a locket has no arm variants");
                assertChild(RingPose.modelFile(piece, false, false, metal), piece, metal);
            }
        }
    }

    private static void assertChild(String file, String piece, String metal) throws Exception {
        String path = "/assets/supernaturalbloodlines/models/" + file + ".json";
        try (var in = RingPoseTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing worn model " + path);
            String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(json.contains("supernaturalbloodlines:item/3d/curio_" + piece + "_" + metal + "\""), path + " does not use the " + metal + " sprite");
        }
    }

    @Test
    void theBraceletSitsOnePixelUpTheArmFromTheRingAndItsStoneFitsTheFace() {
        assertTrue(RingPose.BRACELET_Y + RingPose.BRACELET_HEIGHT / 2f <= RingPose.END_Y - 1f, "a free pixel row between the band and the end face the ring lies on");
        assertTrue(RingPose.BRACELET_Y - RingPose.BRACELET_HEIGHT / 2f >= RingPose.END_Y - 3f, "still at the wrist, not up the forearm");
        for (float face : new float[] {3f, 4f}) {
            assertTrue(RingPose.BRACELET_STONE <= RingPose.MAX_FACE_SHARE * face, "the stone takes at most 3/4 of a " + face + " px face");
        }
    }

    @Test
    void theBraceletHugsTheArmJustOutsideTheSleeveLayer() throws Exception {
        for (String piece : RingPose.BRACELETS) {
            for (int v = 0; v < 4; v++) {
                boolean slim = (v & 1) != 0;
                boolean left = (v & 2) != 0;
                float hx = slim ? 1.5f : 2f;
                float[] e = extents(RingPose.modelFile(piece, slim, left));
                assertTrue(e[0] >= hx + 0.5f && e[0] <= hx + 1.5f, piece + " slim=" + slim + " left=" + left + ": the stone stands just off the outer face (" + e[0] + ")");
                assertEquals(4f + 2 * 0.47f, e[1], 1e-3f, piece + ": the band goes round the 4 px deep arm, just outside the 0.25 px sleeve layer");
                assertTrue(e[2] <= RingPose.BRACELET_HEIGHT + 0.41f, piece + ": a band, not a cuff (" + e[2] + ")");
            }
        }
    }

    @Test
    void theLocketHangsOnTheUpperChestJustOutsideTheJacketLayer() throws Exception {
        for (String piece : RingPose.NECKLACES) {
            String json = json("curio/" + piece);
            float[] b = bounds(json);
            assertTrue(b[5] > 10.25f && b[5] < 11.5f, piece + ": the locket's front (" + b[5] + ") lies on the chest, outside the 0.25 px jacket layer");
            assertTrue(b[1] >= 8.5f, piece + ": the locket hangs in the upper half of the chest (body y 4 to 16), not at the belt (" + b[1] + ")");
            assertTrue(b[4] <= 16.5f, piece + ": the chain lies on the shoulders, not over the head");
        }
    }

    private static String json(String file) throws Exception {
        try (var in = RingPoseTest.class.getResourceAsStream("/assets/supernaturalbloodlines/models/" + file + ".json")) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ} of a model's elements. */
    private static float[] bounds(String json) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "\"from\":\\s*\\[\\s*([-\\d.]+),\\s*([-\\d.]+),\\s*([-\\d.]+)\\s*\\],\\s*\"to\":\\s*\\[\\s*([-\\d.]+),\\s*([-\\d.]+),\\s*([-\\d.]+)\\s*\\]").matcher(json);
        float[] b = {99, 99, 99, -99, -99, -99};
        while (m.find()) {
            for (int i = 0; i < 3; i++) {
                b[i] = Math.min(b[i], Float.parseFloat(m.group(i + 1)));
                b[i + 3] = Math.max(b[i + 3], Float.parseFloat(m.group(i + 4)));
            }
        }
        return b;
    }

    /** As {@link #extents(String, boolean, boolean)} for any worn model file. */
    private static float[] extents(String file) throws Exception {
        float[] b = bounds(json(file));
        boolean left = file.endsWith("_left");
        return new float[] {left ? b[3] - 8f : 8f - b[0], b[5] - b[2], b[4] - b[1]};
    }

    @Test
    void theBoxOfTheClassicArmGivesTheSameSpotAsThePlayerConstants() {
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox right = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-3, 1, -2, 10, -2, 2, true);
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox left = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-1, 3, -2, 10, -2, 2, true);
        assertEquals(RingPose.offsetX(false, false), right.cx());
        assertEquals(RingPose.offsetX(false, true), left.cx());
        assertEquals(RingPose.END_Y, right.handY());
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox slim = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-2, 1, -2, 10, -2, 2, true);
        assertEquals(RingPose.offsetX(true, false), slim.cx());
    }
}
