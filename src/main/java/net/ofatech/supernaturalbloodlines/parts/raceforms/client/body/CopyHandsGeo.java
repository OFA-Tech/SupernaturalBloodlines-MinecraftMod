package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.compat.render.GauntletOnBody;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;
import net.ofatech.supernaturalbloodlines.core.raceform.HandBones;
import net.ofatech.supernaturalbloodlines.core.raceform.SeatPose;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * The hands of a GeckoLib creature copy. GeckoLib draws bone by bone and hands each bone, already posed by the creature's animation, to every render layer of
 * its renderer; ours is added once to each GeckoLib renderer that draws a copy and does nothing for any other entity. When it is handed the bone that is the
 * creature's hand ({@link HandBones}) it draws the worn ring there, and the held item when the creature draws none itself. Reads GeckoLib: only behind
 * {@code isLoaded("geckolib")}.
 */
final class CopyHandsGeo {
    private record Hands(HandBones.Pick left, HandBones.Pick right, String head) {
        HandBones.Pick of(boolean left) {
            return left ? this.left : right;
        }
    }

    private static final Set<Object> ATTACHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ResourceLocation, Hands> HANDS = new HashMap<>();
    private static final Map<GeoBone, ArmBox> BOXES = new WeakHashMap<>();
    private static final Map<GeoBone, ArmBox> HEADS = new WeakHashMap<>();

    private CopyHandsGeo() {
    }

