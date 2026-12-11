package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.EquipmentSlot;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

class SlotCatalogTest {
    @Test
    void everyPieceHasExactlyOneSlot() {
        for (String p : PieceNames.ALL) {
            assertTrue(SlotCatalog.slotOf(p).isPresent(), p);
        }
        long total = Arrays.stream(Slot.values()).mapToLong(s -> SlotCatalog.pieces(s).size()).sum();
        assertEquals(PieceNames.ALL.size(), total);
    }

    @Test
    void hairIsEmptyAndHornsInOrder() {
        assertEquals(List.of(), SlotCatalog.pieces(Slot.HAIR));
        assertEquals(List.of("horns_small", "horns_large", "horns_curved", "horn_single"), SlotCatalog.pieces(Slot.HORNS));
    }

    @Test
    void unknownPieceHasNoSlot() {
        assertTrue(SlotCatalog.slotOf("not_a_piece").isEmpty());
    }

    @Test
    void armourOfSlots() {
        assertEquals(Optional.of(EquipmentSlot.HEAD), Slot.HORNS.armour());
        assertEquals(Optional.of(EquipmentSlot.CHEST), Slot.WINGS.armour());
        assertEquals(Optional.of(EquipmentSlot.LEGS), Slot.TAIL.armour());
        assertEquals(Optional.empty(), Slot.AURA.armour());
    }

    @Test
    void paletteHasEightColours() {
        assertEquals(8, SlotCatalog.PALETTE.size());
    }

    @Test
    void keyIsLowercaseName() {
        assertEquals("horns", Slot.HORNS.key());
    }
}
