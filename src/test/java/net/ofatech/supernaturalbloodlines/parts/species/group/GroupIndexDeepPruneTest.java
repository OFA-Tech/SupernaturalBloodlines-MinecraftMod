package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.ofatech.supernaturalbloodlines.core.group.circle.Consent;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.BreakerRow;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import org.junit.jupiter.api.Test;

/** Task 1.6: verify that deepPrune removes stale entries. */
class GroupIndexDeepPruneTest {

 private static final UUID LEADER = new UUID(1, 1);
 private static final UUID MEMBER = new UUID(2, 2);
 private static final UUID STALE = new UUID(3, 3);

 @Test
 void deepPruneRemovesStaleEntries() {
 PackIndex packs = new PackIndex();
 packs.join(LEADER, MEMBER);
 GroupIndex groups = new GroupIndex();
 groups.seed(packs);
 UUID gid = groups.groupOf(LEADER);

 // Add stale entries for a UUID not in any pack
 groups.setChannel(STALE, 1, System.currentTimeMillis(), Integer.MAX_VALUE);
 groups.setConsent(STALE, Consent.NONE);
 groups.setMark(STALE, 5);
 groups.setCurse(STALE, System.currentTimeMillis() + 3600_000L);
 groups.setBreaker(STALE, new BreakerRow(System.currentTimeMillis() + 3600_000L, List.of(1L)));
 groups.setCooldown(gid, "test", System.currentTimeMillis() + 3600_000L);

 // Save and reload to check persistence through NBT (since internal maps are private)
 CompoundTag saved = groups.save(new CompoundTag(), null);
 GroupIndex reloaded = GroupIndex.load(saved, null);

 long now = System.currentTimeMillis();
 reloaded.deepPrune(packs, now);

 // Save again after prune and verify stale entries are gone
 CompoundTag pruned = reloaded.save(new CompoundTag(), null);
 // The stale UUID should not appear in the pruned output
 assertFalse(pruned.toString().contains(STALE.toString()), "stale UUID still present after deepPrune");

 // Valid entries should remain
 GroupIndex finalLoaded = GroupIndex.load(pruned, null);
 assertTrue(finalLoaded.existingGroupOf(LEADER).isPresent(), "valid leader group was removed");
 }

 @Test
 void deepPruneRemovesExpiredCooldowns() {
 PackIndex packs = new PackIndex();
 packs.join(LEADER, MEMBER);
 GroupIndex groups = new GroupIndex();
 groups.seed(packs);
 UUID gid = groups.groupOf(LEADER);

 long past = System.currentTimeMillis() - 3600_000L;
 long future = System.currentTimeMillis() + 3600_000L;
 groups.setCooldown(gid, "expired", past);
 groups.setCooldown(gid, "active", future);

 groups.deepPrune(packs, System.currentTimeMillis());

 // Save and reload to verify cooldown state
 CompoundTag saved = groups.save(new CompoundTag(), null);
 GroupIndex loaded = GroupIndex.load(saved, null);
 // The expired cooldown should be gone; only active remains
 String savedStr = saved.toString();
 assertFalse(savedStr.contains("expired"), "expired cooldown still present");
 assertTrue(savedStr.contains("active"), "active cooldown was incorrectly removed");
 }
}