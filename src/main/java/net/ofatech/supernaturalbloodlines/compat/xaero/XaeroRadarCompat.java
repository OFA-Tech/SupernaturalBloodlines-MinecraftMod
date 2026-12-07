package net.ofatech.supernaturalbloodlines.compat.xaero;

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

/**
 * Xaero's Minimap and World Map (and what builds on their radar: XaeroPlus, the Waystones and Ping to Map add-ons draw no players of their own) with the players our
 * mod hides (R641). Xaero is All Rights Reserved and has no filter hook, so it is reached by name through reflection and only behind {@code isLoaded("xaerominimap")}.
 * Its radar lists are filled at the start of each client tick and drawn from the same lists every frame; this listener runs after that update and takes out a player who
 * is drawn as a creature, is invisible, or is cloaked (the radar can show a player or not, it cannot show the creature). Client only. Any failure ends in one warning
 * and Xaero's own radar is left as it is.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, value = Dist.CLIENT)
public final class XaeroRadarCompat {
    private static Object module;
    private static boolean failed;

    private XaeroRadarCompat() {
    }

    private static boolean loaded() {
        return ModList.get().isLoaded("xaerominimap");
    }

    /** Xaero's update runs on {@code ClientTickEvent.Pre}; this is the Post of the same tick. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post e) {
        if (failed || !loaded() || Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) {
            return;
        }
        try {
            if (module == null) {
                module = Class.forName("xaero.hud.minimap.BuiltInHudModules").getField("MINIMAP").get(null);
            }
            RadarPrune.prune(RadarPrune.entityLists(module), XaeroRadarCompat::hidden);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Xaero radar compat: not available ({}); the radar shows players as Xaero draws them, including one in a creature form", ex.toString());
        }
    }

    static boolean hidden(Object entity) {
        return entity instanceof Player player && !SeenClient.of(player).onRadar();
    }
}
