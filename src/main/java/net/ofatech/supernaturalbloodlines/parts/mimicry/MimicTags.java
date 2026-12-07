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
    /** An exception to {@link #FORBIDDEN}: a type listed there that a table entry of ours still means (a boss of another mod that is a Copied Abilities form). */
    public static final TagKey<EntityType<?>> ALLOWED = tag("mimic_allowed");

    private MimicTags() {
    }

    /** No one may become this, nor learn from it: a player, a dragon, a wither, and the bosses of other mods ({@code #c:bosses} and the ones that keep their own tag), bar the exceptions. */
    public static boolean forbidden(EntityType<?> type) {
        return type.is(FORBIDDEN) && !type.is(ALLOWED);
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name));
    }
}
