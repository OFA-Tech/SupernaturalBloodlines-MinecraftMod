package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBoneFlags;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmChain;
import net.ofatech.supernaturalbloodlines.core.raceform.ShoulderPose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The real arm of a GeckoLib creature in the first person. The creature's own renderer draws the copy as it does in the third person (its texture, render
 * type, colour, its own animation: the attack clip lifts the arm), once, from the arm event, with three changes made while it draws ({@link #preRender}):
 * the cubes of every bone outside the arm chain ({@link ArmChain}) are hidden (GeckoLib's animations never touch the hidden flag; the flags are put back
 * after), and the pose stack is replaced with the player's shoulder frame ({@link ShoulderPose}) so the arm is where the player's arm is, with the swing, bob
 * and equip of the vanilla first person already in it. The creature's own animation moves the arm bones from there (its attack lifts the arm); the body
 * bones above the arm keep their animated pose (animation runs after the hook, so it cannot be reset: a walking bob moves the arm a little). The hand layer ({@link CopyHandsGeo}) draws the worn ring on the hand bone as ever; the held item is the vanilla one, so
 * the copy holds and wears nothing meanwhile. A model with no arm chain, or one that failed once, gets the coloured player arm ({@link FirstPersonHand}).
 * Render thread only; reads GeckoLib: only behind {@code isLoaded("geckolib")}.
 */
final class FirstPersonGeoArm {
    /** An arm chain with where it hangs from: the root bone's pivot and the height of its cubes, in px of the baked frame. */
    private record Arm(ArmChain.Chain chain, float px, float py, float pz, float length, String parent) {
    }

    private record Arms(Arm left, Arm right) {
        Arm of(boolean left) {
            return left ? this.left : right;
        }
    }

    /** What the render in progress asks of the creature's hand layer. */
    private static final class Pass {
        final LivingEntity copy;
        final Arm arm;
        final Matrix4f pose;
        final Matrix3f normal;
        /** The model frame the arm hangs in at rest, before the renderer's own lift and scale. */
        final Matrix4f rest;
        final Matrix3f restNormal;
        final List<Runnable> undo = new ArrayList<>();

        Pass(LivingEntity copy, Arm arm, Matrix4f pose, Matrix3f normal, Matrix4f rest, Matrix3f restNormal) {
            this.copy = copy;
            this.arm = arm;
            this.pose = pose;
            this.normal = normal;
            this.rest = rest;
            this.restNormal = restNormal;
        }
    }

    private static final Map<ResourceLocation, Arms> ARMS = new HashMap<>();
    private static final Set<ResourceLocation> BROKEN = new HashSet<>();
    private static final boolean DEBUG = Boolean.getBoolean("supernaturalbloodlines.debugArm");
    private static final Set<ResourceLocation> DEBUGGED = new HashSet<>();
    private static Pass pass;

    private FirstPersonGeoArm() {
    }

    /** @return true when the creature's arm was drawn (the caller then draws no other) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean draw(RenderArmEvent e, AbstractClientPlayer player, LivingEntity copy, EntityRenderer<LivingEntity> renderer, MultiBufferSource buffers) {
        // buffers: the race's tint on the arm; the ring and anything else of ours keep the event's own (CopyHands.begin)
        if (!(renderer instanceof GeoEntityRenderer geo) || !(copy instanceof GeoAnimatable animatable) || pass != null) {
            return false;
        }
        ResourceLocation model = geo.getGeoModel().getModelResource(animatable, geo);
        if (BROKEN.contains(model)) {
            return false;
        }
        Arm arm = armsOf(geo, model).of(e.getArm() == HumanoidArm.LEFT);
        if (arm == null && DEBUG && DEBUGGED.add(model)) {
            SupernaturalBloodlines.LOGGER.info("Race forms debugArm: {} has no arm chain for {}: the coloured arm is drawn", copy.getType(), e.getArm());
        }
        if (arm == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer own)) {
            return false;
        }
        ItemStack[] kept = new ItemStack[EquipmentSlot.values().length];
        try {
            CopyHands.prepare(player, copy, null);
            float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
            PoseMirror.copy(player, copy, partial, true);
            // the arm is drawn at rest: the vanilla swing, bob and equip are in the pose stack, and the creature's walk or attack clip must not move it on top
            copy.walkAnimation.speed = 0f;
            copy.walkAnimation.speedOld = 0f;
            copy.setDeltaMovement(0.0, 0.0, 0.0);
            copy.setPose(net.minecraft.world.entity.Pose.STANDING);
            copy.setSwimming(false);
            copy.setSprinting(false);
            // the renderer turns the copy by its body yaw and tilts it dead: the arm is drawn in the shoulder frame, so neither may apply
            copy.yBodyRot = 180.0F;
            copy.yBodyRotO = 180.0F;
            copy.deathTime = 0;
            copy.hurtTime = 0;
            strip(copy, kept);
            PlayerModel<AbstractClientPlayer> players = own.getModel();
            FirstPersonHand.prepare(players, player);
            PoseStack poses = new PoseStack();
            poses.last().pose().set(e.getPoseStack().last().pose());
            poses.last().normal().set(e.getPoseStack().last().normal());
            ModelPart shoulder = e.getArm() == HumanoidArm.RIGHT ? players.rightArm : players.leftArm;
            shoulder.translateAndRotate(poses);
            ShoulderPose at = ShoulderPose.of(arm.px, arm.py, arm.pz, arm.length);
            poses.scale(-at.scale(), -at.scale(), at.scale());
            poses.translate(-at.px() / 16f, -at.py() / 16f, -at.pz() / 16f);
            Matrix4f rest = new Matrix4f(poses.last().pose());
            Matrix3f restNormal = new Matrix3f(poses.last().normal());
            // GeoEntityRenderer moves the model 0.01 up and scales it by the entity's scale after the layers' preRender: taken back here
            float k = copy.getScale();
            poses.translate(0f, -0.01f, 0f);
            poses.scale(1f / k, 1f / k, 1f / k);
            pass = new Pass(copy, arm, new Matrix4f(poses.last().pose()), new Matrix3f(poses.last().normal()), rest, restNormal);
            CopyHands.begin(player, copy, CopyHands.Held.OWN, null, e.getMultiBufferSource());
            try {
                ((EntityRenderer) renderer).render(copy, 0.0F, partial, new PoseStack(), buffers, e.getPackedLight());
            } finally {
                CopyHands.end();
            }
            if (DEBUG && DEBUGGED.add(model)) {
                SupernaturalBloodlines.LOGGER.info("Race forms debugArm: {} {} arm chain {} root {} scale {} length {}px pivot ({}, {}, {}) light {}: the creature's renderer was called",
                        copy.getType(), e.getArm(), arm.chain.bones(), arm.chain.root(), at.scale(), arm.length, arm.px, arm.py, arm.pz, e.getPackedLight());
            }
            return true;
        } catch (RuntimeException | LinkageError ex) {
            BROKEN.add(model);
            SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the real arm of {} failed ({}); its first-person arm is the coloured one", copy.getType(), ex.toString());
            return false;
        } finally {
            if (pass != null) {
                pass.undo.forEach(Runnable::run);
                pass = null;
            }
            dress(copy, kept);
        }
    }

    /** From the hand layer of the creature's renderer, before the model is drawn: the arm's frame, and which bones are drawn. */
    static void preRender(PoseStack poses, GeoAnimatable animatable, BakedGeoModel baked) {
        Pass p = pass;
        if (p == null || p.copy != animatable) {
            return;
        }
        poses.last().pose().set(p.pose);
        poses.last().normal().set(p.normal);
        for (GeoBone top : baked.topLevelBones()) {
            hide(top, p);
        }
    }

    /**
     * From the hand layer, as GeckoLib draws {@code bone}, before its children: when it is the bone the arm hangs from, the frame its children are drawn in is
     * put back to the shoulder frame at rest. A clip that moves the whole body (swimming, sitting, flying, the walk's bob) then no longer carries the arm away
     * from the shoulder; the arm's own bones still take the clip (the attack lifts the arm).
     */
    static void atBone(PoseStack poses, GeoAnimatable animatable, GeoBone bone) {
        Pass p = pass;
        if (p == null || p.copy != animatable || p.arm.parent == null || !bone.getName().equals(p.arm.parent)) {
            return;
        }
        poses.last().pose().set(p.rest);
        poses.last().normal().set(p.restNormal);
    }

    private static void hide(GeoBone bone, Pass p) {
        ArmBoneFlags.Flags was = new ArmBoneFlags.Flags(bone.isHidden(), bone.isHidingChildren());
        ArmBoneFlags.Flags now = ArmBoneFlags.forArm(was, p.arm.chain.bones().contains(bone.getName()));
        // setHidden(true) also hides the children: the body bones above the arm would take the arm with them
        bone.setHidden(now.hidden());
        bone.setChildrenHidden(now.childrenHidden());
        p.undo.add(() -> {
            bone.setHidden(was.hidden());
            bone.setChildrenHidden(was.childrenHidden());
        });
        for (GeoBone child : bone.getChildBones()) {
            hide(child, p);
        }
    }

    /** Takes what the copy holds and wears off it while its arm is drawn: the item in the hand is the vanilla one, and armor is not drawn in the first person. */
    private static void strip(LivingEntity copy, ItemStack[] kept) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack now = copy.getItemBySlot(slot);
            if (!now.isEmpty()) {
                kept[slot.ordinal()] = now;
                copy.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    private static void dress(LivingEntity copy, ItemStack[] kept) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (kept[slot.ordinal()] != null) {
                copy.setItemSlot(slot, kept[slot.ordinal()]);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Arms armsOf(GeoEntityRenderer renderer, ResourceLocation model) {
        return ARMS.computeIfAbsent(model, r -> {
            BakedGeoModel baked = renderer.getGeoModel().getBakedModel(r);
            Map<String, String> parents = new LinkedHashMap<>();
            Map<String, GeoBone> bones = new HashMap<>();
            for (GeoBone top : baked.topLevelBones()) {
                collect(top, parents, bones);
            }
            return new Arms(armOf(parents, bones, true), armOf(parents, bones, false));
        });
    }

    private static void collect(GeoBone bone, Map<String, String> parents, Map<String, GeoBone> bones) {
        parents.put(bone.getName(), bone.getParent() == null ? null : bone.getParent().getName());
        bones.put(bone.getName(), bone);
        for (GeoBone child : bone.getChildBones()) {
            collect(child, parents, bones);
        }
    }

    private static Arm armOf(Map<String, String> parents, Map<String, GeoBone> bones, boolean left) {
        ArmChain.Chain chain = ArmChain.select(parents, left).orElse(null);
        if (chain == null) {
            return null;
        }
        GeoBone root = bones.get(chain.root());
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (String name : chain.bones()) {
            for (GeoCube cube : bones.get(name).getCubes()) {
                for (GeoQuad quad : cube.quads()) {
                    for (GeoVertex v : quad.vertices()) {
                        low = Math.min(low, v.position().y() * 16f);
                        high = Math.max(high, v.position().y() * 16f);
                    }
                }
            }
        }
        // the bone the arm hangs from, when every bone above the arm stands at rest as baked (no turn, no offset, no scale): the arm can then be hung from the
        // shoulder frame there, whatever the body's clip does (null: it hangs where the body's animation puts it)
        String parent = parents.get(chain.root());
        for (String at = parent; at != null; at = parents.get(at)) {
            var rest = bones.get(at).getInitialSnapshot();
            if (rest.getRotX() != 0f || rest.getRotY() != 0f || rest.getRotZ() != 0f || rest.getOffsetX() != 0f || rest.getOffsetY() != 0f || rest.getOffsetZ() != 0f
                    || rest.getScaleX() != 1f || rest.getScaleY() != 1f || rest.getScaleZ() != 1f) {
                parent = null;
                break;
            }
        }
        return new Arm(chain, root.getPivotX(), root.getPivotY(), root.getPivotZ(), high >= low ? high - low : 0f, parent);
    }
}
