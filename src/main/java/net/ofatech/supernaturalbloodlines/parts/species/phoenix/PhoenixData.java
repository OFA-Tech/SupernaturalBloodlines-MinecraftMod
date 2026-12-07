package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import org.jetbrains.annotations.Nullable;

/**
 * What the Phoenix Sword, Eight Lives and the Hunter's Curse keep in the world (R820 to R826), by creature id so an offline player or an unloaded mob
 * is still in it: the X marks (target to marker, and until when the mark is hidden), souls trapped by a killing stab, who is haunted until when,
 * the final-death blows waiting for a target that was not here, and who is cursed until when. All times are game time.
 */
public final class PhoenixData extends SavedData {
    private static final String NAME = "supernaturalbloodlines_phoenix";

    /** The marker, and the game time until which the mark is hidden by herb paste (0 = not hidden). */
    public record Mark(UUID marker, long hiddenUntil) {
    }

    private final Map<UUID, Mark> marks = new HashMap<>();
    private final Map<UUID, Long> trapped = new HashMap<>();
    private final Map<UUID, Long> haunted = new HashMap<>();
    private final Map<UUID, Long> pending = new HashMap<>();
    private final Map<UUID, Long> cursed = new HashMap<>();

    PhoenixData() {
    }

    /** One per world: always the overworld's storage. */
    public static PhoenixData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(PhoenixData::new, PhoenixData::load, null), NAME);
    }

    // ---- marks ----

    public void mark(UUID target, UUID marker) {
        Mark old = marks.get(target);
        marks.put(target, new Mark(marker, old != null && old.marker().equals(marker) ? old.hiddenUntil() : 0));
        setDirty();
    }

    public @Nullable Mark markOf(UUID target) {
        return marks.get(target);
    }

    public void unmark(UUID target) {
        if (marks.remove(target) != null) {
            setDirty();
        }
    }

    public List<UUID> targetsOf(UUID marker) {
        List<UUID> out = new ArrayList<>();
        marks.forEach((target, m) -> {
            if (m.marker().equals(marker)) {
                out.add(target);
            }
        });
        return out;
    }

    /** Ends every mark of one marker; the targets they had. */
    public List<UUID> unmarkAll(UUID marker) {
        List<UUID> out = targetsOf(marker);
        out.forEach(marks::remove);
        if (!out.isEmpty()) {
            setDirty();
        }
        return out;
    }

    public Set<UUID> markedIds() {
        return Set.copyOf(marks.keySet());
    }

    public boolean hasMarks() {
        return !marks.isEmpty();
    }

    /** Hides a mark until {@code until}; false when the target carries none. */
    public boolean hide(UUID target, long until) {
        Mark m = marks.get(target);
        if (m == null) {
            return false;
        }
        marks.put(target, new Mark(m.marker(), until));
        setDirty();
        return true;
    }

    public boolean hiddenNow(UUID target, long now) {
        Mark m = marks.get(target);
        return m != null && PhoenixRules.hidden(m.hiddenUntil(), now);
    }

    // ---- soul trap and haunting ----

    public void trap(UUID victim, long now) {
        trapped.put(victim, now);
        setDirty();
    }

    /** True once if the victim was stabbed to death inside the window; the trap is used up either way. */
    public boolean takeTrap(UUID victim, long now) {
        Long at = trapped.remove(victim);
        if (at != null) {
            setDirty();
        }
        return at != null && now - at < PhoenixRules.TRAP_WINDOW_TICKS;
    }

    public void haunt(UUID victim, long until) {
        haunted.put(victim, until);
        setDirty();
    }

    public long hauntedUntil(UUID victim) {
        return haunted.getOrDefault(victim, 0L);
    }

    public void clearHaunt(UUID victim) {
        if (haunted.remove(victim) != null) {
            setDirty();
        }
    }

    // ---- the final blow waiting for its target ----

    public void queueHeavy(UUID target, long expiry) {
        pending.put(target, expiry);
        setDirty();
    }

    public Set<UUID> pendingIds() {
        return Set.copyOf(pending.keySet());
    }

    /** Takes the queued blow of this target; false when none, or when it ran out. */
    public boolean takePending(UUID target, long now) {
        Long expiry = pending.remove(target);
        if (expiry != null) {
            setDirty();
        }
        return expiry != null && now < expiry;
    }

    /** Drops the queued blows whose time has run out. */
    public void expirePending(long now) {
        if (pending.values().removeIf(expiry -> now >= expiry)) {
            setDirty();
        }
    }

    // ---- the Hunter's Curse ----

    public void curse(UUID killer, long until) {
        cursed.put(killer, until);
        setDirty();
    }

    public long cursedUntil(UUID killer) {
        return cursed.getOrDefault(killer, 0L);
    }

    public Set<UUID> cursedIds() {
        return Set.copyOf(cursed.keySet());
    }

    public void lift(UUID killer) {
        if (cursed.remove(killer) != null) {
            setDirty();
        }
    }

    // ---- saving ----

    static PhoenixData load(CompoundTag tag, HolderLookup.Provider registries) {
        PhoenixData d = new PhoenixData();
        for (Tag t : tag.getList("marks", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.marks.put(NbtUtils.loadUUID(c.get("id")), new Mark(NbtUtils.loadUUID(c.get("marker")), c.getLong("hidden")));
        }
        readTimes(tag, "trapped", d.trapped);
        readTimes(tag, "haunted", d.haunted);
        readTimes(tag, "pending", d.pending);
        readTimes(tag, "cursed", d.cursed);
        return d;
    }

    private static void readTimes(CompoundTag tag, String key, Map<UUID, Long> into) {
        for (Tag t : tag.getList(key, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            into.put(NbtUtils.loadUUID(c.get("id")), c.getLong("t"));
        }
    }

    private static void writeTimes(CompoundTag tag, String key, Map<UUID, Long> from) {
        ListTag list = new ListTag();
        from.forEach((id, t) -> {
            CompoundTag c = new CompoundTag();
            c.put("id", NbtUtils.createUUID(id));
            c.putLong("t", t);
            list.add(c);
        });
        tag.put(key, list);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        marks.forEach((id, m) -> {
            CompoundTag c = new CompoundTag();
            c.put("id", NbtUtils.createUUID(id));
            c.put("marker", NbtUtils.createUUID(m.marker()));
            c.putLong("hidden", m.hiddenUntil());
            list.add(c);
        });
        tag.put("marks", list);
        writeTimes(tag, "trapped", trapped);
        writeTimes(tag, "haunted", haunted);
        writeTimes(tag, "pending", pending);
        writeTimes(tag, "cursed", cursed);
        return tag;
    }
}
