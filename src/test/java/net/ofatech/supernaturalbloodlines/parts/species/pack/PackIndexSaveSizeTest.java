package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

/** Task 4.3: verify that PackIndex save size stays under 256 KB after seeding realistic data. */
class PackIndexSaveSizeTest {

    private static byte[] toBytes(CompoundTag tag) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, baos);
        return baos.toByteArray();
    }

    @Test
    void saveSizeFor500PacksIsBounded() throws Exception {
        PackIndex packs = new PackIndex();
        for (int i = 0; i < 500; i++) {
            UUID leader = new UUID(i, i);
            UUID member = new UUID(i + 1000, i);
            packs.join(leader, member);
        }
        CompoundTag saved = packs.save(new CompoundTag(), null);
        byte[] bytes = toBytes(saved);
        assertTrue(bytes.length < 256 * 1024, "save size " + bytes.length + " exceeds 256 KB");
    }
}