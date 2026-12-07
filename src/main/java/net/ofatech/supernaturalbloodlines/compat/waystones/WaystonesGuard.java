package net.ofatech.supernaturalbloodlines.compat.waystones;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.EventPriority;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneTeleportContext;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard;

/**
 * The only class that names Waystones and Balm; reached only from {@link WaystonesCompat}, after {@code isLoaded("waystones")}. Waystones fires
 * {@code WaystoneTeleportEvent.Pre} before every warp (waystone, warp stone, scroll, plate, inventory button, and so Waystones Teleport Pets and
 * WaystonesSable, which go through its manager); cancelling it makes Waystones answer "cancelled" and spend nothing.
 */
final class WaystonesGuard {
    private WaystonesGuard() {
    }

    static void register() {
        // first of the listeners: a refusal of ours is the answer, whatever another mod adds
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesGuard::onPre, EventPriority.Highest);
    }

    static void onPre(WaystoneTeleportEvent.Pre event) {
        WaystoneTeleportContext context = event.getContext();
        if (!(context.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Waystone target = context.getTargetWaystone();
        ServerLevel level = target == null ? null : player.server.getLevel(target.getDimension());
        if (level == null) {
            return;
        }
        Vec3 to = Vec3.atCenterOf(target.getPos());
        TeleportGuard.check(player, level, to).ifPresent(why -> {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable(why.line()), true);
        });
    }
}
