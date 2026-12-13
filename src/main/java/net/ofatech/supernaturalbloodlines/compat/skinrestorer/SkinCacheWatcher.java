package net.ofatech.supernaturalbloodlines.compat.skinrestorer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMaps;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMasks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.GreySkins;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.HairPaint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.VampireMasks;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;

/**
 * Watches for skin texture changes and clears per-UUID caches when a player's skin changes.
 * This ensures FaceMaps, FaceMasks, GreySkins, HairPaint, VampireMasks, and WolfTextures
 * are refreshed with the new skin's pixels.
 */
public final class SkinCacheWatcher {
    private static final Map<UUID, ResourceLocation> LAST_SKIN = new ConcurrentHashMap<>();

    private SkinCacheWatcher() {
    }

    /** Registers the tick listener that checks for skin changes. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkinCacheWatcher::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        // Check all players in the level
        for (AbstractClientPlayer player : mc.level.players()) {
            checkSkinChange(player);
        }
    }

    private static void checkSkinChange(AbstractClientPlayer player) {
        UUID id = player.getUUID();
        ResourceLocation currentSkin = player.getSkin().texture();
        ResourceLocation lastSkin = LAST_SKIN.get(id);

        if (lastSkin == null) {
            LAST_SKIN.put(id, currentSkin);
            return;
        }

        if (!lastSkin.equals(currentSkin)) {
            SupernaturalBloodlines.LOGGER.debug("Skin changed for player {}: {} -> {}", player.getName().getString(), lastSkin, currentSkin);
            LAST_SKIN.put(id, currentSkin);
            clearCachesForPlayer(id);
        }
    }

    /** Clears all skin-dependent caches for the given player UUID. */
    public static void clearCachesForPlayer(UUID playerId) {
        // These caches are keyed by skin texture, not UUID, so we clear them entirely.
        // A more granular approach would require restructuring the caches.
        FaceMaps.clear();
        FaceMasks.clear();
        GreySkins.clear();
        HairPaint.clear();
        VampireMasks.clear();
        WolfTextures.clear();
    }

    /** Clears the tracking map (e.g., on logout). */
    public static void clearTracking() {
        LAST_SKIN.clear();
    }
}