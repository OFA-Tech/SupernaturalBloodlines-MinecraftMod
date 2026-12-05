package net.ofatech.supernaturalbloodlines.parts.mimicry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The two data tags the part reads: what nobody may become, and what passes as human. Both can be extended by a datapack. */
public final class MimicTags {
    public static final TagKey<EntityType<?>> FORBIDDEN = tag("mimic_forbidden");
    public static final TagKey<EntityType<?>> HUMAN = tag("mimic_human");

    private MimicTags() {
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name));
    }
}
