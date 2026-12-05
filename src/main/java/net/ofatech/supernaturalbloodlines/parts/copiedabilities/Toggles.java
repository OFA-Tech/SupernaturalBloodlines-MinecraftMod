package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityDef;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityRules;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;

/**
 * Abilities that stay on until pressed again (today only the flame aura). In memory only: a toggle never survives a restart, a death, a logout, the end of
 * the form or being put out of action, so a lost key release or a crash cannot leave one running. While on, each second pays the ability's cost and does its work.
 */
final class Toggles {
    static final double AURA_RADIUS = 3.5;
    private static final Map<UUID, Set<String>> ON = new ConcurrentHashMap<>();

    private Toggles() {
    }

    static boolean on(ServerPlayer p, String kind) {
        Set<String> kinds = ON.get(p.getUUID());
        return kinds != null && kinds.contains(kind);
    }

    static void start(ServerPlayer p, String kind) {
        ON.computeIfAbsent(p.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(kind);
    }

    static void stop(ServerPlayer p, String kind) {
        ON.computeIfPresent(p.getUUID(), (k, kinds) -> {
            kinds.remove(kind);
            return kinds.isEmpty() ? null : kinds;
        });
    }

    static void stopAll(ServerPlayer p) {
        ON.remove(p.getUUID());
    }

    static void stopAll(UUID id) {
        ON.remove(id);
    }

    /** Ends every toggle whose ability the player no longer holds. */
    static void endUnheld(ServerPlayer p) {
        Set<String> kinds = ON.get(p.getUUID());
        if (kinds == null) {
            return;
        }
        for (String kind : List.copyOf(kinds)) {
            if (!p.getData(CopiedSaved.VIEW).has(kind)) {
                stop(p, kind);
            }
        }
    }

    /** Once a second: pay and work, or end when the player cannot pay. */
    static void tickSecond(ServerPlayer p) {
        Set<String> kinds = ON.get(p.getUUID());
        if (kinds == null) {
            return;
        }
        endUnheld(p);
        for (String kind : List.copyOf(kinds)) {
            AbilityDef def = CopiedService.defOf(p, kind).orElse(null);
            if (def == null) {
                stop(p, kind);
                continue;
            }
            double cost = AbilityRules.cost(def.cost(), CopiedConfig.costFactor());
            if (Cost.have(p) < cost) {
                stop(p, kind);
                p.displayClientMessage(Component.translatable("supernaturalbloodlines.copied.ended." + kind), true);
                continue;
            }
            Cost.take(p, cost);
            work(p, kind, def);
        }
    }

    private static void work(ServerPlayer p, String kind, AbilityDef def) {
        if (kind.equals("flame_aura")) {
            AABB box = p.getBoundingBox().inflate(AURA_RADIUS);
            for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box, x -> !(x instanceof net.minecraft.world.entity.player.Player) && Targets.fair(p, x))) {
                e.setRemainingFireTicks(60);
                e.hurt(p.damageSources().indirectMagic(p, p), (float) def.power());
            }
            if (p.level() instanceof net.minecraft.server.level.ServerLevel level) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 12, AURA_RADIUS / 2, 0.1, AURA_RADIUS / 2, 0.01);
            }
        }
    }
}
