package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Which Tensura subordinates a coven takes: the entity types in the tag {@code supernaturalbloodlines:coven_subordinates}, minus the vanilla witch and
 * every type of the Enchanted mod (a code deny-list, so a data pack cannot add them). The tag may be empty; then nothing joins a coven.
 */
public final class CovenNpcs {
    public static final TagKey<EntityType<?>> TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "coven_subordinates"));
    private static final String ENCHANTED = "enchanted";

    private CovenNpcs() {
    }

    private static volatile java.util.function.Predicate<EntityType<?>> override;

    /** For tests: stands in for the data tag (the deny-list still wins); null restores the tag. */
    public static void overrideTag(java.util.function.Predicate<EntityType<?>> inTag) {
        override = inTag;
    }

    public static boolean isWitchLike(Mob m) {
        return isWitchLike(m.getType());
    }

    static boolean isWitchLike(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        var o = override;
        return !denied(id) && (o != null ? o.test(type) : type.is(TAG));
    }

    /** The vanilla witch and anything from Enchanted never count, whatever a data pack says. */
    public static boolean denied(ResourceLocation id) {
        return id.equals(ResourceLocation.withDefaultNamespace("witch")) || ENCHANTED.equals(id.getNamespace());
    }
}