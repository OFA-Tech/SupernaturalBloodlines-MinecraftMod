package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import io.github.manasmods.tensura.entity.projectile.MonsterSpitProjectile;
import io.github.manasmods.tensura.entity.projectile.magic.FireBoltProjectile;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityDef;
import net.ofatech.supernaturalbloodlines.parts.mimicry.Acquisition;
import org.jetbrains.annotations.Nullable;

/** What each of the ten kinds does, once the rules (cost, cooldown, form) said yes. Each returns false when it found nothing to work on, so nothing is charged. */
final class Kinds {
    /** How far a touch reaches. */
    static final double REACH = 4.5;
    static final double WEB_RANGE = 16.0;
    static final double COERCION_RADIUS = 8.0;
    /** Damage of a fire bolt at power 1. */
    static final float FIRE_BOLT_DAMAGE = 6.0F;
    static final int ARMOR_WEAR = 8;
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private Kinds() {
    }

    static double reach(String kind) {
        return kind.equals("web_shot") ? WEB_RANGE : REACH;
    }

    /** The creature an aimed kind works on: the one the HUD named if it is fair and near enough, else the one in sight. */
    static Optional<LivingEntity> target(ServerPlayer p, String kind, @Nullable LivingEntity given) {
        double range = reach(kind);
        if (given != null && Targets.fair(p, given) && p.distanceTo(given) <= range) {
            return Optional.of(given);
        }
        return Acquisition.lookedAt(p, range).filter(t -> Targets.fair(p, t));
    }

    static boolean run(ServerPlayer p, AbilityDef d, @Nullable LivingEntity given) {
        return switch (d.kind()) {
            case "fire_bolt" -> fireBolt(p, d);
            case "spit" -> spit(p);
            case "web_shot" -> target(p, d.kind(), given).map(t -> webShot(p, t, d)).orElse(false);
            case "venom_sting" -> target(p, d.kind(), given).map(t -> venomSting(p, t, d)).orElse(false);
            case "acid_touch" -> target(p, d.kind(), given).map(t -> acidTouch(p, t, d)).orElse(false);
            case "coercion" -> coercion(p, d);
            case "flap" -> flap(p, d);
            case "leap" -> leap(p, d);
            case "blink" -> blink(p, d);
            case "flame_aura" -> flameAura(p);
            default -> false;
        };
    }

    private static void burst(ServerPlayer p, Vec3 at, ParticleOptions type, int count) {
        if (p.level() instanceof ServerLevel level) {
            level.sendParticles(type, at.x, at.y, at.z, count, 0.3, 0.3, 0.3, 0.02);
        }
    }

    private static boolean fireBolt(ServerPlayer p, AbilityDef d) {
        FireBoltProjectile bolt = new FireBoltProjectile(p.level(), p);
        bolt.setDamage((float) (FIRE_BOLT_DAMAGE * d.power()));
        bolt.setPosAndShoot(p);
        return p.level().addFreshEntity(bolt);
    }

    private static boolean spit(ServerPlayer p) {
        MonsterSpitProjectile spit = new MonsterSpitProjectile(p.level(), p);
        Vec3 look = p.getLookAngle();
        spit.setPos(p.getEyePosition().add(look.scale(0.6)));
        spit.shoot(look.x, look.y, look.z, 1.4F, 1.0F);
        return p.level().addFreshEntity(spit);
    }

    private static boolean webShot(ServerPlayer p, LivingEntity t, AbilityDef d) {
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (d.power() * 20), 2), p);
        burst(p, t.position().add(0, t.getBbHeight() / 2, 0), ParticleTypes.CLOUD, 12);
        return true;
    }

    private static boolean venomSting(ServerPlayer p, LivingEntity t, AbilityDef d) {
        t.addEffect(new MobEffectInstance(MobEffects.POISON, (int) (d.power() * 20), 1), p);
        t.hurt(p.damageSources().playerAttack(p), 2.0F);
        burst(p, t.position().add(0, t.getBbHeight() / 2, 0), ParticleTypes.ITEM_SLIME, 8);
        return true;
    }

    private static boolean acidTouch(ServerPlayer p, LivingEntity t, AbilityDef d) {
        t.hurt(p.damageSources().indirectMagic(p, p), (float) d.power());
        for (EquipmentSlot slot : ARMOR) {
            ItemStack worn = t.getItemBySlot(slot);
            if (!worn.isEmpty() && worn.isDamageableItem()) {
                worn.hurtAndBreak(ARMOR_WEAR, t, slot);
            }
        }
        burst(p, t.position().add(0, t.getBbHeight() / 2, 0), ParticleTypes.ITEM_SLIME, 12);
        return true;
    }

    private static boolean coercion(ServerPlayer p, AbilityDef d) {
        AABB box = p.getBoundingBox().inflate(COERCION_RADIUS);
        int ticks = (int) (d.power() * 20);
        int hit = 0;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box,
                x -> !(x instanceof net.minecraft.world.entity.player.Player) && !x.getType().is(Tags.EntityTypes.BOSSES) && Targets.fair(p, x))) {
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0), p);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1), p);
            if (e instanceof Mob mob) {
                mob.setTarget(null);
            }
            hit++;
        }
        burst(p, p.position().add(0, 1, 0), ParticleTypes.SMOKE, 24);
        return hit > 0;
    }

    private static boolean flap(ServerPlayer p, AbilityDef d) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(p.getDeltaMovement().add(look.x * 0.5 * d.power(), 0.8 * d.power(), look.z * 0.5 * d.power()));
        p.fallDistance = 0.0F;
        p.hurtMarked = true;
        burst(p, p.position(), ParticleTypes.CLOUD, 6);
        return true;
    }

    private static boolean leap(ServerPlayer p, AbilityDef d) {
        Vec3 flat = new Vec3(p.getLookAngle().x, 0.0, p.getLookAngle().z);
        flat = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
        p.setDeltaMovement(flat.x * 1.2 * d.power(), 0.5, flat.z * 1.2 * d.power());
        p.hurtMarked = true;
        return true;
    }

    /** To the farthest free two-block space along the look vector, at most {@code power} blocks; false when there is none a block away. */
    private static boolean blink(ServerPlayer p, AbilityDef d) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double range = d.power();
        HitResult hit = p.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double reach = hit.getType() == HitResult.Type.MISS ? range : eye.distanceTo(hit.getLocation());
        for (double dist = reach; dist >= 1.0; dist -= 0.5) {
            Vec3 feet = eye.add(look.scale(dist)).subtract(0, p.getEyeHeight(), 0);
            if (p.level().noCollision(p, p.getBoundingBox().move(feet.subtract(p.position())))) {
                burst(p, p.position().add(0, 1, 0), ParticleTypes.PORTAL, 20);
                if (p instanceof FakePlayer || p.connection == null) {
                    p.setPos(feet);
                } else {
                    p.connection.teleport(feet.x, feet.y, feet.z, p.getYRot(), p.getXRot());
                }
                p.fallDistance = 0.0F;
                burst(p, feet.add(0, 1, 0), ParticleTypes.PORTAL, 20);
                return true;
            }
        }
        return false;
    }

    private static boolean flameAura(ServerPlayer p) {
        Toggles.start(p, "flame_aura");
        return true;
    }
}
