package net.ofatech.supernaturalbloodlines.parts.racemerge;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.racemerge.RedirectRules;

/**
 * A race set on a player is turned into the kept stage when it is a merged race, a wrong awakening target, or a removed start race picked in the reincarnation menu (R571).
 * SET_RACE fires before the change: the set is refused and the kept stage is set in its place, once (the guard stops a loop). Evolutions of every kind pass here, so
 * the awakening and harvest-festival targets Tensura reads from the race classes are caught too. If setting the kept stage inside the event throws (a listener of another
 * mod that reads the race being set: Kumodesu's High Ogre -> Kijin did), the player is left on whatever the half-done set left and the kept stage is set again a tick later,
 * outside the event.
 */
public final class RaceRedirect {
    private static final String CHANNEL = "race_merge";

    private record Pending(ManasRace target, boolean evolution) {}

    private static final Map<UUID, Pending> LATER = new HashMap<>();

    private RaceRedirect() {
    }

    public static void register() {
        RaceEvents.SET_RACE.register(RaceRedirect::onSetRace);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!LATER.isEmpty()) {
                new ArrayList<>(LATER.keySet()).forEach(id -> flush(e.getServer().getPlayerList().getPlayer(id), id));
            }
        });
    }

    /** Whether a kept stage is waiting for the next tick for this player. */
    public static boolean waiting(UUID id) {
        return LATER.containsKey(id);
    }

    /** Sets what is waiting for this player now (a test player is not in the player list, so the tick does not find them). */
    public static void flush(ServerPlayer p) {
        flush(p, p.getUUID());
    }

    private static void flush(ServerPlayer p, UUID id) {
        Pending q = LATER.get(id);
        if (q == null || p == null) {
            return;
        }
        LATER.remove(id);
        ReentrancyGuard.run(id, CHANNEL, () -> RaceAPI.getRaceFrom(p).setRace(q.target().createDefaultInstance(), q.evolution(), false, null));
    }

    private static EventResult onSetRace(ManasRaceInstance oldRace, LivingEntity entity, ManasRaceInstance newRace, boolean evolution,
                                         Changeable<Boolean> teleport, Changeable<MutableComponent> message) {
        if (newRace == null || !(entity instanceof ServerPlayer p) || p.level().isClientSide) {
            return EventResult.pass();
        }
        MergeTable table = RaceMergeData.table();
        if (table.isEmpty()) {
            return EventResult.pass();
        }
        RedirectRules.Decision d = RedirectRules.decide(table, Optional.ofNullable(oldRace).map(RaceMergeData::id), RaceMergeData.id(newRace), evolution,
                p.containerMenu instanceof ReincarnationMenu);
        if (d.kind() == RedirectRules.Kind.LEAVE) {
            return EventResult.pass();
        }
        if (d.kind() == RedirectRules.Kind.REFUSE) {
            return EventResult.interruptFalse();
        }
        ManasRace target = RaceMergeData.race(d.target());
        if (target == null) {
            return EventResult.pass();
        }
        boolean ran = ReentrancyGuard.run(p.getUUID(), CHANNEL, () -> {
            SupernaturalBloodlines.LOGGER.debug("race_merge: {} -> {} for {}", RaceMergeData.id(newRace), d.target(), p.getName().getString());
            try {
                RaceAPI.getRaceFrom(p).setRace(target.createDefaultInstance(), evolution, Boolean.TRUE.equals(teleport.get()), message.get());
            } catch (RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("race_merge: setting {} inside the event of {} failed ({}), it is set again next tick", d.target(), RaceMergeData.id(newRace), e.toString());
                LATER.put(p.getUUID(), new Pending(target, evolution));
            }
        });
        return ran ? EventResult.interruptFalse() : EventResult.pass();
    }
}
