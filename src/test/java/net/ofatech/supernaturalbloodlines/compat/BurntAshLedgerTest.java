package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshLedger;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules.Ash;
import org.junit.jupiter.api.Test;

/** The positions waiting for their ash survive a save and a reload. */
class BurntAshLedgerTest {
    private static final Ash ASH = new Ash(ResourceLocation.fromNamespaceAndPath("supernaturalbloodlines", "white_oak_ash"), 1);

    @Test
    void anEntryRoundTripsThroughTheSave() {
        BurntAshLedger ledger = new BurntAshLedger();
        BlockPos pos = new BlockPos(-12, 64, 301);
        ledger.add(pos, ASH, 500);
        CompoundTag saved = ledger.save(new CompoundTag(), null);
        BurntAshLedger back = BurntAshLedger.load(saved, null);
        assertEquals(1, back.size());
        BurntAshLedger.Entry entry = back.entries().get(pos.asLong());
        assertEquals(ASH, entry.ash());
        assertEquals(500, entry.since());
    }

    @Test
    void removingAnEntryLeavesNothingToSave() {
        BurntAshLedger ledger = new BurntAshLedger();
        BlockPos pos = new BlockPos(1, 2, 3);
        ledger.add(pos, ASH, 0);
        ledger.remove(pos.asLong());
        assertTrue(BurntAshLedger.load(ledger.save(new CompoundTag(), null), null).entries().isEmpty());
    }

    @Test
    void aSecondEntryForTheSamePositionReplacesTheFirst() {
        BurntAshLedger ledger = new BurntAshLedger();
        BlockPos pos = new BlockPos(1, 2, 3);
        ledger.add(pos, ASH, 10);
        ledger.add(pos, new Ash(ASH.item(), 2), 20);
        assertEquals(1, ledger.size());
        assertEquals(20, ledger.entries().get(pos.asLong()).since());
    }

    @Test
    void aDamagedEntryIsSkippedNotFatal() {
        CompoundTag saved = new CompoundTag();
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        CompoundTag bad = new CompoundTag();
        bad.putLong("pos", 5L);
        bad.putString("item", "not a resource location!!");
        list.add(bad);
        saved.put("entries", list);
        assertTrue(BurntAshLedger.load(saved, null).entries().isEmpty());
    }
}
