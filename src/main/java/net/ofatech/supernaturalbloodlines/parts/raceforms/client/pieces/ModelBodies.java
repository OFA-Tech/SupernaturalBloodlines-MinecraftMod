package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.BoneMotion;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.HandBones;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.SeatPose;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.HeldSpot;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.HeldItemSpot;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.RollFollow;
import net.minecraft.world.item.ItemStack;

/**
 * The bodies of our own (a dragon, a beetle, a phoenix...), drawn in place of the player where no mob of any mod fits. Each is a Blockbench model
 * ({@code race_forms/geo/models/<name>.json}, {@code textures/entity/race_forms/models/<name>.png}); its bones move by their names ({@link BoneMotion}).
 * A body that cannot be baked is simply absent: {@link #has} says so and the race's pieces stand in.
 */
public final class ModelBodies {
    private record Baked(Geometry geometry, ModelPart root, Map<String, ModelPart> bones, ResourceLocation texture, boolean clawSwing) {
    }

    private static final Map<String, Baked> BAKED = new LinkedHashMap<>();

    private ModelBodies() {
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_body_" + name), "main");
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/models/" + name + ".png");
    }

    /** A front-claw grip swings its limb. Mouth grips keep the head lunge. */
    static boolean usesClawSwing(Geometry geometry) {
        return path(geometry.mounts().getFirst().bones(), "held").contains("leg_fl");
    }

