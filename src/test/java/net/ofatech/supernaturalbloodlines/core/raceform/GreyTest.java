package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GreyTest {
    private static int r(int argb) {
        return argb >> 16 & 0xff;
    }

    private static int g(int argb) {
        return argb >> 8 & 0xff;
    }

    private static int b(int argb) {
        return argb & 0xff;
    }

    @Test
    void noGreyAndNoTintLeavesAPixelAlone() {
        assertEquals(0xffc87a50, Grey.pixel(0xffc87a50, 0f, Tint.NONE));
    }

    @Test
    void fullGreyGivesEqualChannelsAtTheLuminance() {
        int out = Grey.pixel(0xffc87a50, 1f, Tint.NONE);
        assertEquals(r(out), g(out));
        assertEquals(g(out), b(out));
        int lum = Math.round(0.299f * 0xc8 + 0.587f * 0x7a + 0.114f * 0x50);
        assertTrue(Math.abs(r(out) - lum) <= 1, "luminance " + lum + " got " + r(out));
    }

    @Test
    void partialGreyKeepsSomeColourButLessThanTheSkin() {
        int skin = 0xffc87a50;
        int out = Grey.pixel(skin, 0.7f, Tint.NONE);
        assertTrue(r(out) - b(out) > 0, "still a little warm");
        assertTrue(r(out) - b(out) < r(skin) - b(skin), "less spread than the skin");
    }

    @Test
    void theTintDarkensAfterTheGrey() {
        int plain = Grey.pixel(0xffc87a50, 1f, Tint.NONE);
        int dark = Grey.pixel(0xffc87a50, 1f, 0x808080);
        assertTrue(r(dark) < r(plain) && Math.abs(r(dark) - r(plain) / 2) <= 1);
    }

    @Test
    void alphaIsKeptAndAnEmptyPixelStaysEmpty() {
        assertEquals(0x80, Grey.pixel(0x80c87a50, 1f, 0xd0d0d0) >>> 24);
        assertEquals(0, Grey.pixel(0x00000000, 1f, 0xd0d0d0) >>> 24);
    }

    @Test
    void theAmountIsClamped() {
        assertEquals(Grey.pixel(0xffc87a50, 1f, Tint.NONE), Grey.pixel(0xffc87a50, 7f, Tint.NONE));
        assertEquals(0xffc87a50, Grey.pixel(0xffc87a50, -3f, Tint.NONE));
    }
}
