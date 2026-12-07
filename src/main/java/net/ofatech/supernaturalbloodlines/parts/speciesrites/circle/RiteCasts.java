package net.ofatech.supernaturalbloodlines.parts.speciesrites.circle;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard;

/**
 * Who is in a rite that is running (R624): the caster of every cast at a chalk, and the members who paid (the live links), for as long as Enchanted's rite
 * manager still runs a rite at that chalk. In memory: a restart ends it, and Enchanted's own rites survive it, which a teleport guard does not need.
 */
public final class RiteCasts {
    private record Cast(ResourceKey<Level> dimension, BlockPos chalk) {
    }

    private static final Map<UUID, Cast> CASTS = new ConcurrentHashMap<>();
    private static boolean registered;

    private RiteCasts() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> CASTS.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> CASTS.clear());
        TeleportGuard.setRiteSource(RiteCasts::inRunningRite);
    }

    /** Called when a rite starts at {@code chalk} (the cost hook): {@code caster} is in it from now, while a rite runs at that chalk. */
    public static void started(Level level, UUID caster, BlockPos chalk) {
        if (caster != null && !level.isClientSide) {
            CASTS.put(caster, new Cast(level.dimension(), chalk.immutable()));
        }
    }

    /** Whether the player cast a rite that is still running, or paid into one (a live link). */
    public static boolean inRunningRite(ServerPlayer player) {
        MinecraftServer server = player.server;
        Cast cast = CASTS.get(player.getUUID());
        if (cast != null) {
            ServerLevel level = server.getLevel(cast.dimension());
            if (level != null && RiteManager.getRiteAt(level, cast.chalk()) != null) {
                return true;
            }
            CASTS.remove(player.getUUID());
        }
        return LinkWindow.inRunningRite(server, player.getUUID());
    }

    /** Test clean-up. */
    public static void forget(UUID... players) {
        for (UUID id : players) {
            CASTS.remove(id);
        }
    }
}
