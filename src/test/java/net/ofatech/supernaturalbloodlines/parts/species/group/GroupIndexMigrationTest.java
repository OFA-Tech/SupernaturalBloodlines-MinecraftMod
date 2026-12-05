package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

/** A world saved before the compact rows (data version 1) loads with every row, is written as version 2, and an older build's later save is not overruled by stale compact rows. */
class GroupIndexMigrationTest {
    private static final String DIR = "/net/ofatech/supernaturalbloodlines/parts/species/group/";
    private static final String[] COMPACT = {"ids_v2", "type_since_v2", "marks_v2", "curses_v2"};
    private static final String[] OLD = {"ids", "type_since", "marks", "curses"};

    private static CompoundTag version1() throws IOException {
        try (InputStream in = GroupIndexMigrationTest.class.getResourceAsStream(DIR + "group_index_v1.nbt")) {
            return NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        }
    }

    private static String frozenSnapshot() throws IOException {
        try (InputStream in = GroupIndexMigrationTest.class.getResourceAsStream(DIR + "group_index_v1.snapshot.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int rawSize(CompoundTag tag) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NbtIo.write(tag, new java.io.DataOutputStream(out));
        return out.size();
    }

    @Test
    void theFixtureReallyIsAVersion1World() throws IOException {
        CompoundTag v1 = version1();
        assertEquals(1, v1.getInt("data_version"));
        for (String key : OLD) {
            assertTrue(v1.contains(key), key + " is not in the version 1 fixture");
        }
        for (String key : COMPACT) {
            assertFalse(v1.contains(key), key + " is in the version 1 fixture");
        }
    }

    @Test
    void aWorldSavedAtVersion1LoadsEveryRow() throws IOException {
        assertEquals(frozenSnapshot(), GroupIndexFixtures.snapshot(GroupIndex.load(version1(), null)));
    }

    @Test
    void aVersion1WorldIsWrittenAsVersion2AndReadsBackTheSame() throws IOException {
        GroupIndex loaded = GroupIndex.load(version1(), null);
        CompoundTag v2 = loaded.save(new CompoundTag(), null);
        assertEquals(GroupIndex.DATA_VERSION, v2.getInt("data_version"));
        assertEquals(2, GroupIndex.DATA_VERSION);
        for (String key : OLD) {
            assertFalse(v2.contains(key), key + " is still written in the old form");
        }
        for (String key : COMPACT) {
            assertTrue(v2.get(key) instanceof LongArrayTag, key + " is not a long array");
        }
        assertEquals(frozenSnapshot(), GroupIndexFixtures.snapshot(GroupIndex.load(v2, null)));
    }

    @Test
    void aVersion1WorldIsMarkedForSavingSoTheUpgradeHappens() throws IOException {
        assertEquals(2, GroupIndex.load(version1(), null).dataVersion());
    }

    @Test
    void theCompactFormIsSmallerThanTheOldOne() throws IOException {
        CompoundTag v1 = version1();
        CompoundTag v2 = GroupIndex.load(v1, null).save(new CompoundTag(), null);
        assertTrue(rawSize(v2) < rawSize(v1), "version 2 is " + rawSize(v2) + " bytes, version 1 " + rawSize(v1));
    }

    @Test
    void aFreshWorldWritesNoEmptyList() {
        CompoundTag tag = new GroupIndex().save(new CompoundTag(), null);
        assertEquals(java.util.Set.of("data_version"), tag.getAllKeys());
        GroupIndex seeded = new GroupIndex();
        seeded.seed(new net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex());
        assertEquals(java.util.Set.of("data_version"), seeded.save(new CompoundTag(), null).getAllKeys());
    }

    @Test
    void aWorldWithoutAListLoadsItAsEmpty() throws IOException {
        CompoundTag v2 = GroupIndex.load(version1(), null).save(new CompoundTag(), null);
        v2.remove("marks_v2");
        v2.remove("curses_v2");
        GroupIndex loaded = GroupIndex.load(v2, null);
        assertTrue(loaded.marks().isEmpty() && loaded.curses().isEmpty());
        assertFalse(loaded.leaders().isEmpty());
    }

    @Test
    void anOlderBuildsLaterSaveWinsOverStaleCompactRows() throws IOException {
        // version 2 wrote the compact rows; an older build then loaded the world, kept them as unknown keys, changed the marks and wrote its own list
        CompoundTag v2 = GroupIndex.load(version1(), null).save(new CompoundTag(), null);
        v2.put("marks", new ListTag());
        GroupIndex loaded = GroupIndex.load(v2, null);
        assertTrue(loaded.marks().isEmpty(), "the stale compact marks came back over the older build's save");
        assertEquals(1, loaded.curses().size(), "the rows that the older build did not write must still load from the compact form");
        CompoundTag again = loaded.save(new CompoundTag(), null);
        assertFalse(again.contains("marks"), "the old list is written again");
        assertFalse(again.contains("marks_v2"), "an empty list is written");
        assertTrue(GroupIndex.load(again, null).marks().isEmpty());
    }

    @Test
    void aKeyThisBuildDoesNotKnowIsWrittenBack() throws IOException {
        CompoundTag v2 = GroupIndex.load(version1(), null).save(new CompoundTag(), null);
        ListTag future = new ListTag();
        future.add(net.minecraft.nbt.StringTag.valueOf("a row of a newer build"));
        v2.put("future_rows", future);
        Tag kept = GroupIndex.load(v2, null).save(new CompoundTag(), null).get("future_rows");
        assertEquals(future, kept);
    }

    @Test
    void aTornCompactListLosesOnlyItsStrayValues() throws IOException {
        CompoundTag v2 = GroupIndex.load(version1(), null).save(new CompoundTag(), null);
        long[] marks = ((LongArrayTag) v2.get("marks_v2")).getAsLongArray();
        long[] torn = java.util.Arrays.copyOf(marks, marks.length + 2);
        v2.put("marks_v2", new LongArrayTag(torn));
        assertEquals(frozenSnapshot(), GroupIndexFixtures.snapshot(GroupIndex.load(v2, null)));
        assertEquals(new UUID(20, 1), GroupIndexFixtures.MEMBER);
    }
}
