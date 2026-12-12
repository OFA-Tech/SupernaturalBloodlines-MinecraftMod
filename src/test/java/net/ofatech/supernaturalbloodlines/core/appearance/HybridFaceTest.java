package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

class HybridFaceTest {
    @Test
    void onlyTheHybridKindsWearIt() {
        assertEquals(EnumSet.of(Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID), EnumSet.copyOf(java.util.Arrays.stream(Species.values()).filter(HybridFace::wears).toList()));
        assertFalse(HybridFace.wears(null));
    }

    @Test
    void numbersAreVampirismsOwnRanges() {
        assertTrue(HybridFace.valid(new LookPreset.Vampire(6, 16, true)));
        assertTrue(HybridFace.valid(HybridFace.DEFAULT));
        assertFalse(HybridFace.valid(new LookPreset.Vampire(7, 0, false)));
        assertFalse(HybridFace.valid(new LookPreset.Vampire(0, 17, false)));
        assertFalse(HybridFace.valid(new LookPreset.Vampire(-1, 0, false)));
        assertFalse(HybridFace.valid(null));
    }
}
