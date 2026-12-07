package net.ofatech.supernaturalbloodlines.parts.racemerge;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ReentrancyGuard;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;

/**
 * A player who logs in on a merged race is moved to its kept stage (R577), with a chat line naming both. ManasCore's {@code setRace} keeps EP, aura, magicule and skills
 * (measured by {@code SetRaceMeasureGameTests}); the move still records them and puts back anything an addon's {@code onRaceSet} changed. Nothing happens with the switch off.
 */
public final class RaceMigration {
    private static final String CHANNEL = "race_merge";

    private RaceMigration() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !p.level().isClientSide) {
                onLogin(p);
            }
        });
    }

    /** What a race change must not take from a player. */
    record Kept(double maxAura, double maxMagicule, double aura, double magicule, List<ManasSkillInstance> skills) {
        static Kept of(ServerPlayer p) {
            IExistence e = TensuraStorages.getExistenceFrom(p);
            List<ManasSkillInstance> skills = new ArrayList<>();
            SkillAPI.getSkillsFrom(p).getLearnedSkills().forEach(s -> skills.add(s.copy()));
            return new Kept(EnergyHelper.getMaxAura(p), EnergyHelper.getMaxMagicule(p), e.getAura(), e.getMagicule(), skills);
        }

        /** Puts back what the set changed; returns whether it had to. */
        boolean restore(ServerPlayer p) {
            boolean changed = false;
            IExistence e = TensuraStorages.getExistenceFrom(p);
            if (EnergyHelper.getMaxAura(p) != maxAura) {
                EnergyHelper.setMaxAura(p, maxAura);
                changed = true;
            }
            if (EnergyHelper.getMaxMagicule(p) != maxMagicule) {
                EnergyHelper.setMaxMagicule(p, maxMagicule);
                changed = true;
            }
            if (e.getAura() != aura) {
                e.setAura(aura);
                changed = true;
            }
            if (e.getMagicule() != magicule) {
                e.setMagicule(magicule);
                changed = true;
            }
            var held = SkillAPI.getSkillsFrom(p);
            for (ManasSkillInstance s : skills) {
                if (held.getSkill(s.getSkillId()).isEmpty()) {
                    held.learnSkill(s);
                    changed = true;
                }
            }
            if (changed) {
                e.markDirty();
            }
            return changed;
        }
    }

    /** The chat line: both races by name. */
    public static Component message(ManasRace from, ManasRace to) {
        return Component.translatable("supernaturalbloodlines.race_merge.moved", from.createDefaultInstance().getDisplayName(), to.createDefaultInstance().getDisplayName());
    }

    /** Moves the player if their race is merged; the union is looked at after. Returns whether they moved. */
    public static boolean onLogin(ServerPlayer p) {
        boolean moved = migrate(p);
        UnionGrants.onLogin(p);
        return moved;
    }

    static boolean migrate(ServerPlayer p) {
        MergeTable table = RaceMergeData.table();
        if (table.isEmpty()) {
            return false;
        }
        Optional<String> current = RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString());
        Optional<String> kept = current.flatMap(table::kept);
        if (kept.isEmpty()) {
            return false;
        }
        ManasRace from = RaceMergeData.race(current.get());
        ManasRace to = RaceMergeData.race(kept.get());
        if (from == null || to == null) {
            return false;
        }
        Kept before = Kept.of(p);
        boolean[] done = {false};
        ReentrancyGuard.run(p.getUUID(), CHANNEL, () -> {
            try {
                done[0] = RaceAPI.getRaceFrom(p).setRace(to.createDefaultInstance(), false, false, null);
            } catch (RuntimeException e) {
                // an addon's own hook threw while the new race's skills were learned (Kumodesu's High Ogre -> Kijin does): the race is set by then, the skills are put back below
                SupernaturalBloodlines.LOGGER.warn("race_merge: setting {} for {} threw {}", kept.get(), p.getName().getString(), e.toString());
                done[0] = kept.get().equals(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse(""));
            }
        });
        if (!done[0]) {
            SupernaturalBloodlines.LOGGER.warn("race_merge: {} could not be moved from {} to {}", p.getName().getString(), current.get(), kept.get());
            return false;
        }
        if (before.restore(p)) {
            SupernaturalBloodlines.LOGGER.warn("race_merge: setting {} changed {}'s EP or skills; put back", kept.get(), p.getName().getString());
        }
        p.sendSystemMessage(message(from, to));
        SupernaturalBloodlines.LOGGER.info("race_merge: {} moved from {} to {}", p.getName().getString(), current.get(), kept.get());
        return true;
    }
}
