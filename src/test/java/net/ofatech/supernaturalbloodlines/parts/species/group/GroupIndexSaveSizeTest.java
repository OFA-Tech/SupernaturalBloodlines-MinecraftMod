package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import org.junit.jupiter.api.Test;

/** Task 1.6: verify that GroupIndex save size stays bounded after compact UUID storage. */
class GroupIndexSaveSizeTest {

 private static byte[] toBytes(CompoundTag tag) throws Exception {
 ByteArrayOutputStream baos = new ByteArrayOutputStream();
 NbtIo.writeCompressed(tag, baos);
 return baos.toByteArray();
 }

 @Test
 void saveSizeFor500GroupsIsBounded() throws Exception {
 PackIndex packs = new PackIndex();
 GroupIndex groups = new GroupIndex();
 for (int i = 0; i < 500; i++) {
 UUID leader = new UUID(i, i);
 UUID member = new UUID(i + 1000, i);
 packs.join(leader, member);
 groups.seed(packs);
 UUID gid = groups.groupOf(leader);
 groups.setType(gid, GroupType.CLAN, System.currentTimeMillis());
 }
 CompoundTag saved = groups.save(new CompoundTag(), null);
 byte[] bytes = toBytes(saved);
 assertTrue(bytes.length < 256 * 1024, "save size " + bytes.length + " exceeds 256 KB");
 // round-trip
 GroupIndex loaded = GroupIndex.load(saved, null);
 assertEquals(500, loaded.leaders().size(), "leaders did not round-trip");
 for (int i = 0; i < 500; i++) {
 UUID leader = new UUID(i, i);
 assertTrue(loaded.existingGroupOf(leader).isPresent(), "group missing for leader " + i);
 }
 }
}