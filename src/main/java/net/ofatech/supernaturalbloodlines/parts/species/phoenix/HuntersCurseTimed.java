package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.core.network.HallucinationPayload;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.MarkTracker;

/**
 * The Hunter's Curse, wider (R826): a player who kills a player in the Vampirism hunter faction hallucinates for 20 minutes (a phantom, a whisper or
 * darkness through {@link HallucinationPayload}, every 400 +- 100 ticks). It is saved as an end time in {@link PhoenixData}, so a logout does not end
 * it. A Hunter of the Five's death is R83's own curse, not this one; a hunter who kills a hunter is not cursed.
 */
public final class HuntersCurseTimed {
    // killer -> server tick of the next hallucination; memory only, started again at login; server thread only
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private HuntersCurseTimed() {
    }

    public static void register() {
        MarkTracker.onDeathResolved(HuntersCurseTimed::onResolved);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 == 0) {
                tick(e.getServer(), e.getServer().getTickCount());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> NEXT.remove(e.getEntity().getUUID()));
    }

    private static boolean isHunter(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).isInFaction(VReference.HUNTER_FACTION);
    }

    private static void onResolved(MarkTracker.Resolved r) {
        if (!SpeciesConfig.huntersCurse() || r.victimWasMarked() || !(r.victim() instanceof ServerPlayer victim) || !isHunter(victim)) {
            return;
        }
        if (MarkTracker.culprit(r) instanceof ServerPlayer killer && killer != victim && !isHunter(killer)) {
            curse(killer);
        }
    }

    /** Starts (or restarts) the curse on a player. */
    public static void curse(ServerPlayer killer) {
        long now = PhoenixSword.now(killer.server);
        PhoenixData.get(killer.server).curse(killer.getUUID(), now + PhoenixRules.CURSE_TICKS);
        NEXT.put(killer.getUUID(), (long) killer.server.getTickCount() + interval(killer));
    }

    private static int interval(ServerPlayer p) {
        return PhoenixRules.CURSE_INTERVAL - PhoenixRules.CURSE_JITTER + p.getRandom().nextInt(2 * PhoenixRules.CURSE_JITTER + 1);
    }

    public static boolean cursed(ServerPlayer p) {
        return PhoenixRules.active(PhoenixData.get(p.server).cursedUntil(p.getUUID()), PhoenixSword.now(p.server));
    }

    /** @param serverTick the server tick count */
    public static void tick(MinecraftServer server, long serverTick) {
        PhoenixData data = PhoenixData.get(server);
        if (data.cursedIds().isEmpty()) {
            return;
        }
        long now = PhoenixSword.now(server);
        for (ServerPlayer p : HunterEvents.online(server)) {
            long until = data.cursedUntil(p.getUUID());
            if (until == 0) {
                continue;
            }
            if (!PhoenixRules.active(until, now) || !SpeciesConfig.huntersCurse()) {
                data.lift(p.getUUID());
                NEXT.remove(p.getUUID());
                continue;
            }
            long due = NEXT.computeIfAbsent(p.getUUID(), id -> serverTick + interval(p));
            if (serverTick >= due) {
                HallucinationPayload.send(p, HallucinationPayload.Kind.random(p.getRandom()));
                NEXT.put(p.getUUID(), serverTick + interval(p));
            }
        }
    }
}
