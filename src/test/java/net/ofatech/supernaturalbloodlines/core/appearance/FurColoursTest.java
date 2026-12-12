package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FurColoursTest {
    @Test
    void anOldSkinNumberMapsToTheAverageColourOfThatTexture() {
        assertEquals(0x180C06, FurColours.closestColour("BEAST", 0));
        assertEquals(0xD2D3D2, FurColours.closestColour("BEAST", 8), "the white wolf");
        assertEquals(0x9C6F5A, FurColours.closestColour("BEAST", 10));
        assertEquals(0xD1D1D0, FurColours.closestColour("SURVIVALIST", 8));
        assertEquals(0x280303, FurColours.closestColour("SURVIVALIST", 3), "the survivalist's textures differ a little from the beast's");
    }

    @Test
    void aNumberOutOfRangeIsTheNearestSkin() {
        assertEquals(FurColours.closestColour("BEAST", 10), FurColours.closestColour("BEAST", 99));
        assertEquals(FurColours.closestColour("BEAST", 0), FurColours.closestColour("BEAST", -4));
    }

    @Test
    void theDarkWolvesStayDarkAndThePaleOnesStayPale() {
        int dark = FurColours.closestColour("BEAST", 7);
        int pale = FurColours.closestColour("BEAST", 8);
        assertTrue(FurColours.toHsb(dark)[2] < 0.1f);
        assertTrue(FurColours.toHsb(pale)[2] > 0.8f);
    }

    @Test
    void hsbRoundTripsForTheSwatchesAndTheCorners() {
        for (int rgb : SlotCatalogPalette.COLOURS) {
            float[] hsb = FurColours.toHsb(rgb);
            int back = FurColours.fromHsb(hsb[0], hsb[1], hsb[2]);
            for (int shift : new int[] {16, 8, 0}) {
                assertTrue(Math.abs((rgb >> shift & 0xFF) - (back >> shift & 0xFF)) <= 1, Integer.toHexString(rgb) + " -> " + Integer.toHexString(back));
            }
        }
        assertEquals(0xFF0000, FurColours.fromHsb(0f, 1f, 1f));
        assertEquals(0x00FF00, FurColours.fromHsb(1f / 3f, 1f, 1f));
        assertEquals(0x0000FF, FurColours.fromHsb(2f / 3f, 1f, 1f));
        assertEquals(0x000000, FurColours.fromHsb(0.4f, 1f, 0f));
        assertEquals(0xFFFFFF, FurColours.fromHsb(0.4f, 0f, 1f));
        assertEquals(FurColours.fromHsb(0f, 1f, 1f), FurColours.fromHsb(1f, 1f, 1f), "hue 1 is hue 0");
    }

    @Test
    void theFurOfEachFormIsKeptApart() {
        WolfFur fur = WolfFur.NONE.with("BEAST", 0x336699);
        assertEquals(0x336699, fur.of("BEAST"));
        assertEquals(WolfFur.UNSET, fur.of("SURVIVALIST"));
        assertEquals(WolfFur.UNSET, fur.of("HUMAN"));
        assertEquals(fur, fur.with("HUMAN", 5), "the human form has no fur");
        assertEquals(WolfFur.NONE, fur.with("BEAST", -1));
        assertEquals(0x123456, new WolfFur(0x0A123456, -7).beast(), "bits above the colour are dropped, a negative number is unset");
        assertEquals(WolfFur.UNSET, new WolfFur(0xFF123456, 0).beast());
        assertEquals(WolfFur.UNSET, new WolfFur(0, -7).survivalist());
        assertTrue(WolfFur.hasFur("BEAST"));
        assertFalse(WolfFur.hasFur("HUMAN"));
        assertArrayEquals(new int[] {0, 0}, new int[] {new WolfFur(0, 0).beast(), new WolfFur(0, 0).survivalist()}, "black is a colour, not unset");
    }

    private static final class SlotCatalogPalette {
        static final int[] COLOURS = {0xD8B25A, 0xEDE3C8, 0x2B2B33, 0x8E1B22, 0x3A6FA8, 0x3F8A5C, 0xB9C2CC, 0x6A3FA0};
    }
}
