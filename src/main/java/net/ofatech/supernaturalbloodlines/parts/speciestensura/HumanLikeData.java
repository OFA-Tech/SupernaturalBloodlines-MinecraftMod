package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The races an OP added to or removed from the human-like set in this world (R361). Saved with the world; a world without the file has no edits. An
 * older jar ignores the file.
 */
public final class HumanLikeData extends SavedData {
    private static final String NAME = "supernaturalbloodlines_humanlike";
    private static final String ADDED = "added";
    private static final String REMOVED = "removed";

    private final Set<String> added = new TreeSet<>();
    private final Set<String> removed = new TreeSet<>();

    HumanLikeData() {
    }

    public static HumanLikeData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(HumanLikeData::new, HumanLikeData::load, null), NAME);
    }

    static HumanLikeData load(CompoundTag tag, HolderLookup.Provider registries) {
        HumanLikeData d = new HumanLikeData();
        for (Tag t : tag.getList(ADDED, Tag.TAG_STRING)) {
            d.added.add(t.getAsString());
        }
        for (Tag t : tag.getList(REMOVED, Tag.TAG_STRING)) {
            d.removed.add(t.getAsString());
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag a = new ListTag();
        added.forEach(id -> a.add(StringTag.valueOf(id)));
        ListTag r = new ListTag();
        removed.forEach(id -> r.add(StringTag.valueOf(id)));
        tag.put(ADDED, a);
        tag.put(REMOVED, r);
        return tag;
    }

    public Set<String> added() {
        return Set.copyOf(added);
    }

    public Set<String> removed() {
        return Set.copyOf(removed);
    }

    /** Adds a race; a removal of the same race is dropped. */
    public void add(String raceId) {
        if (removed.remove(raceId) | added.add(raceId)) {
            setDirty();
        }
    }

    /** Removes a race; an addition of the same race is dropped. */
    public void remove(String raceId) {
        if (added.remove(raceId) | removed.add(raceId)) {
            setDirty();
        }
    }

    /** Clears the world's edits (the config's lists stay). */
    public void reset() {
        if (!added.isEmpty() || !removed.isEmpty()) {
            added.clear();
            removed.clear();
            setDirty();
        }
    }
}
