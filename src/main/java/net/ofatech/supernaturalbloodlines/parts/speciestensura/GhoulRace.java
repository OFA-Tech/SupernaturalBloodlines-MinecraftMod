package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.race.RaceKindTable;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.shared.vampirism.Ghouls;

/**
 * The Tensura side of the Ghoul (plan 11, R20e). A player whose race is exactly {@code tensura:human} shows {@code tensura:ghoul}
 * while they are a Ghoul and {@code tensura:vampire} once the turning is done; every other race is kept. While a Ghoul, no Tensura
 * evolution goes through except into the vampire line, which ends the Ghoul flag a tick later (R349).
 *
 * Evolutions: {@code RaceHelper.evolveRace} ends in {@code Races.evolveRace}, which calls {@code RaceStorage.setRace(race, true, false, msg)}
 * and that posts ManasCore's {@code SET_RACE} with that first boolean as the evolution flag; an {@code EventResult.isFalse()} makes
 * {@code setRace} return before anything changes. So this needs no mixin. Only evolutions are refused: our own race changes, a cure
 * (Tensura race back to human) and an admin's race command are not evolutions.
 */
final class GhoulRace {
    static final String HUMAN = "tensura:human";
    static final String GHOUL = "tensura:ghoul";
    static final String VAMPIRE = "tensura:vampire";

    private GhoulRace() {
    }

    private static final String CHANNEL = "ghoul_race";

    static void register() {
        RaceEvents.SET_RACE.register(GhoulRace::onSetRace);
        BloodlineAccess.addListener(GhoulRace::onBloodlineChange);
    }

    private static EventResult onSetRace(ManasRaceInstance oldRace, LivingEntity entity, ManasRaceInstance newRace, boolean evolution,
                                         Changeable<Boolean> teleport, Changeable<MutableComponent> message) {
        if (evolution && newRace != null && entity instanceof ServerPlayer p && !p.level().isClientSide && Ghouls.isGhoul(p)) {
            String target = newRace.getRaceId().toString();
            if (RaceKindTable.isVampireLine(target) && !GHOUL.equals(target)) {
                // the one evolution a Ghoul may take: a tick later, if nothing refused it, the Ghoul flag ends
                RaceSettled.after(p, target, TurningHandler::ghoulEvolved);
                return EventResult.pass();
            }
            p.sendSystemMessage(Component.translatable("supernaturalbloodlines.turning.ghoul_no_evolve"));
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }

    private static String raceOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(null);
    }

    /**
     * The turning (R480): an exact human who comes back in it shows the Ghoul race until it ends. It ends in the vampire race when they joined the
     * vampires, and in human again otherwise (a failed turning, a cure, a hunter's or a werewolf's quiet end).
     */
    private static void onTurningChange(ServerPlayer p, BloodlineAccess.BloodlineChange change) {
        if (change.after().ghoul() || change.before().ghoul()) { // a Sanguinare Ghoul has its own end, below
            return;
        }
        if (!change.before().inTurning() && change.after().inTurning()) {
            if (HUMAN.equals(raceOf(p))) {
                setRace(p, GHOUL);
            }
        } else if (change.before().inTurning() && !change.after().inTurning() && GHOUL.equals(raceOf(p))) {
            // human first, before the caller joins or kills them (a Ghoul race did not die of the failed turning); a join then makes the vampire race
            // (VampireSync, R20a), and a tick later this does when vampirism_tensura is off
            setRace(p, HUMAN);
            RaceSettled.after(p, HUMAN, GhoulRace::settleTurningRace);
        }
    }

    private static void settleTurningRace(ServerPlayer p) {
        if (Ghouls.inVampireFaction(p) && !BloodlineAccess.get(p).ghoul() && HUMAN.equals(raceOf(p))) {
            setRace(p, VAMPIRE);
        }
    }

    private static void onBloodlineChange(ServerPlayer p, BloodlineAccess.BloodlineChange change) {
        onTurningChange(p, change);
        boolean was = change.before().ghoul();
        boolean is = change.after().ghoul();
        if (was == is) {
            return;
        }
        String race = raceOf(p);
        if (is && HUMAN.equals(race)) {
            setRace(p, GHOUL);
        } else if (!is && GHOUL.equals(race)) {
            // in the vampire faction the turning is done; out of it the Ghoul left the vampires (a cure), and the race goes back to
            // human as VampireSync.raceOnCure does, so it also does when vampirism_tensura (which owns that mapping) is off
            setRace(p, Ghouls.inVampireFaction(p) ? VAMPIRE : HUMAN);
        }
    }

    /** Through our guard channel: the race mapper takes the write for a pick of the race and would make a Ghoul of the player (R470). */
    private static void setRace(ServerPlayer p, String race) {
        ReentrancyGuard.run(p.getUUID(), CHANNEL, () -> RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(race), false));
    }
}
