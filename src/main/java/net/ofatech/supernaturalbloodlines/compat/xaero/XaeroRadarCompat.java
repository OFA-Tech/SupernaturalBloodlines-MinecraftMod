package net.ofatech.supernaturalbloodlines.compat.xaero;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.client.SeenClient;
import net.ofatech.supernaturalbloodlines.shared.compat.RadarPrune;
import net.ofatech.supernaturalbloodlines.shared.compat.TrackerPrune;
import net.ofatech.supernaturalbloodlines.shared.compat.XaeroReach;

/**
 * Xaero's Minimap and World Map with the players our mod hides (R641, R860). Xaero is All Rights Reserved and has no filter hook, so it is reached by name through
 * reflection and only behind {@code isLoaded}. Two things draw a player: the Minimap's radar (the World Map draws the same radar when the Minimap is there) and the
 * tracked-player list a party or team mod makes the server sync (the World Map alone draws only that). The radar lists are filled at the start of each client tick and
 * drawn from the same lists every frame; this listener runs after that update and takes out a player who is drawn as a creature, is invisible, or is cloaked (the radar
 * can show a player or not, it cannot show the creature). A player taken off the radar would otherwise come back as a head from the tracked list, so the same rule
 * is applied there: a tracked player the client has an entity for. One who is out of the client's range is not known and stays (the party shares that on purpose).
 * Client only. Each target fails on its own: one warning, and Xaero's own list is left as it is.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, value = Dist.CLIENT)
public final class XaeroRadarCompat {
    private static Object module;
    private static boolean radarFailed;
    private static boolean minimapTrackerFailed;
    private static boolean mapTrackerFailed;

    private XaeroRadarCompat() {
    }

    private static boolean loaded(String id) {
        return ModList.get().isLoaded(id);
    }

    /** Xaero's update runs on {@code ClientTickEvent.Pre}; this is the Post of the same tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post e) {
        if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) {
            return;
        }
        if (!radarFailed && loaded("xaerominimap")) {
            try {
                if (module == null) {
                    module = Class.forName("xaero.hud.minimap.BuiltInHudModules").getField("MINIMAP").get(null);
                }
                RadarPrune.prune(RadarPrune.entityLists(module), XaeroRadarCompat::hidden);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                radarFailed = true;
                SupernaturalBloodlines.LOGGER.warn("Xaero radar compat: not available ({}); the radar shows players as Xaero draws them, including one in a creature form", ex.toString());
            }
        }
        if (!minimapTrackerFailed && loaded("xaerominimap")) {
            try {
                Object session = Class.forName("xaero.common.XaeroMinimapSession").getMethod("getCurrentSession").invoke(null);
                pruneTracked(XaeroReach.follow(session, "getMinimapProcessor", "getSyncedTrackedPlayerManager"));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                minimapTrackerFailed = true;
                SupernaturalBloodlines.LOGGER.warn("Xaero minimap tracked-player compat: not available ({}); a party member in a creature form is drawn as a head on the minimap", ex.toString());
            }
        }
        if (!mapTrackerFailed && loaded("xaeroworldmap")) {
            try {
                Object session = Class.forName("xaero.map.WorldMapSession").getMethod("getCurrentSession").invoke(null);
                pruneTracked(XaeroReach.follow(session, "getMapProcessor", "getClientSyncedTrackedPlayerManager"));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                mapTrackerFailed = true;
                SupernaturalBloodlines.LOGGER.warn("Xaero world map tracked-player compat: not available ({}); a party member in a creature form is drawn as a head on the world map", ex.toString());
            }
        }
    }

    private static void pruneTracked(Object manager) throws ReflectiveOperationException {
        if (manager != null) {
            TrackerPrune.prune(TrackerPrune.trackedPlayers(manager), XaeroRadarCompat::hiddenId);
        }
    }

    static boolean hidden(Object entity) {
        return entity instanceof Player player && !SeenClient.of(player).onRadar();
    }

    /** A tracked player the client has an entity for; anyone else is not known, so stays. */
    static boolean hiddenId(UUID id) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getPlayerByUUID(id) instanceof Player player && player != mc.player && hidden(player);
    }
}
