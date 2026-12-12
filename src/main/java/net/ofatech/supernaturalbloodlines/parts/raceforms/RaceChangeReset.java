package net.ofatech.supernaturalbloodlines.parts.raceforms;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.appearance.RaceChange;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;

/**
 * A player who changes Tensura race starts from the new race's own look: the gallery's choices and the hidden and shown pieces are cleared (the Face fit and the
 * saved looks stay). SET_RACE fires before the change and a later listener may refuse it, so the clearing waits a tick and happens only if the player really has the
 * new race by then. Server thread only.
 */
public final class RaceChangeReset {
    private static final Map<UUID, String> PENDING = new HashMap<>();

    private RaceChangeReset() {
    }

    static void register() {
        RaceEvents.SET_RACE.register(RaceChangeReset::onSetRace);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!PENDING.isEmpty()) {
                new ArrayList<>(PENDING.keySet()).forEach(id -> settle(e.getServer().getPlayerList().getPlayer(id), id));
            }
        });
    }

    private static EventResult onSetRace(ManasRaceInstance before, LivingEntity entity, ManasRaceInstance after, boolean flag, Changeable<Boolean> changeable,
            Changeable<MutableComponent> message) {
        if (entity instanceof ServerPlayer p && !p.level().isClientSide && before != null && after != null
                && RaceChange.wipes(before.getRaceId().toString(), after.getRaceId().toString())) {
            PENDING.put(p.getUUID(), after.getRaceId().toString());
        }
        return EventResult.pass();
    }

    /** Clears the player's choices now if a race change is waiting and they have that race. Public for the tests. */
    public static void settle(ServerPlayer p) {
        settle(p, p.getUUID());
    }

    private static void settle(ServerPlayer p, UUID id) {
        String raceId = PENDING.remove(id);
        if (raceId == null || p == null) {
            return;
        }
        if (raceId.equals(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(null))) {
            AppearanceService.clearForNewRace(p);
        }
    }

    /** For tests: forget everything waiting. */
    public static void clear() {
        PENDING.clear();
    }
}
