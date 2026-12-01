package net.ofatech.supernaturalbloodlines.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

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

    @Test
    void theInitializerKeepsTheSavedStore() {
        assertTrue(SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/bite/MobBloodInitializer.java").contains("MobBloodStorage.initial("),
                "MobBloodInitializer must go through MobBloodStorage.initial, or a reload refills a drained mob");
    }
}
