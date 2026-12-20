package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import io.github.manasmods.tensura.entity.template.subclass.IFlying;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.ActionMirror;
import net.ofatech.supernaturalbloodlines.core.raceform.FirstPass;
import net.ofatech.supernaturalbloodlines.core.raceform.SwingGate;
import net.ofatech.supernaturalbloodlines.core.raceform.SwingTiming;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * What a creature copy is told about its player's clicks, swimming and flying, on top of {@link PoseMirror}. The copy is never ticked, so nothing calls its
 * {@code swing}: a GeckoLib creature (every Tensura family) plays its attack from a triggered animation that its own {@code swing} override starts, which the
 * mirrored swing fields never reached. A new swing of the player is therefore passed on by calling {@code swing} on the copy, and then any triggerable
 * animation with a common attack name on any of its controllers is tried. Render thread only.
 */
final class FormActions {
    /** Names a creature's attack clip is commonly triggered by, tried on every controller of a GeckoLib copy after its own {@code swing} ran. */
    static final List<String> ATTACK_CLIPS = List.of("attack", "swing", "melee", "bite", "slash");

    /**
     * Set {@code -Dsupernaturalbloodlines.debugSwing=true} to log, for each attack clip the copy starts, the numbers of its timing (the clip, the blend into it,
     * the speed it is played at and the ticks from the click to the arm being up).
     */
    private static final boolean DEBUG = Boolean.getBoolean("supernaturalbloodlines.debugSwing");

    /** The blend into the attack clip, in ticks: the creature's own (3 on the lizardman, 5 or 10 on others) is a lag of its own after a click. */
    static final int ATTACK_BLEND_TICKS = 1;

    private static final class Swing {
        final ActionMirror.SwingEdge edge = new ActionMirror.SwingEdge();
        final SwingGate gate = new SwingGate();
    }

    private static final Map<LivingEntity, Swing> SWINGS = new WeakHashMap<>();
    private static final Set<EntityType<?>> WARNED = new HashSet<>();

    private static boolean requested;

    private FormActions() {
    }

    static void request() {
        requested = true;
    }

    /**
     * Before the fields are copied, every frame: a swing that has started starts the copy's own attack, in the frame the click happens in. A swing that comes
     * while the clip still plays does not restart it (holding the button while breaking a block would stutter the arm); it plays when the clip ends, with no gap.
     */
    static void swing(Player from, LivingEntity to, boolean firstPersonArm) {
        Swing s = SWINGS.computeIfAbsent(to, k -> new Swing());
        boolean fresh = s.edge.next(from.swinging, from.swingTime);
        if (!FirstPass.attackClipPlays(firstPersonArm)) {
            requested = false;
            return;
        }
        if (requested && from == net.minecraft.client.Minecraft.getInstance().player) {
            requested = false;
            fresh = true;
        }
        try {
            boolean geo = ModList.get().isLoaded("geckolib") && to instanceof GeoAnimatable;
            if (!s.gate.step(fresh, geo && Geo.playing(to))) {
                return;
            }
            to.swing(from.swingingArm, false);
            if (geo) {
                Geo.trigger(from, to);
            }
        } catch (RuntimeException | LinkageError e) {
            if (WARNED.add(to.getType())) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: starting the attack of {} failed ({}); its swing is not shown", EntityType.getKey(to.getType()), e.toString());
            }
        }
    }

    private static final class Geo {
        /** Whether a triggered clip is still playing on any controller of the copy. */
        static boolean playing(LivingEntity to) {
            for (AnimationController<?> c : ((GeoAnimatable) to).getAnimatableInstanceCache().getManagerForId(to.getId()).getAnimationControllers().values()) {
                if (c.isPlayingTriggeredAnimation()) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Triggers the attack clip and fits it to the player's swing: a short blend into it and a playback speed that makes blend and clip last one swing, so the
         * arm is up when the click lands and down again before the next, as the player's own is.
         */
        static void trigger(Player from, LivingEntity to) {
            var manager = ((GeoAnimatable) to).getAnimatableInstanceCache().getManagerForId(to.getId());
            for (String clip : ATTACK_CLIPS) {
                manager.tryTriggerAnimation(clip);
            }
            int swingTicks = SwingTiming.swingTicks(amplifier(from, MobEffects.DIG_SPEED), amplifier(from, MobEffects.DIG_SLOWDOWN));
            for (AnimationController<?> c : manager.getAnimationControllers().values()) {
                RawAnimation raw = c.getTriggeredAnimation();
                if (raw == null) {
                    continue;
                }
                double clip = ticksOf(to, raw);
                double speed = SwingTiming.speed(clip, ATTACK_BLEND_TICKS, swingTicks);
                c.transitionLength(ATTACK_BLEND_TICKS);
                c.setAnimationSpeed(speed);
                if (DEBUG) {
                    SupernaturalBloodlines.LOGGER.info("Swing {}: controller {} clip {} ticks, blend {} ticks, speed {}, {} ticks to the arm being up (a swing is {} ticks, copy tick {})",
                            EntityType.getKey(to.getType()), c.getName(), String.format(java.util.Locale.ROOT, "%.2f", clip), ATTACK_BLEND_TICKS, String.format(java.util.Locale.ROOT, "%.2f", speed),
                            String.format(java.util.Locale.ROOT, "%.2f", SwingTiming.ticksToPeak(clip / 2, ATTACK_BLEND_TICKS, speed)), swingTicks, to.tickCount);
                }
            }
        }

        private static int amplifier(Player from, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
            var instance = from.getEffect(effect);
            return instance == null ? -1 : instance.getAmplifier();
        }

        /** The length of a raw animation in ticks, 0 when it cannot be read. */
        private static double ticksOf(LivingEntity entity, RawAnimation raw) {
            GeoAnimatable animatable = (GeoAnimatable) entity;
            var renderer = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            if (!(renderer instanceof software.bernie.geckolib.renderer.GeoRenderer<?> geoRenderer)) {
                return 0;
            }
            @SuppressWarnings("unchecked")
            software.bernie.geckolib.model.GeoModel<GeoAnimatable> model = (software.bernie.geckolib.model.GeoModel<GeoAnimatable>) geoRenderer.getGeoModel();
            double total = 0;
            for (RawAnimation.Stage stage : raw.getAnimationStages()) {
                var animation = model.getAnimation(animatable, stage.animationName());
                total += (animation == null ? 0 : animation.length()) + stage.additionalTicks();
            }
            return total;
        }
    }

    /** After the fields are copied: what is read off the player each frame. */
    static void state(Player from, LivingEntity to, float partialTick) {
        to.swimAmountO = from.getSwimAmount(partialTick);
        to.swimAmount = to.swimAmountO;
        if (to instanceof Mob mob) {
            mob.setAggressive(ActionMirror.aggressive(from.swinging, from.isUsingItem()));
        }
        if (to instanceof IFlying flier) {
            try {
                flier.setFlying(ActionMirror.flying(from.getAbilities().flying, from.isFallFlying(), from.onGround()));
            } catch (RuntimeException e) {
                if (WARNED.add(to.getType())) {
                    SupernaturalBloodlines.LOGGER.warn("Race forms: setting the flight of {} failed ({}); its flight is not shown", EntityType.getKey(to.getType()), e.toString());
                }
            }
        }
    }
}
