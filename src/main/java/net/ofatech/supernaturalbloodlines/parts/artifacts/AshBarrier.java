package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.ash.AshColumns;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.AshHintClient;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * The dome of mountain ash (R482). Every loaded line block is a cell of its level's {@link AshColumns}; a closed loop of cells shuts in
 * the columns it encloses, from the bottom of the world to the build limit. An entity that {@link #blocked is blocked} (prey, or
 * carrying prey) never changes area: it is put back where it last was when it would, whatever moved it (a jump, flight, knock-back, a
 * dash), and a pearl or chorus fruit teleport across is cancelled. The same rule holds an open line against anything that gets over its
 * 2 block wall shape. The cache is rebuilt only when a line block is placed or removed; only entities in a chunk next to ash are looked at.
 */
public final class AshBarrier {
    private static final Map<Level, AshColumns> LEVELS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicInteger CELLS = new AtomicInteger();
    private static final Map<UUID, Track> TRACKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> HINTED = new ConcurrentHashMap<>();
    private static final int NONE = Integer.MIN_VALUE;
    private static final int HINT_EVERY = 20;
    private static int sent;

    private static final class Track {
        int version;
        int region;
        Vec3 good;

        Track(int version, int region, Vec3 good) {
            this.version = version;
            this.region = region;
            this.good = good;
        }
    }

    private AshBarrier() {
    }

    public static void add(Level level, BlockPos pos) {
        if (level instanceof ServerLevel) {
            AshColumns cols = LEVELS.computeIfAbsent(level, k -> new AshColumns());
            synchronized (cols) {
                if (!cols.hasCell(pos.getX(), pos.getY(), pos.getZ())) {
                    cols.add(pos.getX(), pos.getY(), pos.getZ());
                    CELLS.incrementAndGet();
                }
            }
        }
    }

    public static void remove(Level level, BlockPos pos) {
        AshColumns cols = level instanceof ServerLevel ? LEVELS.get(level) : null;
        if (cols != null) {
            synchronized (cols) {
                if (cols.hasCell(pos.getX(), pos.getY(), pos.getZ())) {
                    cols.remove(pos.getX(), pos.getY(), pos.getZ());
                    CELLS.decrementAndGet();
                }
            }
        }
    }

    /** The columns of a level, or null when none was ever laid in it. */
    public static AshColumns columns(Level level) {
        return LEVELS.get(level);
    }

    /** Whether the column of {@code pos} is inside a closed ring. */
    public static boolean insideRing(Level level, BlockPos pos) {
        AshColumns cols = columns(level);
        return cols != null && cols.insideAnyRing(pos.getX(), pos.getZ());
    }

