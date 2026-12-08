package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.boss.CloakAccess;
import net.ofatech.supernaturalbloodlines.shared.spell.SpellTargets;

/**
 * The spells that last: Scutum's shield, Somnus's sleepers, and the three zones (Bulla's dome, Quagmire's mud, Deep Mist's fog). One tick listener runs all of them;
 * nothing here is saved, and a sleeper's mob is put right when it next joins a level (tag {@link #ASLEEP}).
 */
public final class SpellZones {
    public static final String ASLEEP = "supernaturalbloodlines_asleep";
    private static boolean installed;

    /** TRIBUM (R879) is a dome that holds only what mountain ash holds ({@link Supernatural#isAshBound}: the supernatural kinds and the bosses); everyone else passes. */
    public enum Kind { DOME, MUD, MIST, TRIBUM }

    /** Pain infliction (R880): pulses left, and when the next one is due. */
    private record Pain(LivingEntity target, ServerPlayer owner, int pulsesLeft, long nextAt, double damage) {
    }

    /** Ostende mihi maleficas (R881): who is sensing, and until when. */
    private record Sense(ServerPlayer owner, long until) {
    }

    public static final int PAIN_PULSES = 3;
    public static final double SENSE_RANGE = 24.0;
    private static final Map<UUID, Pain> PAINS = new ConcurrentHashMap<>();
    private static final Map<UUID, Sense> SENSES = new ConcurrentHashMap<>();
    private static volatile Integer painSpacing;

    private record Zone(Kind kind, ResourceKey<Level> dimension, Vec3 center, double radius, long start, long until, UUID owner, ServerPlayer ownerRef, Set<UUID> inside) {
    }

    private record Sleeper(LivingEntity entity, long until, boolean hadNoAi) {
    }

    private static final List<Zone> ZONES = new ArrayList<>();
    private static final Map<UUID, Long> SHIELDS = new ConcurrentHashMap<>();
    private static final Map<UUID, Sleeper> SLEEPERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> MASKED = new ConcurrentHashMap<>();

    private SpellZones() {
    }