    static boolean isGeo(EntityRenderer<?> renderer) {
        return renderer instanceof GeoEntityRenderer<?> || renderer instanceof GeoReplacedEntityRenderer<?, ?>;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void attach(EntityRenderer<?> renderer) {
        if (!ATTACHED.add(renderer)) {
            return;
        }
        if (renderer instanceof GeoEntityRenderer geo) {
            geo.addRenderLayer(new HandLayer(geo));
        } else if (renderer instanceof GeoReplacedEntityRenderer geo) {
            geo.addRenderLayer(new HandLayer(geo));
        }
    }

    /** The creature's own renderer has a layer that puts the main and off hand items on its item bones. */
    static boolean drawsItems(EntityRenderer<?> renderer) {
        for (GeoRenderLayer<?> layer : ((GeoRenderer<?>) renderer).getRenderLayers()) {
            if (layer instanceof BlockAndItemGeoLayer<?>) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean hasHand(EntityRenderer<?> renderer, LivingEntity copy) {
        if (!(copy instanceof GeoAnimatable animatable)) {
            return false;
        }
        Hands hands = handsOf((GeoRenderer) renderer, animatable);
        return hands.left != null || hands.right != null;
    }

    /** The creature has a bone to carry an item on in its mouth. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean hasHead(EntityRenderer<?> renderer, LivingEntity copy) {
        return copy instanceof GeoAnimatable animatable && handsOf((GeoRenderer) renderer, animatable).head != null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Hands handsOf(GeoRenderer renderer, GeoAnimatable animatable) {
        GeoModel<GeoAnimatable> model = renderer.getGeoModel();
        ResourceLocation res = model.getModelResource(animatable, renderer);
        return HANDS.computeIfAbsent(res, r -> {
            BakedGeoModel baked = model.getBakedModel(r);
            List<String> names = new ArrayList<>();
            for (GeoBone top : baked.topLevelBones()) {
                collect(top, names);
            }
            return new Hands(HandBones.pick(names, true).orElse(null), HandBones.pick(names, false).orElse(null), HandBones.head(names).orElse(null));
        });
    }

    private static void collect(GeoBone bone, List<String> out) {
        out.add(bone.getName());
        for (GeoBone child : bone.getChildBones()) {
            collect(child, out);
        }
    }

    /** The box of the arm of this hand bone, in px of the baked frame: the bone's own cubes, or its nearest ancestor's that has some (a hand bone is often empty). */
    private static ArmBox boxOf(GeoBone bone) {
        return BOXES.computeIfAbsent(bone, b -> {
            for (GeoBone at = b; at != null; at = at.getParent()) {
                float[] m = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
                for (GeoCube cube : at.getCubes()) {
                    for (GeoQuad quad : cube.quads()) {
                        for (GeoVertex v : quad.vertices()) {
                            float x = v.position().x() * 16f, y = v.position().y() * 16f, z = v.position().z() * 16f;
                            m[0] = Math.min(m[0], x);
                            m[1] = Math.max(m[1], x);
                            m[2] = Math.min(m[2], y);
                            m[3] = Math.max(m[3], y);
                            m[4] = Math.min(m[4], z);
                            m[5] = Math.max(m[5], z);
                        }
                    }
                }
                if (m[0] <= m[1]) {
                    return new ArmBox(m[0], m[1], m[2], m[3], m[4], m[5], false);
                }
            }
            return null;
        });
    }

    /** The box of a head bone and what hangs on it (jaws, horns, ears; no armor), in px of the baked frame. */
    private static ArmBox headBoxOf(GeoBone bone) {
        return HEADS.computeIfAbsent(bone, b -> {
            float[] m = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
            grow(b, m);
            return m[0] <= m[1] ? new ArmBox(m[0], m[1], m[2], m[3], m[4], m[5], false) : null;
        });
    }

    private static void grow(GeoBone bone, float[] m) {
        if (bone.getName().toLowerCase(java.util.Locale.ROOT).contains("armor")) {
            return;
        }
        for (GeoCube cube : bone.getCubes()) {
            float[] c = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
            for (GeoQuad quad : cube.quads()) {
                for (GeoVertex v : quad.vertices()) {
                    float x = v.position().x() * 16f, y = v.position().y() * 16f, z = v.position().z() * 16f;
                    c[0] = Math.min(c[0], x);
                    c[1] = Math.max(c[1], x);
                    c[2] = Math.min(c[2], y);
                    c[3] = Math.max(c[3], y);
                    c[4] = Math.min(c[4], z);
                    c[5] = Math.max(c[5], z);
                }
            }
            // a flat plane (the decals of a Misc bone, an eye) can hang far outside the head: it is no part of the head's box
            if (c[1] - c[0] < 0.1f || c[3] - c[2] < 0.1f || c[5] - c[4] < 0.1f) {
                continue;
            }
            for (int i = 0; i < 6; i += 2) {
                m[i] = Math.min(m[i], c[i]);
                m[i + 1] = Math.max(m[i + 1], c[i + 1]);
            }
        }
        for (GeoBone child : bone.getChildBones()) {
            grow(child, m);
        }
    }

    private static final Map<ResourceLocation, SeatPose.Bones> SEATS = new HashMap<>();
    /** The bones bent for the draw in progress and their rotation before it, put back once the copy is drawn. */
    private static final Map<GeoBone, float[]> BENT = new java.util.IdentityHashMap<>();

    /**
     * A seated copy (its player in a boat, a minecart, on a mount): as GeckoLib draws {@code bone}, the leg and arm bones under it are bent into vanilla's
     * riding pose for this draw. Done here, after the creature's animation has set the bones and before the children are drawn, since the animation would
     * overwrite anything set earlier.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void seat(LivingEntity copy, GeoAnimatable animatable, GeoBone bone, float partialTick) {
        if (copy.getVehicle() == null || !copy.getVehicle().shouldRiderSit() || bone.getChildBones().isEmpty()) {
            return;
        }
        EntityRenderer<?> renderer = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy);
        if (!(renderer instanceof GeoRenderer geo)) {
            return;
        }
        GeoModel<GeoAnimatable> model = geo.getGeoModel();
        SeatPose.Bones seat = SEATS.computeIfAbsent(model.getModelResource(animatable, geo), r -> {
            Map<String, String> parents = new java.util.LinkedHashMap<>();
            for (GeoBone top : model.getBakedModel(r).topLevelBones()) {
                parents(top, parents);
            }
            return SeatPose.of(parents);
        });
        net.minecraft.world.entity.vehicle.Boat boat = copy.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat b ? b : null;
        for (GeoBone child : bone.getChildBones()) {
            String name = child.getName();
            boolean leg = seat.legs().contains(name);
            boolean left = name.equals(seat.leftArm());
            if (!(leg || left || name.equals(seat.rightArm())) || BENT.containsKey(child)) {
                continue;
            }
            BENT.put(child, new float[] {child.getRotX()});
            float rest = child.getInitialSnapshot().getRotX();
            if (leg) {
                child.setRotX(rest + SeatPose.LEG);
            } else if (boat != null) {
                // each arm on its own oar (Boat.PADDLE_LEFT is 0), following it through the stroke
                child.setRotX(rest + SeatPose.rowArm(boat.getRowingTime(left ? 0 : 1, partialTick)));
            } else {
                child.setRotX(child.getRotX() + SeatPose.ARM);
            }
        }
    }

    private static void parents(GeoBone bone, Map<String, String> out) {
        out.put(bone.getName(), bone.getParent() == null ? null : bone.getParent().getName());
        for (GeoBone child : bone.getChildBones()) {
            parents(child, out);
        }
    }

    /** After the copy is drawn (glowing re-renders included): the bent bones as the animation left them. */
    private static void unseat() {
        BENT.forEach((bone, was) -> bone.setRotX(was[0]));
        BENT.clear();
    }

    /** Where the arm bone's own cubes are is the reference of a position the bone is drawn at. */
    private static final class HandLayer extends GeoRenderLayer<GeoAnimatable> {
        @SuppressWarnings({"unchecked", "rawtypes"})
        HandLayer(GeoRenderer renderer) {
            super(renderer);
        }

        @Override
        public void preRender(PoseStack poses, GeoAnimatable animatable, BakedGeoModel baked, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                float partialTick, int light, int overlay) {
            FirstPersonGeoArm.preRender(poses, animatable, baked);
        }

        @Override
        public void render(PoseStack poses, GeoAnimatable animatable, BakedGeoModel baked, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                float partialTick, int light, int overlay) {
            unseat();
        }

        @Override
        public void renderForBone(PoseStack poses, GeoAnimatable animatable, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                float partialTick, int light, int overlay) {
            FirstPersonGeoArm.atBone(poses, animatable, bone);
            CopyHands.Frame f = CopyHands.frameOf(animatable);
            if (f == null) {
                return;
            }
            try {
                seat(f.copy(), animatable, bone, partialTick);
                Hands hands = handsOf(getRenderer(), animatable);
                if (f.held() == CopyHands.Held.HEAD) {
                    if (bone.getName().equals(hands.head) && f.spot() != null) {
                        ArmBox head = headBoxOf(bone);
                        if (head != null) {
                            CopyHands.itemAtGeoHead(f, head, poses, light);
                        }
                    }
                    return;
                }
                for (boolean left : new boolean[] {false, true}) {
                    HandBones.Pick pick = hands.of(left);
                    if (pick == null || !pick.name().equals(bone.getName())) {
                        continue;
                    }
                    ArmBox box = boxOf(bone);
                    if (box == null) {
                        continue;
                    }
                    CopyHands.ringAtGeoHand(f, left, box, poses, light);
                    GauntletOnBody.drawAtGeoHand(f.copy(), left, box.cx(), box.handY(), box.cz(), box.width(), poses, f.plain(), light);
                    if (f.held() == CopyHands.Held.LAYER) {
                        CopyHands.itemAtGeoHand(f, left, box, poses, light);
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                CopyHands.fail("drawing the hands of", f.copy(), e);
            }
        }
    }

}
