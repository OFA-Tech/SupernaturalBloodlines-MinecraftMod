package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

/** A pack index writes a list only when it has a row, and reads a world that still has the empty lists. */
class PackIndexEmptyListsTest {
    private static final UUID LEADER = new UUID(1, 1);
    private static final UUID MEMBER = new UUID(2, 2);
    private static final List<String> LISTS = List.of("members", "emissaries", "anchors", "former_alphas", "dissolved", "hybrid_like", "party_mirrors", "party_ids", "party_ended", "notices", "sparks",
            "last_seen", "joined_at", "strengths", "allies");

    @Test
    void anEmptyIndexWritesNoList() {
        assertEquals(Set.of("alive_at"), new PackIndex().save(new CompoundTag(), null).getAllKeys());
    }

    @Test
    void aWorldSavedWithEveryListEmptyLoadsAsEmpty() {
        CompoundTag old = new CompoundTag();
        LISTS.forEach(name -> old.put(name, new ListTag()));
        old.putLong("alive_at", 5);
        PackIndex loaded = PackIndex.load(old, null);
        assertTrue(loaded.leaders().isEmpty());
        assertEquals(5, loaded.aliveAt());
    }

    @Test
    void theRowsOfAnIndexComeBackWhenTheOtherListsAreAbsent() {
        PackIndex packs = new PackIndex();
        packs.join(LEADER, MEMBER);
        packs.setStrength(LEADER, 1009);
        CompoundTag saved = packs.save(new CompoundTag(), null);
        assertTrue(saved.contains("members") && saved.contains("strengths") && saved.contains("joined_at"));
        assertTrue(!saved.contains("emissaries") && !saved.contains("notices"), "an empty list was written: " + saved.getAllKeys());
        PackIndex loaded = PackIndex.load(saved, null);
        assertEquals(List.of(MEMBER), loaded.betasOf(LEADER));
        assertEquals(1009, loaded.strengthOf(LEADER));
    }
}
