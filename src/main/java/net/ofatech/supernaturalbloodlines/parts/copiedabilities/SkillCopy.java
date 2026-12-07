package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedState;
import net.ofatech.supernaturalbloodlines.core.copied.CopyRules;
import net.ofatech.supernaturalbloodlines.parts.mimicry.Acquisition;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicTags;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;

/**
 * Analysing or eating a creature may teach the player one of its skills. The player owns Predator or Gluttony and has an analysis skill on (the Mimicry
 * gate); each creature type gets one roll per route (analysed, eaten); only resistance and common skills are candidates unless a setting widens it
 * (racial skills never); a copy costs magicules and counts against a lifetime cap. The skill is learned like any other, without Tensura's own price and
 * without the mark that lets one of our other sources forget it. Every decision is {@link CopyRules#decide}.
 */
public final class SkillCopy {
    public enum Route { ANALYSED, EATEN }

    static final int PERIOD = 10;
    private static final String NO_MAGICULE_COST = "NoMagiculeCost";
    private static final String NO_SOUL_ENERGY_COST = "NoSoulEnergyCost";

    private SkillCopy() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0 && CopiedConfig.copyEnabled()) {
                double range = Acquisition.analysisRange(p);
                if (range > 0 && Acquisition.holdsSkill(p)) {
                    Acquisition.lookedAt(p, range).ifPresent(target -> attempt(p, target, Route.ANALYSED));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            ServerPlayer p = Acquisition.devouredBy(e.getSource());
            if (p != null) {
                attempt(p, e.getEntity(), Route.EATEN);
            }
        });
    }

    private static boolean allowed(ManasSkill skill) {
        return skill instanceof Skill s
                && CopyRules.allowed(s.getType().getSerializedName(), CopiedConfig.copyAllowExtra(), CopiedConfig.copyAllowUnique(), CopiedConfig.copyAllowUltimate());
    }

    /** The creature's learned skills the player may copy: allowed types, and not one the player already has. */
    public static List<ManasSkill> candidates(ServerPlayer p, LivingEntity target) {
        List<ManasSkill> out = new ArrayList<>();
        var mine = SkillAPI.getSkillsFrom(p);
        for (ManasSkillInstance held : learned(target)) {
            ManasSkill skill = held.getSkill();
            if (allowed(skill) && mine.getSkill(skill.getRegistryName()).isEmpty()) {
                out.add(skill);
            }
        }
        return out;
    }

    private static Collection<ManasSkillInstance> learned(LivingEntity target) {
        return SkillAPI.getSkillsFrom(target).getLearnedSkills();
    }

    public static CopyRules.Copy attempt(ServerPlayer p, LivingEntity target, Route route) {
        return attempt(p, target, route, p.getRandom().nextDouble());
    }

    /** One roll, with the number it is judged by (a test pins it). */
    public static CopyRules.Copy attempt(ServerPlayer p, LivingEntity target, Route route, double roll) {
        if (!CopiedConfig.copyEnabled()) {
            return CopyRules.Copy.OFF;
        }
        double range = Acquisition.analysisRange(p);
        boolean gate = !(target instanceof net.minecraft.world.entity.player.Player) && !MimicTags.forbidden(target.getType()) && Acquisition.holdsSkill(p) && range > 0 && p.distanceTo(target) <= range;
        String key = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()) + "|" + route.name().toLowerCase(Locale.ROOT);
        CopiedState state = p.getData(CopiedSaved.STATE);
        List<ManasSkill> candidates = gate && !state.tried().contains(key) ? candidates(p, target) : List.of();
        double cost = CopiedConfig.copyCost();
        CopyRules.Copy result = CopyRules.decide(new CopyRules.Facts(true, gate, state.tried().contains(key), state.copied(), CopiedConfig.copyMax(), !candidates.isEmpty(), roll,
                CopiedConfig.copyChance(), Cost.have(p), cost));
        switch (result) {
            case OK -> {
                ManasSkill skill = candidates.get((int) Math.min(candidates.size() - 1, Math.floor(roll / Math.max(1.0E-9, CopiedConfig.copyChance()) * candidates.size())));
                Cost.take(p, cost);
                learn(p, skill);
                p.setData(CopiedSaved.STATE, state.withTried(key, CopiedState.MAX_TRIED).withCopied());
                p.displayClientMessage(Component.translatable("supernaturalbloodlines.copied.learned", skill.getName(), target.getType().getDescription()), true);
            }
            case FAILED -> p.setData(CopiedSaved.STATE, state.withTried(key, CopiedState.MAX_TRIED));
            // a creature with no skill at all is cheap to look at again; one whose skills are all out of bounds is not worth another look
            case NO_CANDIDATE -> {
                if (!learned(target).isEmpty()) {
                    p.setData(CopiedSaved.STATE, state.withTried(key, CopiedState.MAX_TRIED));
                }
            }
            case NO_MAGICULE -> p.displayClientMessage(Component.translatable("supernaturalbloodlines.copied.too_poor", target.getType().getDescription()), true);
            default -> {
            }
        }
        return result;
    }

    private static void learn(ServerPlayer p, ManasSkill skill) {
        ManasSkillInstance instance = skill.createDefaultInstance();
        instance.getOrCreateTag().putBoolean(NO_MAGICULE_COST, true);
        // Mysticism charges soul energy for a learned Tensura skill: its own one-shot free switch, taken off again once the skill is held
        instance.getOrCreateTag().putBoolean(NO_SOUL_ENERGY_COST, true);
        var skills = SkillAPI.getSkillsFrom(p);
        skills.learnSkill(instance);
        skills.getSkill(skill.getRegistryName()).map(ManasSkillInstance::getTag).ifPresent(tag -> {
            if (tag != null) {
                tag.remove(NO_SOUL_ENERGY_COST);
            }
        });
    }
}
