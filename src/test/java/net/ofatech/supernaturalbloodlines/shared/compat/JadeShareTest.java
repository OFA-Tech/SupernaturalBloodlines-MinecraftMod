package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class JadeShareTest {
    @Test
    void onlyAVampireSeesTheBloodOfAMobThatHasAPool() {
        assertTrue(JadeShare.bloodShown(true, false, 20));
        assertFalse(JadeShare.bloodShown(false, false, 20), "a viewer who is not a vampire");
        assertFalse(JadeShare.bloodShown(true, true, 20), "a player's blood is theirs");
        assertFalse(JadeShare.bloodShown(true, false, 0), "no pool, nothing to show");
        assertFalse(JadeShare.bloodShown(false, true, 0));
    }

    @Test
    void whatIsNotShownSendsAnEmptyTag() {
        assertTrue(JadeShare.writeBlood(false, false, 10, 20).isEmpty());
        assertTrue(JadeShare.writeBlood(true, true, 10, 20).isEmpty());
        assertTrue(JadeShare.writeBlood(true, false, 10, 0).isEmpty());
    }

    @Test
    void theBloodTagCarriesExactlyTwoKeysAndIsClamped() {
        CompoundTag tag = JadeShare.writeBlood(true, false, 14, 20);
        assertEquals(java.util.Set.of(JadeShare.BLOOD, JadeShare.MAX), tag.getAllKeys());
        assertEquals(new JadeShare.Blood(14, 20), JadeShare.readBlood(tag).orElseThrow());
        assertEquals(new JadeShare.Blood(20, 20), JadeShare.readBlood(JadeShare.writeBlood(true, false, 99, 20)).orElseThrow(), "blood above the pool is clamped");
        assertEquals(new JadeShare.Blood(0, 20), JadeShare.readBlood(JadeShare.writeBlood(true, false, -5, 20)).orElseThrow(), "negative blood is clamped");
    }

    @Test
    void theCocoonTagCarriesOneKey() {
        assertEquals(java.util.Set.of(JadeShare.COCOON_OPEN), JadeShare.writeCocoon(true).getAllKeys());
        assertTrue(JadeShare.writeCocoon(true).getBoolean(JadeShare.COCOON_OPEN));
        assertFalse(JadeShare.writeCocoon(false).getBoolean(JadeShare.COCOON_OPEN));
    }

    @Test
    void everyKeyAProviderWritesIsInTheWireList() {
        assertEquals(java.util.Set.of("sb_blood", "sb_max", "sb_cocoon_open"), JadeShare.KEYS);
    }

    @Test
    void readingIgnoresOtherProvidersKeysAndPartialReadings() {
        CompoundTag merged = JadeShare.writeBlood(true, false, 5, 10);
        merged.putString("someone_elses_key", "x");
        assertEquals(new JadeShare.Blood(5, 10), JadeShare.readBlood(merged).orElseThrow());
        CompoundTag half = new CompoundTag();
        half.putInt(JadeShare.BLOOD, 5);
        assertTrue(JadeShare.readBlood(half).isEmpty(), "a reading without its pool is no reading");
        assertTrue(JadeShare.readBlood(new CompoundTag()).isEmpty());
    }
}
