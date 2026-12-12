package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Luminous' odd eyes inside the Vampirism eye draw. */
class OddEyesTest {
    @Test
    void luminousOddEyesWorkWithEveryVampirismEyeStyleAndWithGlow() {
        int[] odd = FaceMask.oddEyes("luminous_eyes");
        var map = FaceMap.STEVE;
        for (var style : EyeStyle.values()) {
            for (boolean dark : new boolean[] {false, true}) {
                int stored = style.store(dark);
                int[] all = VampireEyes.paint(Faces.STEVE, Faces.NO_OVERLAY, map, stored, false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL, odd[0], odd[1]);
                int[] plain = VampireEyes.paint(Faces.STEVE, Faces.NO_OVERLAY, map, stored, false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL);
                assertTrue(java.util.Arrays.equals(all, plain) == false, style + " dark=" + dark + ": the odd colours change the eyes");
                int lit = 0;
                for (int i = 0; i < all.length; i++) {
                    lit += all[i] != 0 ? 1 : 0;
                    assertEquals(all[i] != 0, plain[i] != 0, style + ": the same pixels are painted");
                }
                assertTrue(lit > 0);
            }
        }
        int row = (8 + 4) * 64;
        int[] fullStyle = VampireEyes.paint(Faces.STEVE, Faces.NO_OVERLAY, map, EyeStyle.IRIS_WHITE.store(false), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL, odd[0], odd[1]);
        assertEquals(0xffb01230, fullStyle[row + 10], "crimson iris on the left");
        assertEquals(0xff8ccbf0, fullStyle[row + 13], "sky blue iris on the right");
        int[] bright = VampireEyes.paint(Faces.STEVE, Faces.NO_OVERLAY, map, EyeStyle.IRIS_WHITE.store(false), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.BRIGHT, odd[0], odd[1]);
        assertEquals(0xffb01230, bright[row + 10], "when the eyes glow the iris pixels are the bright layer, in their own colours");
        assertEquals(0xff8ccbf0, bright[row + 13]);
        int[] ranked = VampireEyes.paint(Faces.STEVE, Faces.NO_OVERLAY, map, 0, false, 0xFFC21A, 0xFFC21A, VampireEyes.Layer.ALL, odd[0], odd[1]);
        assertEquals(0xffffc21a, ranked[row + 10], "a werewolf rank's colour still wins");
    }
}