    public static void register() {
        if (installed) {
            return;
        }
        installed = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ProjectileImpactEvent e) -> {
            if (e.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer p && shielded(p)) {
                e.setCanceled(true);
                e.getProjectile().setDeltaMovement(e.getProjectile().getDeltaMovement().scale(-0.4));
                e.getProjectile().hurtMarked = true;
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && shielded(p) && e.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> wake(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m && m.getTags().contains(ASLEEP) && !SLEEPERS.containsKey(m.getUUID())) {
                m.setNoAi(false);
                m.removeTag(ASLEEP);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity() != null && masked(p) && e.getEntity().distanceToSqr(p) > 9.0) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            SHIELDS.remove(e.getEntity().getUUID());
            wake(e.getEntity());
        });
    }

    // ---- Scutum ----

    public static void shield(ServerPlayer p, int ticks) {
        SHIELDS.put(p.getUUID(), p.level().getGameTime() + ticks);
    }

    public static boolean shielded(Player p) {
        Long until = SHIELDS.get(p.getUUID());
        return until != null && until > p.level().getGameTime();
    }

    // ---- Phasmatos Somnus ----

    public static void sleep(LivingEntity target, int ticks) {
        long until = target.level().getGameTime() + ticks;
        if (target instanceof Mob mob) {
            SLEEPERS.put(mob.getUUID(), new Sleeper(mob, until, mob.isNoAi()));
            mob.setNoAi(true);
            mob.addTag(ASLEEP);
        } else {
            SLEEPERS.put(target.getUUID(), new Sleeper(target, until, false));
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false, false));
        }
    }

    public static boolean asleep(LivingEntity e) {
        return SLEEPERS.containsKey(e.getUUID());
    }

    /** Ends a sleep (a blow, the time, a logout): a mob gets its AI back, a player loses the blindness and the slowness. */
    public static void wake(LivingEntity e) {
        Sleeper s = SLEEPERS.remove(e.getUUID());
        if (s == null) {
            return;
        }
        if (e instanceof Mob mob) {
            mob.setNoAi(s.hadNoAi());
            mob.removeTag(ASLEEP);
        } else {
            e.removeEffect(MobEffects.BLINDNESS);
            e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
    }

    // ---- zones ----

    public static void zone(Kind kind, ServerPlayer owner, Vec3 center, double radius, int ticks) {
        Set<UUID> inside = new HashSet<>();
        if (kind == Kind.DOME || kind == Kind.TRIBUM) {
            for (LivingEntity e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 1))) {
                if (middle(e).distanceTo(center) < radius) {
                    inside.add(e.getUUID());
                }
            }
        }
        synchronized (ZONES) {
            long now = owner.level().getGameTime();
            ZONES.add(new Zone(kind, owner.level().dimension(), center, radius, now, now + ticks, owner.getUUID(), owner, inside));
        }
    }

    /** For tests: the number of zones standing. */
    public static int zones() {
        synchronized (ZONES) {
            return ZONES.size();
        }
    }

    /** For tests: the longest span, in ticks, of the zones standing. */
    public static long longestZoneTicks() {
        synchronized (ZONES) {
            return ZONES.stream().mapToLong(z -> z.until() - z.start()).max().orElse(0L);
        }
    }

    // ---- Pain infliction ----

    /**
     * R880: {@link #PAIN_PULSES} pulses of {@code damage} a second apart (the first now), each a magic blow by the caster, so claims and PvP answer every one; the target is stunned
     * for the three seconds. A later pulse that the rules no longer allow ends it.
     */
    public static void pain(ServerPlayer owner, LivingEntity target, double damage, int stunTicks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stunTicks, 6));
        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, stunTicks, 3));
        long now = owner.level().getGameTime();
        PAINS.put(target.getUUID(), new Pain(target, owner, PAIN_PULSES, now, damage));
        pulse(target.getUUID(), now);
    }

    private static int spacing() {
        Integer pinned = painSpacing;
        return pinned != null ? pinned : 20;
    }

    /** For tests: the ticks between two pulses; null for the real second. */
    public static void overridePainSpacing(Integer ticks) {
        painSpacing = ticks;
    }

    private static void pulse(UUID id, long now) {
        Pain p = PAINS.get(id);
        if (p == null) {
            return;
        }
        LivingEntity t = p.target();
        if (!t.isAlive() || t.isRemoved() || !p.owner().isAlive() || !SpellTargets.fair(p.owner(), t)) {
            PAINS.remove(id);
            return;
        }
        t.hurt(p.owner().damageSources().indirectMagic(p.owner(), p.owner()), (float) p.damage());
        if (p.pulsesLeft() <= 1) {
            PAINS.remove(id);
        } else {
            PAINS.put(id, new Pain(t, p.owner(), p.pulsesLeft() - 1, now + spacing(), p.damage()));
        }
    }

    // ---- Ostende mihi maleficas ----

    /** Who may be shown to a sensing witch: another witch kind in range and in view; never a cloaked, masked, invisible, creative or spectating one (R881). */
    static boolean sensible(ServerPlayer owner, Player e) {
        return e != owner && e.isAlive() && !e.isSpectator() && !e.isCreative() && !e.isInvisible() && !masked(e) && !CloakAccess.cloaked(e)
                && BloodlineAccess.get(e).species().witchType() && e.level() == owner.level() && e.distanceToSqr(owner) <= SENSE_RANGE * SENSE_RANGE;
    }

    private static Set<UUID> sensing(ServerPlayer owner) {
        Set<UUID> out = new HashSet<>();
        for (ServerPlayer e : owner.serverLevel().players()) {
            if (sensible(owner, e)) {
                out.add(e.getUUID());
            }
        }
        return out;
    }

    /** Starts sensing for {@code ticks}; the ids of who is shown now, empty when nobody (and nothing starts). */
    public static Set<UUID> startSensing(ServerPlayer owner, int ticks) {
        Set<UUID> now = sensing(owner);
        if (!now.isEmpty()) {
            SENSES.put(owner.getUUID(), new Sense(owner, owner.level().getGameTime() + ticks));
            sendSense(owner);
        }
        return now;
    }

    /** The witches this player is shown now: empty unless they are sensing. Only ever the caster's own view. */
    public static Set<UUID> sensed(Player p) {
        Sense s = SENSES.get(p.getUUID());
        return s == null || s.until() <= p.level().getGameTime() || !(p instanceof ServerPlayer sp) ? Set.of() : sensing(sp);
    }

    private static void sendSense(ServerPlayer owner) {
        List<Integer> ids = new ArrayList<>();
        for (ServerPlayer e : owner.serverLevel().players()) {
            if (sensible(owner, e)) {
                ids.add(e.getId());
            }
        }
        net.ofatech.supernaturalbloodlines.core.network.GlowPayload.send(owner, ids);
    }

    /** True while Deep Mist hides this player from the creatures that hunt from more than three blocks away. */
    public static boolean masked(Player p) {
        Long until = MASKED.get(p.getUUID());
        return until != null && until > p.level().getGameTime();
    }

    /** For tests: forget everything. */
    public static void reset() {
        synchronized (ZONES) {
            ZONES.clear();
        }
        SHIELDS.clear();
        for (Sleeper s : new ArrayList<>(SLEEPERS.values())) {
            wake(s.entity());
        }
        MASKED.clear();
        PAINS.clear();
        SENSES.clear();
    }

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() / 2.0, 0);
    }

    /** For tests: one tick of every zone and sleeper, now. */
    public static void tickForTest(net.minecraft.server.MinecraftServer server) {
        tick(server);
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        for (UUID id : new ArrayList<>(PAINS.keySet())) {
            Pain p = PAINS.get(id);
            if (p != null && p.target().level().getGameTime() >= p.nextAt()) {
                pulse(id, p.target().level().getGameTime());
            }
        }
        for (Iterator<Sense> it = SENSES.values().iterator(); it.hasNext();) {
            Sense s = it.next();
            if (!s.owner().isAlive() || s.owner().level().getGameTime() >= s.until()) {
                it.remove();
            } else if (server.getTickCount() % 20 == 0) {
                sendSense(s.owner());
            }
        }
        for (Iterator<Sleeper> it = SLEEPERS.values().iterator(); it.hasNext();) {
            Sleeper s = it.next();
            LivingEntity e = s.entity();
            if (!e.isAlive() || e.isRemoved() || e.level().getGameTime() >= s.until()) {
                wake(e);
            }
        }
        List<Zone> live;
        synchronized (ZONES) {
            ZONES.removeIf(z -> {
                ServerLevel l = server.getLevel(z.dimension());
                return l == null || l.getGameTime() >= z.until();
            });
            live = List.copyOf(ZONES);
        }
        for (Zone z : live) {
            ServerLevel level = server.getLevel(z.dimension());
            if (level != null) {
                run(level, z);
            }
        }
    }

    private static void run(ServerLevel level, Zone z) {
        long now = level.getGameTime();
        long age = now - z.start();
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(z.owner());
        if (owner == null && !z.ownerRef().isRemoved()) {
            owner = z.ownerRef();
        }
        AABB box = new AABB(z.center(), z.center()).inflate(z.radius() + 2);
        switch (z.kind()) {
            case DOME, TRIBUM -> {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                    if (z.kind() == Kind.TRIBUM && !Supernatural.isAshBound(e)) {
                        continue;
                    }
                    Vec3 d = middle(e).subtract(z.center());
                    double dist = d.length();
                    if (dist < 1.0E-4) {
                        continue;
                    }
                    boolean wasInside = z.inside().contains(e.getUUID());
                    if (wasInside && dist > z.radius() - 0.5) {
                        Vec3 back = z.center().add(d.scale((z.radius() - 0.7) / dist));
                        e.teleportTo(back.x, back.y - e.getBbHeight() / 2.0, back.z);
                        e.setDeltaMovement(d.scale(-0.2 / dist));
                        e.hurtMarked = true;
                    } else if (!wasInside && dist < z.radius() + 0.5) {
                        Vec3 out = z.center().add(d.scale((z.radius() + 0.7) / dist));
                        e.teleportTo(out.x, out.y - e.getBbHeight() / 2.0, out.z);
                        e.setDeltaMovement(d.scale(0.2 / dist));
                        e.hurtMarked = true;
                    }
                }
                if (age % 4 == 0) {
                    for (int i = 0; i < 16; i++) {
                        Vec3 r = new Vec3(level.random.nextGaussian(), Math.abs(level.random.nextGaussian()), level.random.nextGaussian()).normalize().scale(z.radius());
                        level.sendParticles(ParticleTypes.END_ROD, z.center().x + r.x, z.center().y + r.y, z.center().z + r.z, 1, 0, 0, 0, 0);
                    }
                }
            }
            case MUD -> {
                if (age % 10 == 0) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                        double dx = e.getX() - z.center().x;
                        double dz = e.getZ() - z.center().z;
                        if (dx * dx + dz * dz <= z.radius() * z.radius() && Math.abs(e.getY() - z.center().y) <= 2.5 && e != owner && inZone(owner, e)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6, false, false, false));
                        }
                    }
                    for (int i = 0; i < 12; i++) {
                        double a = level.random.nextDouble() * Math.PI * 2;
                        double r = Math.sqrt(level.random.nextDouble()) * z.radius();
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), z.center().x + Math.cos(a) * r, z.center().y + 0.2,
                                z.center().z + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0.02);
                    }
                }
            }
            case MIST -> {
                if (age % 10 == 0) {
                    List<ServerPlayer> present = new ArrayList<>(level.getEntitiesOfClass(ServerPlayer.class, box));
                    if (owner != null && owner.level() == level && !present.contains(owner)) {
                        present.add(owner);
                    }
                    for (ServerPlayer p : present) {
                        if (middle(p).distanceTo(z.center()) <= z.radius()) {
                            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
                            MASKED.put(p.getUUID(), now + 30);
                        }
                    }
                    for (int i = 0; i < 16; i++) {
                        Vec3 r = new Vec3(level.random.nextGaussian(), level.random.nextGaussian() * 0.3, level.random.nextGaussian()).normalize().scale(level.random.nextDouble() * z.radius());
                        level.sendParticles(ParticleTypes.CLOUD, z.center().x + r.x, z.center().y + 1.0 + r.y, z.center().z + r.z, 1, 0, 0, 0, 0);
                    }
                }
            }
        }
    }

    /** Mud holds anyone the caster may fight: a player only where the blow would be allowed (PvP, claims), a creature that resists magic is let through. */
    private static boolean inZone(ServerPlayer owner, LivingEntity e) {
        if (owner == null) {
            return !(e instanceof Player);
        }
        return !SpellTargets.resists(e) && SpellTargets.fair(owner, e);
    }
}
