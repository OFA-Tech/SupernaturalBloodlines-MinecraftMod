package net.ofatech.supernaturalbloodlines.compat.skinrestorer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.SkinChanges;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMaps;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMasks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.GreySkins;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.HairPaint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.SkinPixels;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.VampireMasks;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;

/**
 * When a player's skin changes in the world (SkinRestorer's {@code /skin} in human form, or any skin server), lets go of everything made from the old skin: face fit,
 * masks, hair paint, grey skins, eye masks and Skin Layers' pixels. Those caches are keyed by the skin texture, so the new skin is read fresh either way; this frees the
 * old one's textures at once. Client only.
 */
public final class SkinCacheWatcher {
    private static final SkinChanges SEEN = new SkinChanges();

    private SkinCacheWatcher() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkinCacheWatcher::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        // a handful of players a tick, one map lookup each
        for (AbstractClientPlayer player : mc.level.players()) {
            if (SEEN.changed(player.getUUID(), player.getSkin().texture().toString())) {
                SupernaturalBloodlines.LOGGER.debug("Skin of {} changed: its face fit, masks and paint are made again", player.getName().getString());
                clearCaches();
            }
        }
    }

    /** Frees every skin-made texture; the ones still in use are made again on their next draw. */
    public static void clearCaches() {
        FaceMaps.clear();
        FaceMasks.clear();
        GreySkins.clear();
        HairPaint.clear();
        VampireMasks.clear();
        WolfTextures.clear();
        SkinPixels.clear();
    }

    /** On logout. */
    public static void clearTracking() {
        SEEN.forget(null);
    }
}
