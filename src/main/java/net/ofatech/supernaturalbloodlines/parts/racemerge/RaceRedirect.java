package net.ofatech.supernaturalbloodlines.parts.racemerge;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import java.util.Optional;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.racemerge.RedirectRules;

/**
 * A race set on a player is turned into the kept stage when it is a merged race, a wrong awakening target, or a removed start race picked in the reincarnation menu (R571).
 * SET_RACE fires before the change: the set is refused and the kept stage is set in its place, once (the guard stops a loop). Evolutions of every kind pass here, so
 * the awakening and harvest-festival targets Tensura reads from the race classes are caught too.
 */
public final class RaceRedirect {
    private static final String CHANNEL = "race_merge";

    private RaceRedirect() {
    }

    public static void register() {
        RaceEvents.SET_RACE.register(RaceRedirect::onSetRace);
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
            RaceAPI.getRaceFrom(p).setRace(target.createDefaultInstance(), evolution, Boolean.TRUE.equals(teleport.get()), message.get());
        });
        return ran ? EventResult.interruptFalse() : EventResult.pass();
    }
}
