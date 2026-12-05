package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import org.jetbrains.annotations.Nullable;

/**
 * Who carries the Ripper gene now (a carrier kind with the gene), by id. It only exists so a turning can ask "is the sire a Ripper?" when the
 * sire is offline. Kept by {@link RipperLifecycle}, never sent anywhere.
 */
public final class RipperIndex extends SavedData {
    private static final String NAME = "supernaturalbloodlines_ripper";
    private static final String IDS = "ids";

    private final Set<UUID> ids = new LinkedHashSet<>();

    RipperIndex() {
    }

    public static RipperIndex get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(RipperIndex::new, RipperIndex::load, null), NAME);
    }

    public static RipperIndex load(CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        RipperIndex idx = new RipperIndex();
        for (Tag t : tag.getList(IDS, Tag.TAG_INT_ARRAY)) {
            try {
                idx.ids.add(NbtUtils.loadUUID(t));
            } catch (RuntimeException bad) {
                SupernaturalBloodlines.LOGGER.warn("Skipping a bad Ripper index entry: {}", bad.toString());
            }
        }
        return idx;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        tag.put(IDS, list);
        return tag;
    }

    public boolean has(@Nullable UUID id) {
        return id != null && ids.contains(id);
    }

    public void set(UUID id, boolean ripper) {
        if (ripper ? ids.add(id) : ids.remove(id)) {
            setDirty();
        }
    }
}
