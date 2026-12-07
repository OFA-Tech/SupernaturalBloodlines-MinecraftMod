package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.core.network.HallucinationPayload;

/**
 * A soul the Phoenix Sword trapped and let go (R822): Weakness II (-4 attack a level, level II) and Slowness I (-15%), and a hallucination every 30
 * seconds (the same ones as the Hunter's Curse). No vampire ability is blocked.
 */
public final class HauntedEffect extends MobEffect {
    public static final ResourceLocation ATTACK_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "effect.haunted.attack");
    public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "effect.haunted.speed");
    /** The amplifier that makes it Weakness II. */
    public static final int AMPLIFIER = 1;

    public HauntedEffect() {
        super(MobEffectCategory.HARMFUL, 0x4B3B6B);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, ATTACK_ID, -4.0, Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, SPEED_ID, -0.075, Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % PhoenixRules.HAUNT_HALLUCINATION_TICKS == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer p) {
            HallucinationPayload.send(p, HallucinationPayload.Kind.random(p.getRandom()));
        }
        return true;
    }
}
