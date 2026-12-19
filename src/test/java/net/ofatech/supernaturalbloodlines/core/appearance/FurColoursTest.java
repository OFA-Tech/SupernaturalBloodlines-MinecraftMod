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

    /** Owner bug (jar DEE52122): Custom on the human form started from a near-black average, so the ears looked unchanged after the click. */
    @Test
    void theHumanFormsCustomStartsFromTheColourItsSwatchShows() {
        for (int skin = 0; skin < 3; skin++) {
            int start = FurColours.customStart("HUMAN", skin);
            assertEquals(FurColours.swatch(FurColours.closestColour("HUMAN", skin)), start, "skin " + skin);
            assertTrue(FurColours.toHsb(start)[2] >= 0.33f, "skin " + skin + " starts too dark to see: " + Integer.toHexString(start));
            assertTrue(FurColours.toHsb(FurColours.closestColour("HUMAN", skin))[2] < 0.12f, "the measured average is the near-black one");
        }
        assertEquals(FurColours.closestColour("BEAST", 3), FurColours.customStart("BEAST", 3), "a wolf's fur keeps the exact average");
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
        assertEquals(5, fur.with("HUMAN", 5).of("HUMAN"), "the human form's ears have a colour of their own");
        assertEquals(0x336699, fur.with("HUMAN", 5).beast());
        assertEquals(fur, fur.with("BEAST4L", 5), "a form with nothing to colour is left alone");
        assertEquals(WolfFur.NONE, fur.with("BEAST", -1));
        assertEquals(0x123456, new WolfFur(0x0A123456, -7).beast(), "bits above the colour are dropped, a negative number is unset");
        assertEquals(WolfFur.UNSET, new WolfFur(0xFF123456, 0).beast());
        assertEquals(WolfFur.UNSET, new WolfFur(0, -7).survivalist());
        assertTrue(WolfFur.hasFur("BEAST"));
        assertTrue(WolfFur.hasFur("HUMAN"));
        assertFalse(WolfFur.hasFur("BEAST4L"));
        assertArrayEquals(new int[] {0, 0}, new int[] {new WolfFur(0, 0).beast(), new WolfFur(0, 0).survivalist()}, "black is a colour, not unset");
        assertEquals(WolfFur.UNSET, new WolfFur(0, 0).ears(), "the two-number form (data saved before the ears) has no ears colour");
    }

    @Test
    void theEarsHaveThreePresetsInTheirOwnColours() {
        assertEquals(3, FurColours.presets("HUMAN"));
        assertEquals(11, FurColours.presets("BEAST"));
        assertEquals(0x190E09, FurColours.closestColour("HUMAN", 0), "brown");
        assertEquals(0x1C0304, FurColours.closestColour("HUMAN", 2), "dark red");
    }

    @Test
    void aSwatchLiftsADarkSkinToABrightnessItCanShowAndKeepsItsHue() {
        for (String form : new String[] {"BEAST", "SURVIVALIST", "HUMAN"}) {
            for (int i = 0; i < FurColours.presets(form); i++) {
                int own = FurColours.closestColour(form, i);
                int shown = FurColours.swatch(own);
                assertTrue(FurColours.toHsb(shown)[2] >= 0.33f, form + " " + i);
                if (FurColours.toHsb(own)[1] > 0.3f) {
                    assertEquals(FurColours.toHsb(own)[0], FurColours.toHsb(shown)[0], 0.02f, "hue of " + form + " " + i);
                }
            }
        }
        assertEquals(0xD2D3D2, FurColours.swatch(0xD2D3D2), "a pale skin is shown as it is");
    }

    private static final class SlotCatalogPalette {
        static final int[] COLOURS = {0xD8B25A, 0xEDE3C8, 0x2B2B33, 0x8E1B22, 0x3A6FA8, 0x3F8A5C, 0xB9C2CC, 0x6A3FA0};
    }
}
