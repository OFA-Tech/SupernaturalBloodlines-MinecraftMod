package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SkinBaseTest {
    @Test
    void aLoneBoneGetsABase() {
        assertArrayEquals(new boolean[] {true}, SkinBase.bases(List.of("bone_overlay")));
        assertArrayEquals(new boolean[] {false, true}, SkinBase.bases(List.of("horns_small", "stone_overlay")));
    }

    @Test
    void aPieceLaidOverAnotherSkinStaysAPattern() {
        assertArrayEquals(new boolean[] {true, false}, SkinBase.bases(List.of("oni_skin", "bone_overlay")));
        assertArrayEquals(new boolean[] {false, false}, SkinBase.bases(List.of("fur_overlay", "bone_overlay")));
    }

    @Test
    void opaqueSkinsAndMarksNeedNone() {
        assertArrayEquals(new boolean[] {false, false, false, false}, SkinBase.bases(List.of("fur_overlay", "scale_overlay", "ghoul_veins", "doll_joints")));
        assertTrue(SkinBase.bases(List.of()).length == 0);
    }
}
