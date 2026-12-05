package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class HumanLikeDataTest {
    @Test
    void anAddAndARemoveAreSavedAndLoadedAgain() {
        HumanLikeData d = new HumanLikeData();
        d.add("tensura:slime");
        d.remove("tensura:elf");
        HumanLikeData back = HumanLikeData.load(d.save(new CompoundTag(), null), null);
        assertEquals(Set.of("tensura:slime"), back.added());
        assertEquals(Set.of("tensura:elf"), back.removed());
    }

    @Test
    void anAddCancelsARemoveOfTheSameRaceAndTheOtherWayAround() {
        HumanLikeData d = new HumanLikeData();
        d.remove("tensura:elf");
        d.add("tensura:elf");
        assertTrue(d.added().contains("tensura:elf") && !d.removed().contains("tensura:elf"));
        d.remove("tensura:elf");
        assertTrue(d.removed().contains("tensura:elf") && !d.added().contains("tensura:elf"));
    }

    @Test
    void resetClearsBothAndSaysItChanged() {
        HumanLikeData d = new HumanLikeData();
        d.add("tensura:slime");
        d.remove("tensura:elf");
        d.setDirty(false);
        d.reset();
        assertTrue(d.added().isEmpty() && d.removed().isEmpty());
        assertTrue(d.isDirty(), "a reset must be saved");
    }

    @Test
    void aWorldWithNoFileHasNoEdits() {
        HumanLikeData back = HumanLikeData.load(new CompoundTag(), null);
        assertFalse(!back.added().isEmpty() || !back.removed().isEmpty());
    }
}
