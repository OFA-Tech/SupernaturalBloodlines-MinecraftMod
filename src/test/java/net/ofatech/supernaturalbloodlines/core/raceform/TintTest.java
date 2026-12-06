package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TintTest {
    @Test
    void parsesOnlySixDigitHex() {
        assertEquals(0xe0663a, Tint.parse("#e0663a"));
        assertEquals(0xABCDEF, Tint.parse("#ABCDEF"));
        assertEquals(Tint.NONE, Tint.parse("e0663a"));
        assertEquals(Tint.NONE, Tint.parse("#fff"));
        assertEquals(Tint.NONE, Tint.parse("#gg0000"));
        assertEquals(Tint.NONE, Tint.parse(null));
    }

    @Test
    void multiplyScalesEachChannelAndKeepsAlpha() {
        assertEquals(0x80ff0000, Tint.multiply(0x80ffffff, 0xff0000));
        assertEquals(0xff808000, Tint.multiply(0xffffffff, 0x808000) | 0xff000000);
        assertEquals(0xff000000, Tint.multiply(0xff123456, 0x000000));
        assertEquals(0xff123456, Tint.multiply(0xff123456, 0xffffff));
    }
}
