package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.moon.MoonCalendar;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue.Spell;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.shared.spell.SpellTargets;

/**
 * R786: what each spell does. One method per spell, all through {@link Cast}: the caster, the spell, the tier's power and area, and the creature the crosshair was
 * on (null when none). A result of {@code OK} means the spell happened and costs; anything else costs nothing. Every blow is a magic hit by the caster
 * ({@code indirectMagic}), so claims, duels and PvP settings answer it, and {@link SpellTargets#fair} asks them first for the spells that do not hurt.
 */
public final class SpellEffects {
    public enum Result { OK, NO_TARGET, RESISTED, REFUSED }

    public record Cast(ServerPlayer p, Spell spell, int tier, double power, double area, LivingEntity target) {
        ServerLevel level() {
            return p.serverLevel();
        }
    }

    /** Reach (blocks) of the crosshair for the spells that name a creature; the HUD asks for this much. */
    public static double reach(String key) {
        return switch (key) {
            case "motus" -> 20;
            case "healing" -> 8;
            case "ah_sha_lana" -> 16;
            case "phasmatos_somnus" -> 12;
            case "stone_cannon" -> 32;
            case "quagmire" -> 20;
            case "lightning" -> 24;
            case "vados" -> 24;
            case "pain_infliction" -> 16;
            case "desiccation" -> 12;
            default -> 0;
        };
    }

    private SpellEffects() {
    }

    public static Result run(Cast c) {
        return switch (c.spell().key()) {
            case "incendia" -> incendia(c);
            case "motus" -> motus(c);
            case "scutum" -> scutum(c);
            case "healing" -> healing(c);
            case "ah_sha_lana" -> ahShaLana(c);
            case "phasmatos_somnus" -> somnus(c);
            case "fluctus_inpulsa" -> fluctus(c);
            case "bulla" -> bulla(c);
            case "stone_cannon" -> stoneCannon(c);
            case "quagmire" -> quagmire(c);
            case "deep_mist" -> deepMist(c);
            case "lightning" -> lightning(c);
            case "vados" -> vados(c);
            case "phasmatos_tribum" -> tribum(c);
            case "pain_infliction" -> pain(c);
            case "ostende_mihi" -> ostende(c);
            case "revelio_lunaris" -> revelio(c);
            case "desiccation" -> desiccation(c);
            default -> Result.REFUSED;
        };
    }

    // ---- helpers ----

    private static DamageSource magic(ServerPlayer p) {
        return p.damageSources().indirectMagic(p, p);
    }

    private static boolean hurt(ServerPlayer p, LivingEntity target, double amount) {
        return target.hurt(magic(p), (float) amount);
    }

    /** The creature a one-target offensive spell is cast on, or why it cannot be. */
    private static Result checkTarget(Cast c) {
        LivingEntity t = c.target();
        if (t == null || t.level() != c.p().level() || t.distanceTo(c.p()) > reach(c.spell().key()) + 1.0) {
            return Result.NO_TARGET;
        }
        if (SpellTargets.resists(t)) {
            return Result.RESISTED;
        }
        return SpellTargets.fair(c.p(), t) ? Result.OK : Result.REFUSED;
    }

