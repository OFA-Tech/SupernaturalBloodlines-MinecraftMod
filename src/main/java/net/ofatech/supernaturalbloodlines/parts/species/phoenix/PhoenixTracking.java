package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.core.network.GlowPayload;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;

/**
 * What the marker feels (R821): every 40 ticks the marked creatures that are not hidden by paste, in the marker's dimension and in range, glow for
 * the marker (the prey sense's own channel), within 48 blocks, or 128 holding the sword; holding the sword, an action bar line names the nearest one
 * with its distance and way. The scar effect of every loaded marked creature is kept in step (it comes back if milk or a cure took it).
 */
public final class PhoenixTracking {
    public static final String NEAREST = "supernaturalbloodlines.phoenix.nearest";
    static final int INTERVAL = 40;

    private PhoenixTracking() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % INTERVAL == 0) {
                tick(e.getServer());
            }
        });
    }

    /** One pass. Public for tests. */
    public static void tick(MinecraftServer server) {
        PhoenixData data = PhoenixData.get(server);
        if (!data.hasMarks()) {
            return;
        }
        long now = PhoenixSword.now(server);
        for (UUID id : data.markedIds()) {
            LivingEntity target = PhoenixSword.find(server, id);
            if (target != null) {
                PhoenixSword.applyScar(target, data, now);
            }
        }
        if (!SpeciesConfig.phoenixSword()) {
            return;
        }
        for (ServerPlayer marker : HunterEvents.online(server)) {
            List<UUID> mine = data.targetsOf(marker.getUUID());
            if (mine.isEmpty()) {
                continue;
            }
            boolean sword = PhoenixSword.holdsSword(marker) || marker.getOffhandItem().is(PhoenixRegistries.PHOENIX_SWORD.get());
            double range = sword ? PhoenixRules.SWORD_SENSE_RANGE : PhoenixRules.SENSE_RANGE;
            List<Integer> glow = new ArrayList<>();
            LivingEntity nearest = null;
            double best = Double.MAX_VALUE;
            for (UUID id : mine) {
                if (data.hiddenNow(id, now)) {
                    continue;
                }
                LivingEntity target = PhoenixSword.find(server, id);
                if (target == null || target.level() != marker.level()) {
                    continue;
                }
                double d = target.distanceToSqr(marker);
                if (d <= range * range) {
                    glow.add(target.getId());
                    if (d < best) {
                        best = d;
                        nearest = target;
                    }
                }
            }
            if (!glow.isEmpty()) {
                GlowPayload.send(marker, glow);
                if (sword) {
                    marker.displayClientMessage(Component.translatable(NEAREST, nearest.getDisplayName(), (int) Math.round(Math.sqrt(best)),
                            Component.translatable("supernaturalbloodlines.phoenix.way." + way(marker.position(), nearest.position()))), true);
                }
            }
        }
    }

    /** The compass way from {@code from} to {@code to}: in Minecraft south is +Z and east is +X. */
    public static String way(Vec3 from, Vec3 to) {
        double angle = Math.atan2(to.x - from.x, to.z - from.z); // 0 south, +pi/2 east, pi north, -pi/2 west
        int octant = (int) Math.round(angle / (Math.PI / 4));
        return switch (Math.floorMod(octant, 8)) {
            case 0 -> "south";
            case 1 -> "south_east";
            case 2 -> "east";
            case 3 -> "north_east";
            case 4 -> "north";
            case 5 -> "north_west";
            case 6 -> "west";
            default -> "south_west";
        };
    }
}
