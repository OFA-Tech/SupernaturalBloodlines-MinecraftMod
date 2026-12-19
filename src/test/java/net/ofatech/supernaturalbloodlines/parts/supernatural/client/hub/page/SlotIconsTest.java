package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import org.junit.jupiter.api.Test;

/** The compact gallery's slot icons: one of ours for every slot, 12 x 12, in the three greys, no two alike. */
class SlotIconsTest {
    @Test
    void everySlotHasItsOwnTwelveByTwelveIcon() {
        Set<List<String>> seen = new HashSet<>();
        // the Werewolves page's wolf slots are text tabs: they borrow their race slot's icon, never shown as a tab of their own
        for (Slot s : java.util.Arrays.stream(Slot.values()).filter(x -> !x.wolf()).toList()) {
            List<String> rows = SlotIcons.rows(s);
            assertEquals(SlotIcons.SIZE, rows.size(), s + " rows");
            for (String row : rows) {
                assertEquals(SlotIcons.SIZE, row.length(), s + " row " + row);
                assertTrue(row.chars().allMatch(ch -> ".#o+*".indexOf(ch) >= 0), s + " has a pixel that is no grey: " + row);
            }
            assertTrue(String.join("", rows).contains("#"), s + " has no outline");
            assertTrue(seen.add(rows), s + " looks like another slot's icon");
        }
    }

    /** Owner 2026-12-13: the icons have real colours (ivory horns, red wings, a coloured iris, brown hair), not one brown silhouette. */
    @Test
    void iconsHaveRealColours() {
        assertTrue(hue(SlotIcons.colour(Slot.HORNS)) == 'w', "horns are ivory");
        assertEquals('r', hue(SlotIcons.colour(Slot.WINGS)), "wings are red");
        assertEquals('o', hue(SlotIcons.colour(Slot.HAIR)), "hair is brown");
        int iris = SlotIcons.accent(Slot.EYES);
        assertTrue(String.join("", SlotIcons.rows(Slot.EYES)).contains("*"), "the eye has an iris");
        assertEquals('b', hue(iris), "the iris is blue");
        assertEquals('w', hue(SlotIcons.colour(Slot.EYES)), "the white of the eye");
        Set<Integer> colours = new HashSet<>();
        for (Slot s : Slot.values()) {
            colours.add(SlotIcons.colour(s));
        }
        assertTrue(colours.size() >= 12, "most slots have a colour of their own: " + colours.size());
    }

    /** Readable in the light Grimoire and the dark Blood Moon and Tensura: a dark outline round a body light enough to see on a dark page. */
    @Test
    void everyIconReadsOnALightAndADarkPage() {
        for (Slot s : Slot.values()) {
            int[] px = SlotIcons.palette(s, false);
            assertTrue(luma(px[0]) < 80, s + " outline too light for parchment: " + Integer.toHexString(px[0]));
            assertTrue(luma(px[1]) > 70, s + " body too dark for a dark page: " + Integer.toHexString(px[1]));
            assertTrue(luma(px[2]) > luma(px[1]), s + " highlight not lighter");
        }
    }

    /** A locked slot stays greyed: no colour at all, faded. */
    @Test
    void aLockedIconIsGreyAndFaded() {
        for (Slot s : Slot.values()) {
            for (int c : SlotIcons.palette(s, true)) {
                int r = c >> 16 & 0xFF;
                int g = c >> 8 & 0xFF;
                int b = c & 0xFF;
                assertTrue(r == g && g == b, s + " locked pixel has colour: " + Integer.toHexString(c));
                assertTrue(c >>> 24 < 0xFF, s + " locked pixel is not faded");
            }
        }
    }

    private static int luma(int argb) {
        return ((argb >> 16 & 0xFF) * 299 + (argb >> 8 & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
    }

    /** A rough colour name: w(hite/ivory), r(ed), o(range/brown), b(lue), g(reen), v(iolet), n(eutral). */
    private static char hue(int rgb) {
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        if (hsb[1] < 0.25f) {
            return hsb[2] > 0.75f ? 'w' : 'n';
        }
        float h = hsb[0] * 360;
        return h < 15 || h >= 330 ? 'r' : h < 50 ? 'o' : h < 160 ? 'g' : h < 250 ? 'b' : 'v';
    }

    @Test
    void theGreysAreShadesOfTheTint() {
        assertEquals(0x000000, SlotIcons.shade(0xFF8040, 0));
        assertEquals(0xFF8040, SlotIcons.shade(0xFF8040, 100));
        assertNotEquals(SlotIcons.shade(0xFF8040, 40), SlotIcons.shade(0xFF8040, 78));
    }
}
