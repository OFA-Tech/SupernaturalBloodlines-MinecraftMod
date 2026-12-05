package net.ofatech.supernaturalbloodlines.parts.mimicry;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * How a creature becomes a form. <b>Absorbed:</b> it dies of the Devoured damage of a player's mist (Predator's and Gluttony's share it).
 * <b>Analysed:</b> it is the creature under the crosshair, within range, while one of the player's analysis skills is on, or it dies of the mist while
 * that analysis covers it. Both sets are kept apart in the player's {@link MimicBook}; a form is mimicable when it is in both, in either order.
 * Tensura itself remembers neither.
 */
public final class Acquisition {
    public static final String PREDATOR = "tensura:predator";
    public static final String GLUTTONY = "tensura:gluttony";
    static final int PERIOD = 10;

    private Acquisition() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            ServerPlayer p = devouredBy(e.getSource());
            if (p != null) {
                onDevoured(p, e.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % PERIOD == 0) {
                analyseTick(p);
            }
        });
    }

    /** The player whose mist (Predator's or Gluttony's) dealt this damage, or null when it is not the Devoured damage of a player. */
    @org.jetbrains.annotations.Nullable
    public static ServerPlayer devouredBy(net.minecraft.world.damagesource.DamageSource source) {
        if (!source.is(TensuraDamageTypes.DEVOURED)) {
            return null;
        }
        Entity by = source.getEntity();
        if (by == null && source.getDirectEntity() instanceof Projectile shot) {
            by = shot.getOwner();
        }
        return by instanceof ServerPlayer p ? p : null;
    }

    /** The player owns Predator or Gluttony (by id through ManasCore, so an addon's change to the skill classes does not matter). */
    public static boolean holdsSkill(ServerPlayer p) {
        var skills = SkillAPI.getSkillsFrom(p);
        return skills.getSkill(ResourceLocation.parse(PREDATOR)).isPresent() || skills.getSkill(ResourceLocation.parse(GLUTTONY)).isPresent();
    }

    /** What this creature would be as a form: its type and variant; nothing for a player or a type in the forbidden tag. */
    public static Optional<MimicKey> keyOf(LivingEntity e) {
        if (e instanceof Player || e.getType().is(MimicTags.FORBIDDEN)) {
            return Optional.empty();
        }
        Optional<String> profession = Optional.empty();
        if (e instanceof VillagerDataHolder holder) {
            ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(holder.getVillagerData().getProfession());
            if (id != null && !id.getPath().equals("none")) {
                profession = Optional.of(id.toString());
            }
        }
        return MimicKey.parse(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + variantSuffix(MimicVariants.compose(profession, e.isBaby())));
    }

    private static String variantSuffix(String variant) {
        return variant.isEmpty() ? "" : "#" + variant;
    }

    /** How far the player's analysis reaches now: 0 when no analysis is on. */
    public static double analysisRange(ServerPlayer p) {
        AttributeInstance level = p.getAttribute(TensuraAttributes.ANALYSIS_LEVEL);
        AttributeInstance distance = p.getAttribute(TensuraAttributes.ANALYSIS_DISTANCE);
        return level != null && distance != null && level.getValue() >= 1.0 ? Math.max(0.0, distance.getValue()) : 0.0;
    }

    /** The creature was eaten by this player's mist. True when something was recorded. */
    public static boolean onDevoured(ServerPlayer p, LivingEntity dead) {
        if (!MimicryConfig.enabled() || !holdsSkill(p)) {
            return false;
        }
        Optional<MimicKey> key = keyOf(dead);
        if (key.isEmpty()) {
            return false;
        }
        double range = analysisRange(p);
        MimicBook before = p.getData(MimicSaved.BOOK);
        MimicBook after = before.withAbsorbed(key.get(), MimicryConfig.maxForms());
        if (range > 0 && p.distanceTo(dead) <= range) {
            after = after.withAnalysed(key.get(), MimicryConfig.maxForms());
        }
        return store(p, before, after, key.get(), dead);
    }

    /** Every few ticks: the creature in the crosshair, within the analysis range, is analysed. */
    public static void analyseTick(ServerPlayer p) {
        if (!MimicryConfig.enabled() || !holdsSkill(p)) {
            return;
        }
        double range = analysisRange(p);
        if (range <= 0) {
            return;
        }
        lookedAt(p, range).ifPresent(target -> keyOf(target).ifPresent(key -> {
            MimicBook before = p.getData(MimicSaved.BOOK);
            store(p, before, before.withAnalysed(key, MimicryConfig.maxForms()), key, target);
        }));
    }

    private static boolean store(ServerPlayer p, MimicBook before, MimicBook after, MimicKey key, LivingEntity creature) {
        if (after.equals(before)) {
            return false;
        }
        p.setData(MimicSaved.BOOK, after);
        if (before.mimicable().size() < after.mimicable().size()) {
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.mimicry.learned", creature.getType().getDescription()), true);
        }
        return true;
    }

    /** The living creature the player is looking at, no farther than {@code range} and not behind a block. */
    public static Optional<LivingEntity> lookedAt(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        HitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, box, e -> e instanceof LivingEntity && e != p && !e.isSpectator() && e.isPickable(), range * range);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? Optional.of(living) : Optional.empty();
    }
}
