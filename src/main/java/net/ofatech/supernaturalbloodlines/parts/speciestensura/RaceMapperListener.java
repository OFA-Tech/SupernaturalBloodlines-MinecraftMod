package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceEvents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;

/**
 * Listens on SET_RACE and queues the mapping for the next tick through {@link RaceSettled} when a player is given a race, whether they chose it in the
 * reincarnation menu or Tensura's race command set it. Evolutions and our own writes are ignored.
 */
final class RaceMapperListener {
    private RaceMapperListener() {}

    static void register() {
        RaceSettled.register();
        RaceEvents.SET_RACE.register(RaceMapperListener::onSetRace);
    }

    private static EventResult onSetRace(ManasRaceInstance oldRace, LivingEntity entity, ManasRaceInstance newRace,
                                         boolean evolution, Changeable<Boolean> changeable, Changeable<MutableComponent> message) {
        if (evolution || newRace == null || !(entity instanceof ServerPlayer p) || p.level().isClientSide) {
            return EventResult.pass();
        }
        // a race another part of this mod writes (a cure, a werewolf's beastfolk, a Ghoul's turning) is never a pick
        if (ReentrancyGuard.anyActive(p.getUUID())) {
            return EventResult.pass();
        }
        // SET_RACE fires before the change; a later listener (race merge redirect) may rewrite the race.
        // Queue with the original id so RaceSettled can verify the race hasn't changed again, but map using whatever
        // race the player actually has when the tick runs (the mapper reads the live race via RaceKindTable).
        String raceId = newRace.getRaceId().toString();
        if (RaceKindTable.kindOf(raceId).isPresent() || RaceKindTable.hasMergeTarget(raceId)) {
            SupernaturalBloodlines.LOGGER.debug("race_mapper: pick {} by {}", raceId, p.getName().getString());
            net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds atPick = RaceMapper.heldNow(p);
            if (net.ofatech.supernaturalbloodlines.shared.tensura.HunterLeftOnPick.consume(p.getUUID(), p.level().getGameTime())) {
                atPick = net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds.HUNTER;
            }
            final var held = atPick;
            RaceSettled.after(p, raceId, sp -> {
                String actual = io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).getRace()
                        .map(r -> r.getRaceId().toString()).orElse(null);
                if (actual != null) {
                    RaceMapper.map(sp, actual, held);
                }
            });
        }
        return EventResult.pass();
    }
}
