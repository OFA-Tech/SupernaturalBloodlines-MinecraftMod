package net.ofatech.supernaturalbloodlines.restart;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.ability.TensuraSkillInstance;
import io.github.manasmods.tensura.item.misc.ResetScrollItem;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.world.TensuraGameRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * Tensura. A restart is Tensura's own new-player path: {@code ResetScrollItem.resetEverything} (what {@code /tensura edit <t> reset all} runs) forgets every Tensura
 * skill, resets the energy, sets the race to human and opens {@code ReincarnationMenu}, Tensura's race picker (Great Sage replaces its screen on the client). Before it
 * the earned skills are recorded with their whole instance (mastery, toggle, modes, tag); an unseal learns them again, free. Linked to Tensura.
 */
final class TensuraSystem implements RestartSystem {
    /** Marks a record whose skill was a truly unique one, so its owner is entered again with it. */
    private static final String UNIQUE_MARK = "supernaturalbloodlines_unique";

    /** The race change that may bring a skill back; handled on the next tick. Our own listener: nothing of another builder's is touched. */
    static void listen() {
        RaceEvents.SET_RACE.register((old, entity, next, evolution, cancel, message) -> {
            if (entity instanceof ServerPlayer p) {
                Restart.mark(p);
            }
            return EventResult.pass();
        });
    }

    @Override
    public List<Sealed> seal(ServerPlayer p, Scope scope) {
        List<Sealed> out = new ArrayList<>();
        if (!scope.includes(Scope.TENSURA)) {
            return out;
        }
        ManasRaceInstance race = RaceAPI.getRaceFrom(p).getRace().orElse(null);
        double ep = EnergyHelper.getMaxEP(p);
        int mpCost = p.level().getGameRules().getInt(TensuraGameRules.MP_SKILL_COST);
        var unique = TensuraStorages.getUniqueStorageFrom(p.server.overworld());
        for (ManasSkillInstance inst : List.copyOf(SkillAPI.getSkillsFrom(p).getLearnedSkills())) {
            CompoundTag tag = inst.getTag();
            // a learning skill (negative mastery) is Tensura's own progress, a temporary one runs out, a granted one is derived again from the race or the hub
            if (!(inst instanceof TensuraSkillInstance) || inst.getMastery() < 0 || inst.isTemporarySkill() || tag != null && tag.getBoolean(SkillOwners.GRANTED_TAG)) {
                continue;
            }
            ResourceLocation id = inst.getSkill().getRegistryName();
            boolean raceOwned = race != null && race.isIntrinsicSkill(p, inst.getSkill());
            double cost = inst.getSkill() instanceof TensuraSkill ts ? ts.getAcquiringMagiculeCost(inst) * mpCost / 100.0 : -1;
            CompoundTag nbt = inst.toNBT();
            if (p.getUUID().equals(unique.getOwner(id))) {
                nbt.putBoolean(UNIQUE_MARK, true);
            }
            out.add(new Sealed(Sealed.TENSURA, id.toString(), "", 0, raceOwned, cost, ep, nbt.toString()));
        }
        return out;
    }

    @Override
    public void reset(ServerPlayer p, Scope scope, Report report) {
        if (!scope.includes(Scope.TENSURA)) {
            return;
        }
        ResetScrollItem.resetEverything(p);
        // the reset leaves the maximums as they were until the pick sets them (ReincarnationMenu.setRace); a starting human's range now, so the EP is a start value at once
        if (io.github.manasmods.tensura.registry.race.TensuraRaces.HUMAN.get() instanceof io.github.manasmods.tensura.race.TensuraRace human) {
            human.resetExistenceData(p);
        }
        report.did("tensura");
    }

    @Override
    public void facts(ServerPlayer p, Facts f) {
        // while Tensura's race picker is open nothing comes back: the race and the energy are not chosen yet
        if (TensuraStorages.getPlayerDataFrom(p).getInResetProgress() != 0) {
            return;
        }
        f.maxEp = EnergyHelper.getMaxEP(p);
        f.maxMagicule = EnergyHelper.getMaxMagicule(p);
        RaceAPI.getRaceFrom(p).getRace().ifPresent(r -> r.getIntrinsicSkills(p).forEach(s -> f.raceIntrinsic.add(s.getRegistryName().toString())));
        for (ManasSkillInstance i : SkillAPI.getSkillsFrom(p).getLearnedSkills()) {
            if (i.getMastery() >= 0) {
                f.heldTensura.add(i.getSkill().getRegistryName().toString());
            }
        }
    }

    @Override
    public boolean handles(String system) {
        return Sealed.TENSURA.equals(system);
    }

    @Override
    public boolean restore(ServerPlayer p, Sealed s) {
        ResourceLocation id = ResourceLocation.parse(s.id());
        ManasSkill skill = SkillAPI.getSkillRegistry().get(id);
        if (skill == null) {
            return true; // the skill is gone from the game
        }
        Skills storage = SkillAPI.getSkillsFrom(p);
        ManasSkillInstance held = storage.getSkill(skill).orElse(null);
        CompoundTag nbt;
        try {
            nbt = s.data().isEmpty() ? new CompoundTag() : TagParser.parseTag(s.data());
        } catch (CommandSyntaxException e) {
            SupernaturalBloodlines.LOGGER.warn("Restart: the record of {} for {} cannot be read: {}", s.id(), p.getGameProfile().getName(), e.getMessage());
            nbt = new CompoundTag();
        }
        boolean unique = nbt.getBoolean(UNIQUE_MARK);
        nbt.remove(UNIQUE_MARK);
        double recorded = nbt.isEmpty() ? 0 : ManasSkillInstance.fromNBT(nbt).getMastery();
        if (held != null && held.getMastery() >= 0) {
            // the new race gave it already: keep the better mastery
            if (held.getMastery() < recorded) {
                held.setMastery(recorded);
                held.markDirty();
            }
            return true;
        }
        ManasSkillInstance instance = nbt.isEmpty() ? skill.createDefaultInstance() : ManasSkillInstance.fromNBT(nbt);
        // the cost was paid when it was earned: Tensura's one-shot free switches (they are taken off again while it is learned)
        instance.getOrCreateTag().putBoolean("NoMagiculeCost", true);
        instance.getOrCreateTag().putBoolean(SkillOwners.NO_SOUL_ENERGY_COST, true);
        boolean toggled = instance.isToggled();
        instance.setToggled(false);
        boolean ok = SkillHelper.learnSkill(p, instance);
        ManasSkillInstance now = storage.getSkill(skill).orElse(null);
        if (now != null) {
            CompoundTag tag = now.getTag();
            if (tag != null) {
                tag.remove(SkillOwners.NO_SOUL_ENERGY_COST);
            }
            if (toggled && now.canBeToggled(p)) {
                now.setToggled(true);
                now.onToggleOn(p);
                now.markDirty();
            }
        }
        if (ok && unique) {
            TensuraStorages.getUniqueStorageFrom(p.server.overworld()).addSkill(id, p.getUUID());
        }
        return now != null && now.getMastery() >= 0;
    }
}
