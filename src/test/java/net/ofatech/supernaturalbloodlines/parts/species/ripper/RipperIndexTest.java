package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import org.junit.jupiter.api.Test;

/** The index of Ripper carriers survives a save and a load (a restart must not drop the 50% sire chance to 5%), and a bad entry is skipped. */
class RipperIndexTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Test
    void whoIsInTheIndexSurvivesASaveAndALoad() {
        RipperIndex index = new RipperIndex();
        index.set(A, true);
        index.set(B, true);
        index.set(B, false);
        RipperIndex loaded = RipperIndex.load(index.save(new CompoundTag(), null), null);
        assertTrue(loaded.has(A), "a Ripper was lost over a restart");
        assertFalse(loaded.has(B), "someone removed came back");
        assertFalse(loaded.has(null));
        assertFalse(new RipperIndex().has(A));
    }

    @Test
    void aBadEntryIsSkippedAndTheRestLoads() {
        CompoundTag tag = new CompoundTag();
        ListTag ids = new ListTag();
        ids.add(NbtUtils.createUUID(A));
        ids.add(new IntArrayTag(new int[] {1, 2})); // not a UUID: four ints
        tag.put("ids", ids);
        RipperIndex loaded = RipperIndex.load(tag, null);
        assertTrue(loaded.has(A));
        assertEquals(false, loaded.has(B));
    }

    @Test
    void anEmptyTagLoadsEmpty() {
        assertFalse(RipperIndex.load(new CompoundTag(), null).has(A));
    }
}
