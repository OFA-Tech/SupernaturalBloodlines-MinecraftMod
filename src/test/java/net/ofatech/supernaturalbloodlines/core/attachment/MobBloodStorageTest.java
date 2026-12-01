package net.ofatech.supernaturalbloodlines.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The rule; the initializer's use of it is pinned in the world by MobBloodJoinGameTests. */
class MobBloodStorageTest {
    @Test
    void aDrainedMobStaysDrainedWhenItJoinsAgain() {
        MobBloodStorage drained = new MobBloodStorage(0, 40);
        assertEquals(drained, MobBloodStorage.initial(drained, 20f), "a chunk reload refilled a drained mob");
        assertEquals(new MobBloodStorage(7, 40), MobBloodStorage.initial(new MobBloodStorage(7, 40), 20f));
    }

    @Test
    void aMobWithNoStoreGetsAFullPool() {
        assertEquals(new MobBloodStorage(40, 40), MobBloodStorage.initial(null, 20f));
        assertEquals(new MobBloodStorage(40, 40), MobBloodStorage.initial(MobBloodStorage.NONE, 20f));
    }
}
