package net.ofatech.supernaturalbloodlines.parts.mimicry;

import java.util.List;
import net.minecraft.core.Holder;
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

/**
 * Puts the physical traits of the held form on the player as transient modifiers and takes them off again. No ability, only what the body's size gives.
 * It runs every second for every player, so a modifier that is already right is left alone (changing one marks the attribute for an update).
 */
public final class PhysicalTraits {
    private static final List<String> IDS = List.of("light", "heavy");
    private static final List<Holder<Attribute>> ATTRIBUTES = List.of(Attributes.SAFE_FALL_DISTANCE, Attributes.KNOCKBACK_RESISTANCE);

    private PhysicalTraits() {
    }

    static ResourceLocation modifierId(String trait) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mimic_" + trait);
    }

    /** Makes the player's traits those of this view: none when there is no form or the setting is off. */
    public static void sync(ServerPlayer p, MimicView view) {
        List<MimicTraits.Trait> wanted = MimicryConfig.traits() && view.dims().isPresent() ? MimicTraits.of(view.dims().get()) : List.of();
        for (int i = 0; i < IDS.size(); i++) {
            AttributeInstance instance = p.getAttribute(ATTRIBUTES.get(i));
            if (instance == null) {
                continue;
            }
            ResourceLocation id = modifierId(IDS.get(i));
            String trait = IDS.get(i);
            MimicTraits.Trait want = wanted.stream().filter(t -> t.id().equals(trait)).findFirst().orElse(null);
            AttributeModifier held = instance.getModifier(id);
            if (want == null) {
                if (held != null) {
                    instance.removeModifier(id);
                }
            } else if (held == null || held.amount() != want.amount()) {
                instance.removeModifier(id);
                BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(want.attribute())).ifPresent(holder -> {
                    AttributeInstance target = p.getAttribute(holder);
                    if (target != null) {
                        target.addTransientModifier(new AttributeModifier(id, want.amount(), AttributeModifier.Operation.ADD_VALUE));
                    }
                });
            }
        }
    }
}
