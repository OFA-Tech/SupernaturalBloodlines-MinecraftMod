package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runs an action a tick after a race change, and only if the player is still online and still has that race: SET_RACE fires before the change, and a
 * later listener may refuse it (ManasCore then leaves the race as it was), so a mapping done in the event itself would stay after a refusal. Only the
 * latest change of a player is kept. Server thread only.
 */
public final class RaceSettled {
    private record Pending(String raceId, Consumer<ServerPlayer> action) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static boolean registered;

    private RaceSettled() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!PENDING.isEmpty()) {
                new ArrayList<>(PENDING.keySet()).forEach(id -> run(e.getServer().getPlayerList().getPlayer(id), id));
            }
        });
    }

    public static void after(ServerPlayer p, String raceId, Consumer<ServerPlayer> action) {
        PENDING.put(p.getUUID(), new Pending(raceId, action));
    }

    /** Runs the pending action of a player now, if their race is still the one it was queued for. Public for the tests. */
    public static void settle(ServerPlayer p) {
        run(p, p.getUUID());
    }

    private static void run(ServerPlayer p, UUID id) {
        Pending q = PENDING.remove(id);
        if (q == null || p == null) {
            return;
        }
        if (net.ofatech.supernaturalbloodlines.core.race.MergedRaces.redirectWaiting(id)) {
            // the race merge sets the kept stage a tick later: the race now is the half-done one, so wait a tick (a newer change of the player wins)
            PENDING.putIfAbsent(id, q);
            return;
        }
        String now = RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(null);
        // the race queued for, or exactly its kept stage when the race merge set that in its place; the old race means the change was refused
        if (net.ofatech.supernaturalbloodlines.core.race.MergedRaces.landedOn(q.raceId(), now, net.ofatech.supernaturalbloodlines.core.race.MergedRaces.merged())) {
            q.action().accept(p);
        }
    }

    /** For tests: forget everything queued. */
    public static void clear() {
        PENDING.clear();
    }
}
