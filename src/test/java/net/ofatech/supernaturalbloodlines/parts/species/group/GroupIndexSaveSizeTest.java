package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import org.junit.jupiter.api.Test;

/** The saved group index of a busy world stays small, and every row of it reads back. */
class GroupIndexSaveSizeTest {
    private static final int GROUPS = 500;
    private static final long T0 = 1_700_000_000_000L;

    private static byte[] toBytes(CompoundTag tag) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, baos);
        return baos.toByteArray();
    }

    @Test
    void saveSizeFor500GroupsIsBounded() throws Exception {
        PackIndex packs = new PackIndex();
        GroupIndex groups = new GroupIndex();
        for (int i = 0; i < GROUPS; i++) {
            UUID leader = new UUID(i, i);
            UUID member = new UUID(i + 1000, i);
            packs.join(leader, member);
        }
        groups.seed(packs);
        for (int i = 0; i < GROUPS; i++) {
            UUID leader = new UUID(i, i);
            UUID member = new UUID(i + 1000, i);
            UUID gid = groups.groupOf(leader);
            groups.setType(gid, i % 2 == 0 ? GroupType.CLAN : GroupType.COVEN, T0 + i);
            groups.setRank(member, i % 2 == 0 ? GroupRank.DAY_WALKER : GroupRank.ELDER);
            groups.setMark(member, i % 21);
            groups.setCurse(member, T0 + i * 1000L);
        }
        CompoundTag saved = groups.save(new CompoundTag(), null);
        byte[] bytes = toBytes(saved);
        assertTrue(bytes.length < 64 * 1024, "save size " + bytes.length + " exceeds 64 KB");
        GroupIndex loaded = GroupIndex.load(saved, null);
        assertEquals(GROUPS, loaded.leaders().size(), "leaders did not round-trip");
        for (int i = 0; i < GROUPS; i++) {
            UUID leader = new UUID(i, i);
            UUID member = new UUID(i + 1000, i);
            UUID gid = loaded.existingGroupOf(leader).orElseThrow();
            assertEquals(groups.groupOf(leader), gid);
            assertEquals(i % 2 == 0 ? GroupType.CLAN : GroupType.COVEN, loaded.typeOf(gid));
            assertEquals(T0 + i, loaded.typeSince(gid));
            assertEquals(i % 2 == 0 ? GroupRank.DAY_WALKER : GroupRank.ELDER, loaded.rankOf(member, i % 2 == 0 ? GroupType.CLAN : GroupType.COVEN));
            assertEquals(i % 21, loaded.markOf(member).orElseThrow());
            assertEquals(T0 + i * 1000L, loaded.curseUntil(member).orElseThrow());
        }
    }
}
