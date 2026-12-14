package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.GreyRamp;
import org.junit.jupiter.api.Test;

/** Owner 2026-12-13: a Custom colour for the iris, the sclera, hair and every piece's colour row (appearance protocol 12), checked by the server. */
class SlotChoiceCustomTest {
    // a type kept by #1925 (Souka's Round eyes now read as Natural, NaturalEyesTest)
    private static final SlotChoice EYES = new SlotChoice(Optional.of(List.of("milim_eyes_slit")), SlotChoice.custom(0x2FA8A0), 0, 0, 100, false, SlotChoice.custom(0x101010));

    @Test
    void theServerKeepsACustomColourAndDropsAnythingElse() {
        assertEquals(EYES, EYES.cleaned(Slot.EYES));
        assertEquals(-1, EYES.withTint(0x2000005).cleaned(Slot.EYES).tint(), "not a Custom colour nor a palette index");
        assertEquals(-1, EYES.withSclera(7).cleaned(Slot.EYES).sclera(), "a sclera is only a Custom colour");
        assertEquals(-1, new SlotChoice(Optional.empty(), -1, 0, 0, 100, false, SlotChoice.custom(0xFF0000)).cleaned(Slot.HORNS).sclera(), "a sclera only in Eyes");
        assertEquals(SlotChoice.custom(0xC0FFEE), new SlotChoice(Optional.empty(), SlotChoice.custom(0xC0FFEE), 0, 0, 100, false).cleaned(Slot.WINGS).tint());
        assertEquals(3, new SlotChoice(Optional.empty(), 3, 0, 0, 100, false).cleaned(Slot.HAIR).tint(), "a palette index stays");
    }

    @Test
    void skinColourIsKeptOnlyForEyeChannels() {
        var skin = EYES.withTint(SlotChoice.SKIN_COLOUR).withSclera(SlotChoice.SKIN_COLOUR);
        assertEquals(skin, skin.cleaned(Slot.EYES));
        assertEquals(-1, skin.cleaned(Slot.HORNS).tint());
        assertEquals(-1, skin.cleaned(Slot.HORNS).sclera());
    }

    @Test
    void theWireAndTheSaveCarryTheSclera() {
        var buf = Unpooled.buffer();
        SlotChoice.STREAM.encode(buf, EYES);
        assertEquals(EYES, SlotChoice.STREAM.decode(buf));
        var json = SlotChoice.CODEC.encodeStart(JsonOps.INSTANCE, EYES).getOrThrow();
        assertEquals(EYES, SlotChoice.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    /** Saved data from before (no sclera field) loads as it was: its own sclera, the same look (#1869). */
    @Test
    void anOldSaveLoadsWithItsOwnSclera() {
        var old = com.google.gson.JsonParser.parseString("{\"pieces\":[\"crimson_eyes\"],\"tint\":2}");
        SlotChoice c = SlotChoice.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(-1, c.sclera());
        assertEquals(new SlotChoice(Optional.of(List.of("crimson_eyes")), 2, 0, 0, 100, false), c);
    }

    @Test
    void aCustomIrisAndScleraRecolourAnEyeMask() {
        int[] own = FaceMask.eyeColours("souka_eyes");
        int[] mask = FaceMask.recolour("souka_eyes", FaceMap.STEVE, false, 0x2FA8A0, 0x101010, -1);
        int[] before = FaceMask.paint("souka_eyes", FaceMap.STEVE, false);
        boolean iris = false;
        boolean sclera = false;
        for (int i = 0; i < mask.length; i++) {
            if (before[i] == own[0]) {
                assertEquals(0xFF2FA8A0, mask[i]);
                iris = true;
            } else if (before[i] == own[1]) {
                assertEquals(0xFF101010, mask[i]);
                sclera = true;
            } else {
                assertEquals(before[i], mask[i]);
            }
        }
        assertTrue(iris && sclera);
        assertEquals(java.util.Arrays.toString(before), java.util.Arrays.toString(FaceMask.recolour("souka_eyes", FaceMap.STEVE, false, -1, -1, -1)), "no colour: the piece's own");
    }

    @Test
    void anIrisOnlyEyeGetsAScleraWhenOneIsChosen() {
        int[] mask = FaceMask.recolour("gold_eyes", FaceMap.STEVE, false, -1, 0xEEEEEE, -1);
        FaceMap.Eyes e = FaceMap.STEVE.eyes();
        assertEquals(0xFFEEEEEE, mask[(8 + e.row()) * 64 + 8 + e.leftSclera()]);
    }

    @Test
    void aGreyRampKeepsTheLightAndShade() {
        int[] grey = GreyRamp.of(new int[] {0xFF804020, 0xFF402010, 0});
        assertEquals(0xFFFFFFFF, grey[0], "the brightest is white");
        assertTrue((grey[1] & 0xFF) < 0xFF && (grey[1] & 0xFF) > 0x60);
        assertEquals(0, grey[2]);
    }

    @Test
    void customEyesOnABodyOfOursAreItsRampsInTheColours() {
        assertEquals("dnewt_slit", ShowLooks.customEyes("dnewt_slit", SlotChoice.DEFAULT));
        assertEquals("dnewt_slit#2fa8a0#", ShowLooks.customEyes("dnewt_slit", SlotChoice.DEFAULT.withTint(SlotChoice.custom(0x2FA8A0))));
        int pixel = ShowLooks.paint(0xFFfe01a1, -1, -1, -1, "dnewt_slit#2fa8a0#", "veldora_blue");
        assertEquals(0x2FA8A0, ShowLooks.ramp(0x2FA8A0)[1]);
        assertTrue((pixel & 0xFFFFFF) == ShowLooks.ramp(0x2FA8A0)[0] || (pixel & 0xFFFFFF) == ShowLooks.ramp(0x2FA8A0)[1], Integer.toHexString(pixel));
    }
}
