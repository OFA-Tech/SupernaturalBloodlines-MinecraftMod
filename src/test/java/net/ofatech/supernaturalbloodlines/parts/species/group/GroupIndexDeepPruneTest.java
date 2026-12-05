package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.ofatech.supernaturalbloodlines.core.group.circle.Consent;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.BreakerRow;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import org.junit.jupiter.api.Test;

/** The deep prune forgets what is dead by its own data and nothing a player still owns. */
class GroupIndexDeepPruneTest {
    private static final long NOW = 1_000_000_000L;
    private static final long HOUR = 3_600_000L;
    private static final long WINDOW = 30 * 60_000L;
    private static final UUID LEADER = new UUID(1, 1);
    private static final UUID MEMBER = new UUID(2, 2);
    private static final UUID LONER = new UUID(3, 3);

    private static GroupIndex world() {
        PackIndex packs = new PackIndex();
        packs.join(LEADER, MEMBER);
        GroupIndex groups = new GroupIndex();
        groups.seed(packs);
        return groups;
    }

    private static GroupIndex roundTrip(GroupIndex groups) {
        return GroupIndex.load(groups.save(new CompoundTag(), null), null);
    }

    @Test
    void aRunningCurseOfSomebodyInNoPackStays() {
        GroupIndex groups = world();
        groups.setCurse(LONER, NOW + HOUR);
        groups.deepPrune(NOW, WINDOW);
        // BrotherhoodCurse.expire is the only thing that lifts it, and it walks this row
        assertEquals(NOW + HOUR, roundTrip(groups).curseUntil(LONER).orElseThrow());
    }

    @Test
    void aCodeBreakersDayOfSomebodyInNoPackStays() {
        GroupIndex groups = world();
        groups.setBreaker(LONER, new BreakerRow(NOW + HOUR, List.of(NOW - 1_000L)));
        groups.deepPrune(NOW, WINDOW);
        BreakerRow row = roundTrip(groups).breakerOf(LONER).orElseThrow();
        assertEquals(NOW + HOUR, row.until());
        assertEquals(List.of(NOW - 1_000L), row.strikes());
    }

    @Test
    void aConsentLevelOfSomebodyInNoPackStays() {
        GroupIndex groups = world();
        groups.setConsent(LONER, Consent.DAMAGE);
        groups.deepPrune(NOW, WINDOW);
        assertEquals(Consent.DAMAGE, roundTrip(groups).consentOf(LONER));
    }

    @Test
    void anExpiredCooldownGoesAndARunningOneStays() {
        GroupIndex groups = world();
        UUID gid = groups.groupOf(LEADER);
        groups.setCooldown(gid, "expired", NOW - HOUR);
        groups.setCooldown(gid, "active", NOW + HOUR);
        groups.deepPrune(NOW, WINDOW);
        GroupIndex loaded = roundTrip(groups);
        assertEquals(0, loaded.cooldownUntil(gid, "expired"));
        assertEquals(NOW + HOUR, loaded.cooldownUntil(gid, "active"));
    }

    @Test
    void aMeterRowOlderThanTheRefillWindowGoesAndAFreshOneStays() {
        GroupIndex groups = world();
        groups.setChannel(MEMBER, 10, NOW - WINDOW - 1, 1000);
        groups.setChannel(LONER, 10, NOW - WINDOW / 2, 1000);
        groups.deepPrune(NOW, WINDOW);
        GroupIndex loaded = roundTrip(groups);
        assertNull(loaded.channelOf(MEMBER), "a meter that has refilled for any capacity is the same as no row");
        assertNotNull(loaded.channelOf(LONER), "a meter still refilling was dropped");
    }

    @Test
    void theGroupsThemselvesAreNotTouched() {
        GroupIndex groups = world();
        UUID gid = groups.groupOf(LEADER);
        groups.deepPrune(NOW, WINDOW);
        GroupIndex loaded = roundTrip(groups);
        assertEquals(gid, loaded.existingGroupOf(LEADER).orElseThrow());
        assertTrue(loaded.leaders().contains(LEADER));
        assertFalse(loaded.leaders().isEmpty());
    }
}
