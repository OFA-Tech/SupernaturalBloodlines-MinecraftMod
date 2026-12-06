package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import io.github.manasmods.tensura.entity.template.subclass.IFlying;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.ActionMirror;
import software.bernie.geckolib.animatable.GeoAnimatable;

/**
 * What a creature copy is told about its player's clicks, swimming and flying, on top of {@link PoseMirror}. The copy is never ticked, so nothing calls its
 * {@code swing}: a GeckoLib creature (every Tensura family) plays its attack from a triggered animation that its own {@code swing} override starts, which the
 * mirrored swing fields never reached. A new swing of the player is therefore passed on by calling {@code swing} on the copy, and then any triggerable
 * animation with a common attack name on any of its controllers is tried. Render thread only.
 */
final class FormActions {
    /** Names a creature's attack clip is commonly triggered by, tried on every controller of a GeckoLib copy after its own {@code swing} ran. */
    static final List<String> ATTACK_CLIPS = List.of("attack", "swing", "melee", "bite", "slash");

    private static final Map<LivingEntity, ActionMirror.SwingEdge> EDGES = new WeakHashMap<>();
    private static final Set<EntityType<?>> WARNED = new HashSet<>();

    private FormActions() {
    }

    /** Before the fields are copied: a swing that started starts the copy's own attack. */
    static void swing(Player from, LivingEntity to) {
        if (!EDGES.computeIfAbsent(to, k -> new ActionMirror.SwingEdge()).next(from.swinging, from.swingTime)) {
            return;
        }
        try {
            to.swing(from.swingingArm, false);
            if (ModList.get().isLoaded("geckolib")) {
                Geo.trigger(to);
            }
        } catch (RuntimeException | LinkageError e) {
            if (WARNED.add(to.getType())) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: starting the attack of {} failed ({}); its swing is not shown", EntityType.getKey(to.getType()), e.toString());
            }
        }
    }

    private static final class Geo {
        static void trigger(LivingEntity to) {
            if (to instanceof GeoAnimatable geo) {
                var manager = geo.getAnimatableInstanceCache().getManagerForId(to.getId());
                for (String clip : ATTACK_CLIPS) {
                    manager.tryTriggerAnimation(clip);
                }
            }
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
