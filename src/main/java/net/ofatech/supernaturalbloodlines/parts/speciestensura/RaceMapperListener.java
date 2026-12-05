package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;

/**
 * Listens on SET_RACE and, only while the player's reincarnation menu is open (their own pick), queues the mapping for the next tick through
 * {@link RaceSettled}. Admin commands, evolutions and our own writes have the menu closed and are ignored.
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
        if (!(p.containerMenu instanceof ReincarnationMenu)) {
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
            RaceSettled.after(p, raceId, sp -> RaceMapper.map(sp, raceId, held));
        }
        return EventResult.pass();
    }
}