    /** The accent layer of a body that has one: a grey texture on the same uv layout, drawn again over it (see {@link Geometry.Accent}). */
    public static ResourceLocation accentTexture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/accents/" + name + ".png");
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (String name : PieceNames.MODELS) {
            e.registerLayerDefinition(layer(name), () -> GeometryModels.layerDefinition(GeometryModels.load("models", name)));
        }
    }

    /** Bakes every body; one that fails is logged and left out. */
    public static void bake(EntityModelSet models) {
        BAKED.clear();
        for (String name : PieceNames.MODELS) {
            try {
                Geometry g = GeometryModels.load("models", name);
                ModelPart root = models.bakeLayer(layer(name));
                BAKED.put(name, new Baked(g, root, GeometryModels.bones(root, g), texture(name), usesClawSwing(g)));
            } catch (RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: the body {} could not be baked ({}); its races wear pieces", name, e.toString());
            }
        }
    }

    /** The bone path from a mount's top to the bone called {@code name}, empty when there is none. */
    private static java.util.List<String> path(java.util.List<Geometry.Bone> bones, String name) {
        for (Geometry.Bone b : bones) {
            if (b.name().equals(name)) {
                return new java.util.ArrayList<>(java.util.List.of(b.name()));
            }
            java.util.List<String> below = path(b.children(), name);
            if (!below.isEmpty()) {
                below.add(0, b.name());
                return below;
            }
        }
        return new java.util.ArrayList<>();
    }

    private static Geometry.Bone bone(java.util.List<Geometry.Bone> bones, String name) {
        for (Geometry.Bone b : bones) {
            if (b.name().equals(name)) {
                return b;
            }
            Geometry.Bone below = bone(b.children(), name);
            if (below != null) {
                return below;
            }
        }
        return null;
    }

    /**
     * Draws the player's item in the mouth of the body: {@code pose} is at the player's feet, as for {@link #draw}, which has just posed the bones (the head
     * bone moves with the head). The item is at the front of the head bone, a little below its middle. False when the body has no such bone, so the caller can
     * draw the item on the body.
     */
    public static boolean drawHeld(String name, RaceLook look, HeldSpot spot, AbstractClientPlayer p, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Baked b = BAKED.get(name);
        if (b == null) {
            return false;
        }
        // A model-space grip follows its animated parents, independent of the creature's hitbox.
        if (b.bones().containsKey("held")) {
            pose.pushPose();
            try {
                bodyFrame(name, look, b.geometry().scale(), p, partial, pose, !armed(b));
                boolean left = HeldItemSpot.side(p) < 0;
                for (String part : path(b.geometry().mounts().getFirst().bones(), "held")) {
                    if (left && part.equals("held")) {
                        pose.scale(-1f, 1f, 1f);
                    }
                    b.bones().get(part).translateAndRotate(pose);
                }
                // the grip moves with the body's own scale, the item does not: it is sized to the body as drawn, at most MAX_SHARE of its height
                float g = b.geometry().scale();
                pose.scale((left ? 1f : -1f) / g, -1f / g, 1f / g);
                HeldItemSpot.item(p, p.getMainHandItem(), left, spot, net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.itemScale(spot.scale(), height(name)), pose, buffers, light);
            } finally {
                pose.popPose();
            }
            return true;
        }
        if (spot.anchor() != net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor.HEAD) {
            return false;
        }
        String head = HandBones.head(b.bones().keySet()).orElse(null);
        Geometry.Mount mount = b.geometry().mounts().get(0);
        java.util.List<String> chain = head == null ? java.util.List.of() : path(mount.bones(), head);
        Geometry.Bone bone = head == null ? null : bone(mount.bones(), head);
        ItemStack stack = p.getMainHandItem();
        if (chain.isEmpty() || bone == null || bone.cubes().isEmpty() || look.hide().contains(head)) {
            return false;
        }
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        for (Geometry.Cube c : bone.cubes()) {
            minX = Math.min(minX, c.origin().x());
            maxX = Math.max(maxX, c.origin().x() + c.size().x());
            minY = Math.min(minY, c.origin().y());
            maxY = Math.max(maxY, c.origin().y() + c.size().y());
            minZ = Math.min(minZ, c.origin().z());
        }
        pose.pushPose();
        try {
            bodyFrame(name, look, b.geometry().scale(), p, partial, pose, !armed(b));
            for (String part : chain) {
                b.bones().get(part).translateAndRotate(pose);
            }
            // the frame of a vanilla model part: y down. Its lower part is the jaws.
            pose.translate((minX + maxX) / 32.0F, (minY + 0.7F * (maxY - minY)) / 16.0F, minZ / 16.0F);
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(spot.x(), spot.y(), -spot.z());
            HeldItemSpot.item(p, stack, HeldItemSpot.side(p) < 0, spot, spot.scale(), pose, buffers, light);
        } finally {
            pose.popPose();
        }
        return true;
    }

    /** Whether the body has arms to raise in a guard ({@code BoneMotion.guard}); one without braces as a whole instead. */
    private static boolean armed(Baked b) {
        return b.bones().containsKey("arm_r") || b.bones().containsKey("arm_l");
    }

    private static void bodyFrame(String name, RaceLook look, float bodyScale, AbstractClientPlayer p, float partial, PoseStack pose, boolean brace) {
        float growth = "storm_drake".equals(name) ? 1f : FormLooks.bodyScale(p);
        float s = look.scale() * bodyScale * growth;
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)));
        RollFollow.apply(pose, p, partial, p.getBbHeight() * 0.5F);
        if (brace) {
            net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BlockFollow.brace(pose, p, p.getBbHeight() * 0.5F);
        }
        pose.scale(-s, -s, s);
        pose.translate(0.0F, -1.501F, 0.0F);
        Baked b = BAKED.get(name);
        if (b != null && p.getVehicle() != null && p.getVehicle().shouldRiderSit() && b.bones().containsKey("leg_bl")) {
            // a four-legged body lying down in its seat ({@link SeatPose#ours}) rests its belly where its feet were (y is down here)
            pose.translate(0.0F, SINKS.computeIfAbsent(name, k -> SeatPose.sink(b.geometry().mounts().stream().flatMap(m -> m.bones().stream()).toList())) / 16f, 0.0F);
        }
    }

    private static final Map<String, Float> SINKS = new java.util.HashMap<>();

    /** A seated bone's turn: a two-legged body in a boat rows, each arm on its own oar (forward is negative here); otherwise {@link SeatPose#ours}. */
    private static float seatX(String bone, boolean fourLegged, AbstractClientPlayer p, float partial) {
        boolean arm = bone.equals("arm_l") || bone.equals("arm_r");
        if (arm && !fourLegged && p.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat boat) {
            return -SeatPose.rowArm(boat.getRowingTime(bone.equals("arm_l") ? 0 : 1, partial));
        }
        return SeatPose.ours(bone, fourLegged).rx();
    }

    public static boolean has(String name) {
        return BAKED.containsKey(name);
    }

    /** How high the body stands, at its pose, in blocks (its own scale included, before the look's): the top of its highest cube. */
    public static float height(String name) {
        Baked b = BAKED.get(name);
        if (b == null) {
            return 0f;
        }
        float top = 0f;
        for (Geometry.Mount m : b.geometry().mounts()) {
            for (Geometry.Bone bone : m.bones()) {
                top = Math.max(top, topOf(bone, 24f));
            }
        }
        return top / 16f * b.geometry().scale();
    }

    /** The longest side of the body, height or length front to back, in blocks (before the look's scale): what a preview pane has to fit. */
    public static float extent(String name) {
        Baked b = BAKED.get(name);
        if (b == null) {
            return 0f;
        }
        float[] z = {Float.MAX_VALUE, -Float.MAX_VALUE};
        for (Geometry.Mount m : b.geometry().mounts()) {
            m.bones().forEach(bone -> zRange(bone, z));
        }
        return Math.max(height(name), Math.max(0f, z[1] - z[0]) / 16f * b.geometry().scale());
    }

    private static void zRange(Geometry.Bone bone, float[] z) {
        for (Geometry.Cube c : bone.cubes()) {
            z[0] = Math.min(z[0], c.origin().z());
            z[1] = Math.max(z[1], c.origin().z() + c.size().z());
        }
        bone.children().forEach(kid -> zRange(kid, z));
    }

    /** Geometry bones hang from a root 24 sixteenths over the feet, y down: the height of the highest cube of this bone and its children. */
    private static float topOf(Geometry.Bone bone, float parentY) {
        float y = parentY - bone.pivot().y();
        float top = 0f;
        for (Geometry.Cube c : bone.cubes()) {
            top = Math.max(top, y - c.origin().y());
        }
        for (Geometry.Bone kid : bone.children()) {
            top = Math.max(top, topOf(kid, y));
        }
        return top;
    }

    /**
     * Draws the body at the player's feet ({@code pose} is there already). Returns false when there is no such body, so the caller can fall back.
     */
    public static boolean draw(String name, RaceLook look, FormChoices choices, AbstractClientPlayer p, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Baked b = BAKED.get(name);
        if (b == null) {
            return false;
        }
        float bodyYaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot) - bodyYaw);
        float pitch = Mth.lerp(partial, p.xRotO, p.getXRot());
        // a rider's walk counts its vehicle's motion: seated (a boat, a horse) the body does not walk, as vanilla's player renderer drops it
        boolean seated = p.getVehicle() != null && p.getVehicle().shouldRiderSit();
        BoneMotion.Inputs in = new BoneMotion.Inputs(p.walkAnimation.position(partial), seated ? 0f : Math.min(1f, p.walkAnimation.speed(partial)), p.tickCount + partial, headYaw, pitch,
                p.onGround() || seated);
        boolean fourLegged = b.bones().containsKey("leg_bl");
        boolean drake = name.equals("storm_drake");
        boolean oneForm = ShowLooks.ONE_FORM.containsKey(name);
        // a block: a body with arms raises its guarding arm, one without braces as a whole ({@link #bodyFrame})
        boolean guard = net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BlockFollow.blocking(p);
        boolean rightGuards = guard && net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BlockFollow.guardArm(p) == net.minecraft.world.entity.HumanoidArm.RIGHT;
        float attack = p.getAttackAnim(partial);
        boolean mainHand = p.swingingArm != net.minecraft.world.InteractionHand.OFF_HAND;
        for (Map.Entry<String, ModelPart> e : b.bones().entrySet()) {
            ModelPart part = e.getValue();
            part.resetPose();
            BoneMotion.Delta d = b.clawSwing() ? BoneMotion.drake(e.getKey(), in, attack, mainHand) : BoneMotion.of(e.getKey(), in, attack);
            BoneMotion.Delta g = guard ? BoneMotion.guard(e.getKey(), rightGuards) : null;
            part.xRot += d.rx() + (g == null ? 0f : g.rx()) + (seated ? seatX(e.getKey(), fourLegged, p, partial) : 0f);
            part.yRot += d.ry() + (g == null ? 0f : g.ry());
            part.zRot += d.rz();
            part.y += d.dy();
            float[] scale = BoneMotion.scaleOf(e.getKey(), in);
            part.xScale = scale[0];
            part.yScale = scale[1];
            part.zScale = scale[2];
            part.visible = !look.hide().contains(e.getKey()) && (drake ? ShowLooks.visible(e.getKey(), choices) : !oneForm || ShowLooks.oneFormVisible(name, e.getKey(), choices));
        }
        ResourceLocation texture = b.texture();
        if (oneForm) {
            texture = WolfTextures.tinted(name, texture, choices.of(Slot.SCALES).tint(), -1, -1, ShowLooks.customEyes(ShowLooks.oneFormPart(name, choices, Slot.EYES), choices.of(Slot.EYES)), false);
        }
        if (drake) {
            ModelPart torso = b.bones().get("torso");
            switch (ShowLooks.part(choices, Slot.BODY)) {
                case "drake_broad" -> { torso.xScale = 1.08f; torso.zScale = 1.1f; b.bones().get("strike").xRot += .24f; }
                case "drake_lean" -> { torso.xScale = .78f; b.bones().get("strike").yScale = 1.1f; }
            }
            texture = WolfTextures.tinted(name, texture, ShowLooks.drakeTint(choices, Slot.SCALES), ShowLooks.drakeTint(choices, Slot.UNDERSIDE), ShowLooks.drakeTint(choices, Slot.MEMBRANE),
                    ShowLooks.part(choices, Slot.EYES), ShowLooks.part(choices, Slot.SCALES));
        }
        pose.pushPose();
        try {
            bodyFrame(name, look, b.geometry().scale(), p, partial, pose, !armed(b));
            int rgb = look.tint() == Tint.NONE ? b.geometry().tint() : look.tint();
            int light2 = b.geometry().glow() ? 0xF000F0 : light;
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(texture));
            b.root().render(pose, buffer, light2, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
            b.geometry().accent().ifPresent(a -> {
                // the accent layer: the same bones again with the accent texture at its own tint, full bright and alpha-blended (not additive, so it keeps its colour against the sky) when it glows
                ResourceLocation at = accentTexture(name);
                RenderType type = a.glow() ? RenderType.entityTranslucentEmissive(at) : RenderType.entityTranslucent(at);
                b.root().render(pose, buffers.getBuffer(type), a.glow() ? 0xF000F0 : light2, OverlayTexture.NO_OVERLAY, 0xFF000000 | a.tint());
            });
            if (drake) {
                // the wing veins glow: drawn once more, full-bright and added on top (the eyes render type, as glowing face marks)
                WolfTextures.veinGlow(name, b.texture(), ShowLooks.drakeTint(choices, Slot.MEMBRANE))
                        .ifPresent(veins -> b.root().render(pose, buffers.getBuffer(RenderType.eyes(veins)), 0xF000F0, OverlayTexture.NO_OVERLAY));
                pose.pushPose();
                try {
                    for (String parent : java.util.List.of("torso", "strike", "head")) {
                        b.bones().get(parent).translateAndRotate(pose);
                    }
                    // white-hot is drawn once more added on top (the eyes render type, unshaded), or the face shading leaves it grey
                    boolean whiteHot = ShowLooks.part(choices, Slot.EYES).equals("ember_white");
                    b.bones().get(ShowLooks.EYES_BONE).render(pose, buffers.getBuffer(whiteHot ? RenderType.eyes(texture) : RenderType.entityTranslucentEmissive(texture)), 0xF000F0, OverlayTexture.NO_OVERLAY);
                } finally {
                    pose.popPose();
                }
            }
        } finally {
            pose.popPose();
            b.bones().values().forEach(part -> part.visible = true);
        }
        return true;
    }
}
