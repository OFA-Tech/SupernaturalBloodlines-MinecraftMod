package net.ofatech.supernaturalbloodlines.restart;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;

/** Restarts waiting for a player who is not online: applied at their next login. World saved data, so a server restart keeps them. */
public final class RestartQueue extends SavedData {
    private static final String NAME = "supernaturalbloodlines_restart_queue";

    private final Map<UUID, Scope> waiting = new LinkedHashMap<>();

    public static RestartQueue get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(RestartQueue::new, RestartQueue::load, null), NAME);
    }

    public void add(UUID id, Scope scope) {
        Scope old = waiting.get(id);
        // a wider scope wins: asking for tensura after all must not narrow it
        if (old == null || scope == Scope.ALL || old == scope) {
            waiting.put(id, scope);
        } else if (old != Scope.ALL) {
            waiting.put(id, Scope.ALL);
        }
        setDirty();
    }

    public Optional<Scope> take(UUID id) {
        Scope s = waiting.remove(id);
        if (s != null) {
            setDirty();
        }
        return Optional.ofNullable(s);
    }

    public boolean has(UUID id) {
        return waiting.containsKey(id);
    }

    public int size() {
        return waiting.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag all = new CompoundTag();
        waiting.forEach((id, scope) -> all.putString(id.toString(), scope.id()));
        tag.put("waiting", all);
        return tag;
    }

    public static RestartQueue load(CompoundTag tag, HolderLookup.Provider registries) {
        RestartQueue q = new RestartQueue();
        CompoundTag all = tag.getCompound("waiting");
        for (String key : all.getAllKeys()) {
            try {
                Scope.parse(all.getString(key)).ifPresent(s -> q.waiting.put(UUID.fromString(key), s));
            } catch (IllegalArgumentException ignored) {
                // a hand-edited key: dropped
            }
        }
        return q;
    }
}
