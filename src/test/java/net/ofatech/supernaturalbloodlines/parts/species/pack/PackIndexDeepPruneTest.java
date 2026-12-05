package net.ofatech.supernaturalbloodlines.parts.species.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** The deep prune forgets the per-member stamps of people in no pack, and nothing that is told to or kept for somebody who is not in one. */
class PackIndexDeepPruneTest {
    private static final long NOW = 1_000_000_000L;
    private static final UUID LEADER = new UUID(1, 1);
    private static final UUID MEMBER = new UUID(2, 2);
    private static final UUID LONER = new UUID(3, 3);

    private static PackIndex roundTrip(PackIndex packs) {
        return PackIndex.load(packs.save(new CompoundTag(), null), null);
    }

    @Test
    void aNoticeForSomebodyWhoIsAwayAndInNoPackStays() {
        PackIndex packs = new PackIndex();
        packs.join(LEADER, MEMBER);
        packs.addNotice(LONER, "supernaturalbloodlines.pack.removed", "x");
        packs.deepPrune(NOW);
        assertEquals(1, roundTrip(packs).noticeCount(LONER));
    }

    @Test
    void anAnchorAndAnEmissaryOfPlayersInNoPackStay() {
        PackIndex packs = new PackIndex();
        packs.join(LEADER, MEMBER);
        packs.setAnchor(LONER, LEADER);
        packs.setEmissary(LONER, MEMBER);
        packs.deepPrune(NOW);
        PackIndex loaded = roundTrip(packs);
        assertEquals(LEADER, loaded.anchorOf(LONER).orElseThrow());
        assertEquals(MEMBER, loaded.emissaryOf(LONER).orElseThrow());
    }

    @Test
    void theStampsOfSomebodyInNoPackGoAndThoseOfMembersStay() {
        PackIndex packs = new PackIndex();
        packs.join(LEADER, MEMBER);
        packs.setLastSeen(LONER, NOW);
        packs.setLastSeen(MEMBER, NOW);
        packs.setStrength(LONER, 1005);
        packs.setStrength(LEADER, 1009);
        packs.deepPrune(NOW);
        PackIndex loaded = roundTrip(packs);
        assertFalse(loaded.lastSeen(LONER).isPresent(), "the time of somebody in no pack was kept");
        assertEquals(0, loaded.strengthOf(LONER));
        assertTrue(loaded.lastSeen(MEMBER).isPresent(), "a member's time was dropped");
        assertEquals(1009, loaded.strengthOf(LEADER));
    }
}
