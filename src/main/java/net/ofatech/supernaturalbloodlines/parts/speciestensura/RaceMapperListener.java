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
        String raceId = newRace.getRaceId().toString();
        if (RaceKindTable.kindOf(raceId).isPresent()) {
            SupernaturalBloodlines.LOGGER.debug("race_mapper: pick {} by {}", raceId, p.getName().getString());
            net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds atPick = RaceMapper.heldNow(p);
            if (net.ofatech.supernaturalbloodlines.shared.tensura.HunterLeftOnPick.consume(p.getUUID(), p.level().getGameTime())) {
                atPick = net.ofatech.supernaturalbloodlines.core.race.MapRules.Holds.HUNTER;
            }
            final var held = atPick;
            // RaceSettled runs this only when the pick landed: on the race picked, or on exactly its kept stage when the race merge redirected it
            RaceSettled.after(p, raceId, sp -> RaceMapper.map(sp, mappedRace(sp, raceId), held));
        }
        return EventResult.pass();
    }

    /**
     * The race whose kind is mapped: the kept stage when it has a kind of its own (a mystical fang kept as its fang, a fledgling kept as the Ghoul), else the
     * race picked, so a Bloodfiend kept as a Tensura vampire stage (no kind) still joins at the floor of the Bloodfiend picked, not the stage's lower level.
     */
    private static String mappedRace(ServerPlayer p, String picked) {
        String now = io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(picked);
        return RaceKindTable.kindOf(now).isPresent() ? now : picked;
    }
}