    /** Who the dome holds: a vampire or werewolf type (what {@link Supernatural#isPrey} says), or whatever carries one. Spectators have no body to stop. */
    public static boolean blocked(Entity entity) {
        if (entity.isSpectator()) {
            return false;
        }
        if (Supernatural.isAshBound(entity)) {
            return true;
        }
        if (entity.isVehicle()) {
            for (Entity passenger : entity.getIndirectPassengers()) {
                if (Supernatural.isAshBound(passenger)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * One check of one entity (the tick listener, and the tests: a fake player does not tick).
     *
     * @return whether the entity was put back
     */
    @VisibleForTesting
    public static boolean checkNow(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || CELLS.get() == 0) {
            return false;
        }
        AshColumns cols = LEVELS.get(level);
        if (cols == null) {
            return false;
        }
        synchronized (cols) {
            int bx = entity.getBlockX();
            int bz = entity.getBlockZ();
            if (cols.isEmpty() || !cols.anyNear(bx >> 4, bz >> 4, 1) || entity.getVehicle() != null || !blocked(entity)) {
                forget(entity);
                return false;
            }
            int region = cols.region(bx, bz);
            Track t = TRACKS.get(entity.getUUID());
            if (t == null || t.version != cols.version()) {
                TRACKS.put(entity.getUUID(), new Track(cols.version(), region == AshColumns.ON_LINE_REGION ? NONE : region,
                        region == AshColumns.ON_LINE_REGION ? null : entity.position()));
                return false;
            }
            if (region == AshColumns.ON_LINE_REGION) {
                if (t.good != null && cols.lineAround(bx, bz, entity.getY(), cols.reach(bx, bz))) {
                    putBack(level, entity, t.good);
                    return true;
                }
                return false;
            }
            if (t.region == NONE) {
                t.region = region;
                t.good = entity.position();
                return false;
            }
            if (region != t.region || sweptThroughLine(cols, t.good, entity.position())) {
                putBack(level, entity, t.good);
                return true;
            }
            t.good = entity.position();
            if (entity.horizontalCollision && touches(cols, bx, bz, entity.getY())) {
                hint(level, entity, entity.position());
            }
            return false;
        }
    }

    /** Whether the straight way from one tick's position to the next goes over a line column (a fast dash skips the column the tick never sees). */
    private static boolean sweptThroughLine(AshColumns cols, Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        int samples = (int) Math.min(16, Math.ceil(Math.sqrt(dx * dx + dz * dz) / 0.5));
        for (int i = 1; i < samples; i++) {
            double f = (double) i / samples;
            int x = (int) Math.floor(from.x + dx * f);
            int z = (int) Math.floor(from.z + dz * f);
            if (cols.region(x, z) == AshColumns.ON_LINE_REGION && cols.lineAround(x, z, from.y + (to.y - from.y) * f, cols.reach(x, z))) {
                return true;
            }
        }
        return false;
    }

    /** A line column next to this one, close enough above or below to be what the entity pushed against. */
    private static boolean touches(AshColumns cols, int bx, int bz, double y) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && cols.lineAround(bx + dx, bz + dz, y, 2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void forget(Entity entity) {
        if (!TRACKS.isEmpty()) {
            TRACKS.remove(entity.getUUID());
        }
    }

    private static void putBack(ServerLevel level, LivingEntity entity, Vec3 to) {
        Vec3 motion = entity.getDeltaMovement();
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(to.x, to.y, to.z);
        }
        // teleportTo only asks a player's client to move; the position on the server is set here for every entity
        entity.moveTo(to.x, to.y, to.z, entity.getYRot(), entity.getXRot());
        entity.setDeltaMovement(0, Math.min(motion.y, 0), 0);
        entity.hurtMarked = true;
        hint(level, entity, to);
    }

    private static void hint(ServerLevel level, LivingEntity entity, Vec3 at) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        long now = level.getGameTime();
        Long last = HINTED.get(player.getUUID());
        if (last != null && now >= last && now - last < HINT_EVERY) {
            return;
        }
        HINTED.put(player.getUUID(), now);
        sent++;
        if (player.connection != null && player.connection.getConnection().isConnected() && player.connection.hasChannel(AshHintPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new AshHintPayload(at.x, at.y, at.z));
        }
    }

    /** For tests: how many hints the server decided to send (to a player with or without the channel). */
    @VisibleForTesting
    public static int hintsSent() {
        return sent;
    }

    /** Whether a teleport of {@code entity} to the given point crosses the barrier or ends on a line. */
    @VisibleForTesting
    public static boolean crosses(LivingEntity entity, double tx, double ty, double tz) {
        if (!(entity.level() instanceof ServerLevel level) || CELLS.get() == 0 || !blocked(entity)) {
            return false;
        }
        AshColumns cols = LEVELS.get(level);
        if (cols == null) {
            return false;
        }
        synchronized (cols) {
            int to = cols.region((int) Math.floor(tx), (int) Math.floor(tz));
            if (to == AshColumns.ON_LINE_REGION) {
                return true;
            }
            Track t = TRACKS.get(entity.getUUID());
            int from = t != null && t.version == cols.version() && t.region != NONE ? t.region : cols.region(entity.getBlockX(), entity.getBlockZ());
            return from != AshColumns.ON_LINE_REGION && from != to;
        }
    }

    /**
     * Whether a teleport of {@code entity} to {@code to} in {@code destination} (another mod's, a Waystones warp: it may change level) crosses a ring for it:
     * in the same level as {@link #crosses}; between levels, leaving a closed ring and arriving inside one or on a line both count.
     */
    public static boolean crossesToLevel(LivingEntity entity, ServerLevel destination, Vec3 to) {
        if (!(entity.level() instanceof ServerLevel level) || CELLS.get() == 0 || !blocked(entity)) {
            return false;
        }
        if (level == destination) {
            return crosses(entity, to.x, to.y, to.z);
        }
        AshColumns here = LEVELS.get(level);
        AshColumns there = LEVELS.get(destination);
        boolean leaving = here != null && here.insideAnyRing(entity.getBlockX(), entity.getBlockZ());
        boolean arriving = there != null && there.region((int) Math.floor(to.x), (int) Math.floor(to.z)) != AshColumns.OPEN_REGION;
        return leaving || arriving;
    }

    private static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide
                && crosses(entity, event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            if (entity instanceof ServerPlayer player) {
                hint((ServerLevel) player.level(), player, player.position());
            }
        }
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar(AshHintPayload.PROTOCOL).optional().playToClient(AshHintPayload.TYPE,
                AshHintPayload.STREAM_CODEC, FMLEnvironment.dist == Dist.CLIENT
                        ? (payload, ctx) -> ctx.enqueueWork(() -> AshHintClient.show(payload.x(), payload.y(), payload.z())) : (payload, ctx) -> { }));
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof LivingEntity living && !living.level().isClientSide) {
                checkNow(living);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.EnderPearl e) -> onTeleport(e));
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.ChorusFruit e) -> onTeleport(e));
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.EnderEntity e) -> onTeleport(e));
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e) -> {
            TRACKS.remove(e.getEntity().getUUID());
            HINTED.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            TRACKS.clear();
            HINTED.clear();
            LEVELS.clear();
            CELLS.set(0);
        });
    }
}
