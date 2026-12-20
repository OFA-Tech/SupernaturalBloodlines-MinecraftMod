package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionBodies;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Re:Zero's Spirit Possession (Sloth, Witch of Sloth): on the player's death it takes the nearest mob and discards it, keeping nothing. The mob is kept as the
 * player's body just before the discard. Applied only with Re:Zero installed ({@code RaceFormsMixinPlugin}).
 */
@Pseudo
@Mixin(targets = {"com.killk.rezerotensura.skills.SlothSkill", "com.killk.rezerotensura.skills.WitchOfSlothSkill"}, remap = false)
public abstract class RezeroSpiritPossessionMixin {
    // shortcut: the mob was already hurt to death here, so a piece of equipment it dropped is missing from the body; a hook at the teleport would need the local
    @Redirect(method = "onDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;discard()V"), require = 0)
    private void supernaturalbloodlines$possessed(LivingEntity target, ManasSkillInstance instance, LivingEntity owner, DamageSource source) {
        if (owner instanceof ServerPlayer p && target != owner) {
            PossessionBodies.taken(p, target);
        }
        target.discard();
    }
}
