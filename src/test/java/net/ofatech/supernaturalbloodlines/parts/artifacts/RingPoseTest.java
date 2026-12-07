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
    void theRingSitsOneToOneAndAHalfPixelsFromTheEndOfTheHand() {
        float fromEnd = 10f - RingPose.Y;
        assertTrue(fromEnd >= 1f && fromEnd <= 1.5f, "ring centre " + fromEnd + " px from the hand end");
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

    @Test
    void theStoneStandsAtMostSixTenthsOfAPixelOffTheSkinOnEveryPlayerArm() {
        for (boolean slim : new boolean[] {false, true}) {
            float hx = slim ? 1.5f : 2f;
            RingPose.Placement p = RingPose.onPlayer(slim, false);
            float stonePlane = p.out() + (hx + RingPose.MODEL_STONE_OUT) * p.scale();
            assertEquals(hx + 0.6f, stonePlane, 1e-4f, "slim=" + slim);
            float bandOuter = p.out() + (hx + 0.7f) * p.scale();
            assertTrue(bandOuter > hx + 0.25f, "the band clears the 0.25 px sleeve layer");
            assertTrue(bandOuter < hx + 0.6f);
        }
    }

    @Test
    void chestArmorLiftsTheRingToSixTenthsOffTheOnePixelShell() {
        for (boolean slim : new boolean[] {false, true}) {
            float hx = slim ? 1.5f : 2f;
            RingPose.Placement p = RingPose.onPlayer(slim, true);
            assertEquals(hx + 1f + 0.6f, p.out() + (hx + RingPose.MODEL_STONE_OUT) * p.scale(), 1e-4f);
            assertTrue(p.out() + (hx + 0.7f) * p.scale() > hx + 1f, "the band is outside the shell");
            assertEquals(RingPose.onPlayer(slim, false).scale(), p.scale(), "armor changes the place, not the size");
        }
    }

    @Test
    void theRingIsSmallItsFootprintOnTheHandFaceIsAtMostThreePixels() {
        for (boolean armored : new boolean[] {false, true}) {
            RingPose.Placement p = RingPose.onPlayer(false, armored);
            float footprint = RingPose.MODEL_SPAN * p.scale();
            assertTrue(footprint <= 3f, "footprint " + footprint);
            assertTrue(footprint < 4f, "never as wide as the arm: the band does not surround it");
            assertTrue(RingPose.MODEL_HOLE * p.scale() <= 2f, "the band's hole fits about one finger");
            assertTrue(RingPose.MODEL_HOLE * p.scale() >= 1f);
        }
    }

    @Test
    void theRingIsOnOneFingerAtTheFrontOfTheBackOfTheHandNotInTheMiddleOfTheArm() {
        RingPose.Placement p = RingPose.onPlayer(false, false);
        assertEquals(-0.5f, p.z());
        assertTrue(Math.abs(p.z()) + RingPose.MODEL_SPAN * p.scale() / 2f <= 2f, "inside the 4 px depth of the hand");
    }

    @Test
    void aCreatureArmAsWideAsThePlayersGetsThePlayersRing() {
        RingPose.Placement c = RingPose.onCreature(4f, 4f, false);
        RingPose.Placement p = RingPose.onPlayer(false, false);
        assertEquals(p.scale(), c.scale(), 1e-6f);
        assertEquals(p.out(), c.out(), 1e-6f);
        assertEquals(p.z(), c.z(), 1e-6f);
        assertEquals(RingPose.onPlayer(false, true).out(), RingPose.onCreature(4f, 4f, true).out(), 1e-6f);
    }

    @Test
    void theCreatureRingStaysSmallWhateverTheArmSize() {
        for (float size : new float[] {0.5f, 1f, 2f, 3f, 4f, 6f, 8f, 16f, 64f, 500f}) {
            RingPose.Placement p = RingPose.onCreature(size, size, false);
            float footprint = RingPose.MODEL_SPAN * p.scale();
            assertTrue(footprint <= 0.75f * size + 1e-4f, "size " + size + ": footprint " + footprint + " is over 3/4 of the face");
            assertTrue(footprint <= RingPose.MAX_FOOTPRINT + 1e-4f, "size " + size + ": footprint " + footprint);
            assertTrue(p.scale() > 0f);
            float stone = p.out() + (2f + RingPose.MODEL_STONE_OUT) * p.scale();
            assertEquals(size / 2f + 0.6f, stone, 1e-3f, "size " + size + ": the stone is 0.6 px off the skin");
        }
    }

    @Test
    void aBiggerCreatureGetsABiggerRingUpToTheLimit() {
        assertTrue(RingPose.onCreature(8f, 8f, false).scale() > RingPose.onCreature(4f, 4f, false).scale());
        assertEquals(RingPose.onCreature(16f, 16f, false).scale(), RingPose.onCreature(500f, 500f, false).scale(), 1e-6f);
    }

    @Test
    void theNarrowerSideOfTheArmSetsTheSize() {
        assertEquals(RingPose.onCreature(4f, 4f, false).scale(), RingPose.onCreature(12f, 4f, false).scale(), 1e-6f);
    }

    @Test
    void anArmWithNoSizeGetsThePlayersRing() {
        for (float size : new float[] {0f, -3f, Float.NaN}) {
            RingPose.Placement p = RingPose.onCreature(size, size, false);
            assertEquals(RingPose.onPlayer(false, false).scale(), p.scale());
            assertTrue(Float.isFinite(p.out()) && Float.isFinite(p.z()));
        }
    }

    @Test
    void theBoxOfTheClassicArmGivesTheSameSpotAsThePlayerConstants() {
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox right = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-3, 1, -2, 10, -2, 2, true);
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox left = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-1, 3, -2, 10, -2, 2, true);
        assertEquals(RingPose.offsetX(false, false), right.cx());
        assertEquals(RingPose.offsetX(false, true), left.cx());
        assertEquals(RingPose.Y, right.anchorY());
        net.ofatech.supernaturalbloodlines.core.raceform.ArmBox slim = new net.ofatech.supernaturalbloodlines.core.raceform.ArmBox(-2, 1, -2, 10, -2, 2, true);
        assertEquals(RingPose.offsetX(true, false), slim.cx());
    }
}