    /** Creatures within {@code radius} of {@code center} (not the caster) that the spell may touch; {@code resisted[0]} says one was left out for resisting. */
    private static List<LivingEntity> around(Cast c, Vec3 center, double radius, Predicate<LivingEntity> also, boolean[] resisted) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : c.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius))) {
            if (e == c.p() || e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(center) > radius || !also.test(e)) {
                continue;
            }
            if (SpellTargets.resists(e)) {
                resisted[0] = true;
            } else if (SpellTargets.fair(c.p(), e)) {
                out.add(e);
            }
        }
        return out;
    }

    private static Result of(boolean any, boolean[] resisted) {
        return any ? Result.OK : resisted[0] ? Result.RESISTED : Result.NO_TARGET;
    }

    private static Vec3 pointOf(Cast c) {
        if (c.target() != null && c.target().level() == c.p().level() && c.target().distanceTo(c.p()) <= reach(c.spell().key()) + 1.0) {
            return c.target().position();
        }
        HitResult hit = c.p().pick(reach(c.spell().key()), 1.0F, false);
        return hit.getLocation();
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    // ---- the show set ----

    private static Result incendia(Cast c) {
        Vec3 look = c.p().getLookAngle();
        Vec3 eye = c.p().getEyePosition();
        double range = 7.0 * c.area();
        boolean[] resisted = new boolean[1];
        boolean any = false;
        for (LivingEntity e : around(c, eye.add(look.scale(range / 2)), range, x -> {
            Vec3 to = x.position().add(0, x.getBbHeight() / 2, 0).subtract(eye);
            return to.length() <= range && to.normalize().dot(look) >= 0.85;
        }, resisted)) {
            e.igniteForSeconds((float) (3 * c.power()));
            hurt(c.p(), e, 2 * c.power());
            any = true;
        }
        if (any || !resisted[0]) {
            for (int i = 1; i <= 6; i++) {
                Vec3 at = eye.add(look.scale(i * range / 6));
                c.level().sendParticles(ParticleTypes.FLAME, at.x, at.y - 0.2, at.z, 4, 0.2 * i / 3, 0.2 * i / 3, 0.2 * i / 3, 0.01);
            }
            c.level().playSound(null, c.p().blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        return of(any, resisted);
    }

    private static Result motus(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        Vec3 push = c.p().getLookAngle().scale(1.4 * c.power()).add(0, 0.4, 0);
        t.setDeltaMovement(push);
        t.hurtMarked = true;
        t.hasImpulse = true;
        c.level().sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.5, t.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
        c.level().playSound(null, t.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.8f, 1.4f);
        return Result.OK;
    }

    private static Result scutum(Cast c) {
        SpellZones.shield(c.p(), ticks(4 * c.power()));
        c.level().sendParticles(ParticleTypes.ENCHANT, c.p().getX(), c.p().getY() + 1.0, c.p().getZ(), 30, 0.6, 0.8, 0.6, 0.5);
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.5f, 1.6f);
        return Result.OK;
    }

    private static Result healing(Cast c) {
        LivingEntity t = c.target() != null && c.target() != c.p() && c.target().level() == c.p().level() && c.target().isAlive()
                && c.target().distanceTo(c.p()) <= reach("healing") + 1.0 ? c.target() : c.p();
        if (t.getHealth() >= t.getMaxHealth() && !t.hasEffect(MobEffects.POISON)) {
            return Result.NO_TARGET;
        }
        t.heal((float) (6 * c.power()));
        t.removeEffect(MobEffects.POISON);
        c.level().sendParticles(ParticleTypes.HEART, t.getX(), t.getY() + t.getBbHeight() + 0.2, t.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
        c.level().playSound(null, t.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
        return Result.OK;
    }

    private static Result ahShaLana(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks(4 * c.power()), 2));
        t.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks(5 * c.power()), 0));
        if (Supernatural.isPrey(t)) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks(3 * c.power()), 6));
            t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks(3 * c.power()), 2));
        }
        c.level().sendParticles(ParticleTypes.SOUL, t.getX(), t.getY() + 1.0, t.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        c.level().playSound(null, t.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.6f, 1.5f);
        return Result.OK;
    }

    private static Result somnus(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        SpellZones.sleep(c.target(), ticks(5 * c.power()));
        c.level().sendParticles(ParticleTypes.NOTE, c.target().getX(), c.target().getY() + c.target().getBbHeight() + 0.3, c.target().getZ(), 5, 0.2, 0.1, 0.2, 0.5);
        c.level().playSound(null, c.target().blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.6f);
        return Result.OK;
    }

    private static Result fluctus(Cast c) {
        Vec3 center = c.p().position().add(0, c.p().getBbHeight() / 2, 0);
        boolean[] resisted = new boolean[1];
        boolean any = false;
        for (LivingEntity e : around(c, center, 5.0 * c.area(), x -> true, resisted)) {
            Vec3 away = e.position().subtract(c.p().position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4 ? c.p().getLookAngle().multiply(1, 0, 1) : away.normalize();
            hurt(c.p(), e, 3 * c.power());
            e.setDeltaMovement(away.scale(1.2 * c.power()).add(0, 0.3, 0));
            e.hurtMarked = true;
            any = true;
        }
        c.level().sendParticles(ParticleTypes.EXPLOSION, center.x, c.p().getY() + 0.3, center.z, 6, 2.0 * c.area(), 0.1, 2.0 * c.area(), 0.0);
        c.level().sendParticles(ParticleTypes.CLOUD, center.x, c.p().getY() + 0.3, center.z, 30, 2.0 * c.area(), 0.1, 2.0 * c.area(), 0.1);
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.5f, 1.6f);
        return of(any, resisted);
    }

    private static Result bulla(Cast c) {
        SpellZones.zone(SpellZones.Kind.DOME, c.p(), c.p().position().add(0, 0.5, 0), 3.0 * c.area(), ticks(5 * c.power()));
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.8f);
        return Result.OK;
    }

    // ---- the Mushoku set ----

    private static Result stoneCannon(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        Vec3 from = c.p().getEyePosition();
        Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0);
        int steps = (int) Math.max(1, from.distanceTo(to));
        for (int i = 1; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            c.level().sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        // indirect magic ignores armour (the vanilla damage tag), which is what the spell is for
        hurt(c.p(), t, 8 * c.power());
        c.level().playSound(null, t.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.0f, 0.7f);
        return Result.OK;
    }

    private static Result quagmire(Cast c) {
        Vec3 point = pointOf(c);
        SpellZones.zone(SpellZones.Kind.MUD, c.p(), point, 4.0 * c.area(), ticks(6 * c.power()));
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1.0f, 0.6f);
        return Result.OK;
    }

    private static Result deepMist(Cast c) {
        SpellZones.zone(SpellZones.Kind.MIST, c.p(), c.p().position().add(0, 0.5, 0), 5.0 * c.area(), ticks(12 * c.power()));
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.0f, 0.5f);
        return Result.OK;
    }

    private static Result lightning(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(c.level());
        if (bolt != null) {
            bolt.moveTo(t.getX(), t.getY(), t.getZ());
            bolt.setVisualOnly(true);
            c.level().addFreshEntity(bolt);
        }
        hurt(c.p(), t, 6 * c.power());
        int ticks = ticks(2 * c.power());
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6));
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1));
        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 3));
        return Result.OK;
    }

    // ---- the second set (R879 to R882) ----

    /** R879: a dome of 5 blocks for 30 seconds that holds what mountain ash holds, bosses too; witches and humans pass. */
    private static Result tribum(Cast c) {
        SpellZones.zone(SpellZones.Kind.TRIBUM, c.p(), c.p().position().add(0, 0.5, 0), 5.0 * c.area(), ticks(30 * c.power()));
        c.level().playSound(null, c.p().blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 0.7f);
        return Result.OK;
    }

    /** R880: three pulses of 1.5 a second apart (3 on a supernatural target), a stun for the three seconds; the PvP and claim rules answer each pulse. */
    private static Result pain(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        double damage = 1.5 * c.power() * (Supernatural.is(t) ? 2.0 : 1.0);
        SpellZones.pain(c.p(), t, damage, ticks(3 * c.power()));
        c.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
        c.level().playSound(null, t.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.5f, 1.8f);
        return Result.OK;
    }

    /** R881: outlines the witch kinds within 24 blocks to the caster alone for 10 seconds; nobody who is cloaked, masked or invisible. */
    private static Result ostende(Cast c) {
        return SpellZones.startSensing(c.p(), ticks(10 * c.power())).isEmpty() ? Result.NO_TARGET : Result.OK;
    }

    /** R882: the phase of the moon and the days to the full moon, to the caster. */
    private static Result revelio(Cast c) {
        if (c.level().dimensionType().hasFixedTime()) {
            return Result.NO_TARGET;
        }
        int phase = c.level().getMoonPhase();
        int days = MoonCalendar.daysToFull(phase);
        c.p().displayClientMessage(days == 0 ? Component.translatable("supernaturalbloodlines.witch.revelio.full")
                : Component.translatable("supernaturalbloodlines.witch.revelio", Component.translatable("supernaturalbloodlines.hub.moon.phase." + phase), days), false);
        return Result.OK;
    }

    /** R876: the Ancient magic spell. A vampire (never an Original) is withered for 20 seconds: weak, slow and its hands heavy. */
    private static Result desiccation(Cast c) {
        Result r = checkTarget(c);
        if (r != Result.OK) {
            return r;
        }
        LivingEntity t = c.target();
        if (t instanceof net.minecraft.world.entity.player.Player p) {
            Species s = BloodlineAccess.get(p).species();
            if (s == Species.ORIGINAL || s == Species.ORIGINAL_HYBRID) {
                return Result.RESISTED;
            }
        }
        if (!Supernatural.isVampiric(t)) {
            return Result.NO_TARGET;
        }
        int ticks = ticks(20 * c.power());
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 2));
        c.level().sendParticles(ParticleTypes.ASH, t.getX(), t.getY() + 1.0, t.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
        c.level().playSound(null, t.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.4f, 1.9f);
        return Result.OK;
    }

    // ---- the ultimate ----

    private static Result vados(Cast c) {
        Vec3 point = pointOf(c);
        double radius = 3.0 * c.area();
        boolean[] resisted = new boolean[1];
        for (LivingEntity e : around(c, point, radius, x -> true, resisted)) {
            double d = e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(point);
            double damage = 14 * c.power() * (1.0 - d / radius);
            if (damage > 0.5) {
                hurt(c.p(), e, damage);
            }
        }
        c.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y + 0.5, point.z, 1, 0, 0, 0, 0);
        c.level().playSound(null, net.minecraft.core.BlockPos.containing(point), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 0.9f);
        if (SupernaturalConfig.witchVadosBlocks()) {
            c.level().explode(c.p(), point.x, point.y, point.z, 2.0f, Level.ExplosionInteraction.TNT);
        }
        return Result.OK;
    }
}
