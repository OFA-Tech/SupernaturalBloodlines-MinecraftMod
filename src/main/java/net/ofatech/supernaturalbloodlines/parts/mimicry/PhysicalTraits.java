package net.ofatech.supernaturalbloodlines.parts.mimicry;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicTraits;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;

/** Puts the physical traits of the held form on the player as transient modifiers and takes them off again. No ability, only what the body's size gives. */
public final class PhysicalTraits {
    private static final List<String> IDS = List.of("light", "heavy");
    private static final List<net.minecraft.core.Holder<Attribute>> ATTRIBUTES = List.of(Attributes.SAFE_FALL_DISTANCE, Attributes.KNOCKBACK_RESISTANCE);

    private PhysicalTraits() {
    }

    static ResourceLocation modifierId(String trait) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mimic_" + trait);
    }

    /** Rebuilds the traits for this view: none when there is no form or the setting is off. */
    public static void sync(ServerPlayer p, MimicView view) {
        for (String id : IDS) {
            for (var attribute : ATTRIBUTES) {
                AttributeInstance instance = p.getAttribute(attribute);
                if (instance != null) {
                    instance.removeModifier(modifierId(id));
                }
            }
        }
        if (!MimicryConfig.traits() || view.dims().isEmpty()) {
            return;
        }
        for (MimicTraits.Trait t : MimicTraits.of(view.dims().get())) {
            BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(t.attribute())).ifPresent(holder -> {
                AttributeInstance instance = p.getAttribute(holder);
                if (instance != null) {
                    instance.addTransientModifier(new AttributeModifier(modifierId(t.id()), t.amount(), AttributeModifier.Operation.ADD_VALUE));
                }
            });
        }
    }
}
