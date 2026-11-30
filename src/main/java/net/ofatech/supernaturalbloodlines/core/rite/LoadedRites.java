package net.ofatech.supernaturalbloodlines.core.rite;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Whether one of our rites is in Enchanted's rite registry (a synced datapack registry, so the client has it too). A rite of a part or mod that is off is
 * not; its unlock advancements stay loaded (they hold the players' progress), so this is what keeps such a rite out of view. Names the registry by id, so it
 * loads no Enchanted class and answers false without Enchanted.
 */
public final class LoadedRites {
    private static final ResourceKey<Registry<Object>> RITES = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("enchanted", "circle_magic/rite"));

    private LoadedRites() {
    }

    public static boolean loaded(RegistryAccess access, String rite) {
        return access.registry(RITES).map(r -> r.containsKey(ResourceLocation.fromNamespaceAndPath(RiteAdvancements.MODID, rite))).orElse(false);
    }
}
