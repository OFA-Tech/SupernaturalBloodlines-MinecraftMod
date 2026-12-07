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
    void theBandIsTheLowestPixelOfTheArm() {
        assertEquals(9.5f, RingPose.Y);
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

    @Test
    void withoutArmorTheBandIsNotScaled() {
        assertEquals(1f, RingPose.scaleX(false, false));
        assertEquals(1f, RingPose.scaleX(true, false));
        assertEquals(1f, RingPose.scaleZ(false));
    }

    @Test
    void chestArmorLiftsTheBandClearOfTheOnePixelShellOnBothArmWidths() {
        // inner face of the band: half width + 0.3 clear of the skin; the armor shell reaches half width + 1
        assertEquals(2f + RingPose.ARMOR_CLEARANCE, (2f + 0.3f) * RingPose.scaleX(false, true), 1e-4f);
        assertEquals(1.5f + RingPose.ARMOR_CLEARANCE, (1.5f + 0.3f) * RingPose.scaleX(true, true), 1e-4f);
        assertEquals(2f + RingPose.ARMOR_CLEARANCE, (2f + 0.3f) * RingPose.scaleZ(true), 1e-4f);
        assertTrue(RingPose.ARMOR_CLEARANCE > 1.0f);
    }

    @Test
    void theSlimBandIsScaledMoreThanTheClassicOneBecauseItStartsCloserToTheAxis() {
        assertTrue(RingPose.scaleX(true, true) > RingPose.scaleX(false, true));
    }
}
