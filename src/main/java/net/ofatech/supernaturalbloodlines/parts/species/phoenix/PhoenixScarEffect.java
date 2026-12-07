package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The X the Phoenix Sword leaves (R820): a wound that never closes, one heart of maximum health. The mark itself lives in {@link PhoenixData}. */
public final class PhoenixScarEffect extends MobEffect {
    public static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "effect.phoenix_scar");

    public PhoenixScarEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B1A1A);
        addAttributeModifier(Attributes.MAX_HEALTH, HEALTH_ID, -2.0, Operation.ADD_VALUE);
    }
}
