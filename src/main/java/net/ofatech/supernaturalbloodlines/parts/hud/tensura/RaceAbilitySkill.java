package net.ofatech.supernaturalbloodlines.parts.hud.tensura;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.TensuraUse;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelService;

/**
 * The player's race ability as a Tensura skill, so it sits in Tensura's own presets like any skill: pressing it starts the race's held ability the way Tensura's race
 * key does, releasing it ends it. The race keeps its own cooldown, so ManasCore's is ignored. Granted by {@link RaceAbilitySkills} to whoever has a race ability.
 */
public final class RaceAbilitySkill extends Skill {
    public RaceAbilitySkill() {
        super(SkillType.INTRINSIC);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return LoadoutRules.RACE_ABILITY_ICON;
    }

    @Override
    public boolean canInteractSkill(ManasSkillInstance instance, LivingEntity entity) {
        return super.canInteractSkill(instance, entity) && (!(entity instanceof ServerPlayer p) || WheelService.raceAbilityAvailable(p));
    }

    @Override
    public boolean canIgnoreCoolDown(ManasSkillInstance instance, LivingEntity entity, int mode) {
        return true;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (entity instanceof ServerPlayer p) {
            TensuraUse.pressRace(p);
        }
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        return entity instanceof ServerPlayer p && TensuraUse.raceHeld(p);
    }

    @Override
    public void onRelease(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int keyNumber, int mode) {
        if (entity instanceof ServerPlayer p) {
            TensuraUse.releaseRace(p);
        }
    }
}
