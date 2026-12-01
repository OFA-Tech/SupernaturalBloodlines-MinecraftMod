package net.ofatech.supernaturalbloodlines.core.rite;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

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

    /**
     * Whether a gated rite exists on the server: gated, its "known" advancement loaded, the rite itself loaded (not only its advancements, which always
     * are, so that a player's progress survives a part or addon that is off for a while), and its road not closed ({@link RiteUnlockTable#dormant}).
     * A rite that is not present is neither taught nor sealed, and what the player knew of it is kept.
     */
    public static boolean present(MinecraftServer server, String rite) {
        return RiteUnlockTable.isGated(rite) && server.getAdvancements().get(ResourceLocation.parse(RiteAdvancements.known(rite))) != null
                && loaded(server.registryAccess(), rite) && !RiteUnlockTable.dormant.test(rite);
    }

    /**
     * The client's part of {@link #present}: gated and in the synced registry. No advancement check (the client holds only its own progress) and no
     * dormant check: that predicate is set by this side's parts, which on a client need not be the server's, and the server neither teaches nor seals a
     * dormant rite anyway.
     */
    public static boolean presentOnClient(RegistryAccess access, String rite) {
        return RiteUnlockTable.isGated(rite) && loaded(access, rite);
    }
}
