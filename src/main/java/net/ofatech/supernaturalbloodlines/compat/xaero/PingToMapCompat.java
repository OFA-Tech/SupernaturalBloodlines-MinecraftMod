package net.ofatech.supernaturalbloodlines.compat.xaero;

import java.util.HashSet;
import java.util.Set;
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
import net.ofatech.supernaturalbloodlines.shared.compat.PingMapRule;
import net.ofatech.supernaturalbloodlines.shared.compat.XaeroReach;

/**
 * Ping to Map (All Rights Reserved) with the players our mod hides (R861). It turns a Ping Wheel ping into a temporary Minimap waypoint named after the author, from
 * the packet, so R643 (which clears the in-world label) does not reach it. After the tick that made the waypoint, one whose name is a hidden player's is renamed to
 * "Ping". Reached by method name through reflection, behind {@code isLoaded} for both mods. A ping from a player the client has no entity for keeps the tab-list name
 * (as the tab list itself shows it). Client only; one warning and nothing more if Xaero changes.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, value = Dist.CLIENT)
public final class PingToMapCompat {
    private static Object module;
    private static boolean failed;

    private PingToMapCompat() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (failed || mc.level == null || mc.player == null || !ModList.get().isLoaded("pingtomapxaeros") || !ModList.get().isLoaded("xaerominimap")) {
            return;
        }
        try {
            Set<String> hidden = hiddenNames(mc);
            if (hidden.isEmpty()) {
                return;
            }
            if (module == null) {
                module = Class.forName("xaero.hud.minimap.BuiltInHudModules").getField("MINIMAP").get(null);
            }
            Object set = XaeroReach.follow(module, "getCurrentSession", "getWorldManager", "getCurrentWorld", "getCurrentWaypointSet");
            if (set != null && XaeroReach.follow(set, "getWaypoints") instanceof Iterable<?> waypoints) {
                for (Object waypoint : waypoints) {
                    String initials = (String) XaeroReach.follow(waypoint, "getInitials");
                    boolean temporary = (Boolean) XaeroReach.follow(waypoint, "isTemporary");
                    String name = (String) XaeroReach.follow(waypoint, "getName");
                    if (PingMapRule.anonymise(initials, temporary, name, hidden)) {
                        waypoint.getClass().getMethod("setName", String.class).invoke(waypoint, PingMapRule.ANON_NAME);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Ping to Map compat: not available ({}); a ping waypoint carries its author's name, including a player we hide", ex.toString());
        }
    }

    private static Set<String> hiddenNames(Minecraft mc) {
        Set<String> names = new HashSet<>();
        for (Player player : mc.level.players()) {
            if (player != mc.player && !SeenClient.of(player).onRadar()) {
                names.add(player.getGameProfile().getName());
            }
        }
        return names;
    }
}
