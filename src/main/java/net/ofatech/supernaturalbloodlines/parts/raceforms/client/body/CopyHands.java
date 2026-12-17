package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.HeldSpot;
import net.ofatech.supernaturalbloodlines.shared.raceform.CopyRings;

/**
 * What a creature copy's hands are for. A held item and a worn ring belong on the creature's hand and move with it, so they are drawn from inside the
 * creature's own render, where its model is posed: a layer added to the creature's renderer (a vanilla model with arms, or a GeckoLib model with a hand bone,
 * {@link CopyHandsGeo}) that draws only for the copy being drawn now ({@link #begin}). Who draws the held item:
 * <ul>
 * <li>{@link Held#OWN}: the creature's renderer has its own item layer (a humanoid mob's, Tensura's lizardman's); the copy is given the player's items and
 * draws them itself.</li>
 * <li>{@link Held#LAYER}: the creature has a hand but no item layer of its own; our layer draws the item at the hand.</li>
 * <li>{@link Held#HEAD}: the creature has no hand (or its look says mouth) and a GeckoLib head bone; the item is drawn at the front of the head, in its
 * mouth or beak, and moves with it ({@link CopyHandsGeo}).</li>
 * <li>{@link Held#SPOT}: the creature has no hand or head we can find; the item is drawn at the spot of its look on the body ({@link HeldItemSpot}).</li>
 * </ul>
 * The ring is drawn at the hand in every mode that has one. Render thread only.
 */
final class CopyHands {
    enum Held { OWN, LAYER, HEAD, SPOT }

    /**
     * The copy being drawn now, its player, who draws the held item, the held spot of its look ({@code null}: none, as for a form of Mimicry that has one by
     * default), and the buffers without the race's tint (a ring and an item keep their own colours).
     */
    record Frame(Player player, LivingEntity copy, Held held, HeldSpot spot, boolean armored, MultiBufferSource plain) {
        /** The size of an item in a hand: a hand anchor sets it (a frog's hand is small), any other anchor is for creatures with no hand. */
        float handScale() {
            return spot != null && spot.anchor() == Anchor.HAND ? spot.scale() : 1.0F;
        }

        /** An insect or a slime carries one item: the off-hand item is not drawn in its hand. */
        boolean hidesOff() {
            return spot != null && spot.anchor() == Anchor.HAND && spot.hideOff();
        }
    }

    private static Frame frame;
    private static final Set<Object> ATTACHED = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ModelPart, ArmBox> BOXES = new WeakHashMap<>();
    private static boolean failed;

    private CopyHands() {
    }

    /** Before the copy is drawn: decides who draws its held item, gives it the player's hand items when it draws them itself, and adds the hand layer once. */
    static Held prepare(Player player, LivingEntity copy, HeldSpot spot) {
        Held held = Held.SPOT;
        try {
            EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy);
            boolean own = BodyEquipment.humanoid(copy);
            boolean hand = false;
            if (renderer instanceof LivingEntityRenderer<?, ?> living && living.getModel() instanceof ArmedModel) {
                attach(living);
                hand = true;
            }
            if (ModList.get().isLoaded("geckolib") && CopyHandsGeo.isGeo(renderer)) {
                CopyHandsGeo.attach(renderer);
                own |= CopyHandsGeo.drawsItems(renderer);
                hand |= CopyHandsGeo.hasHand(renderer, copy);
            }
            boolean mouth = !own && spot != null && spot.anchor() == Anchor.HEAD && ModList.get().isLoaded("geckolib") && CopyHandsGeo.isGeo(renderer)
                    && CopyHandsGeo.hasHead(renderer, copy);
            held = own ? Held.OWN : mouth ? Held.HEAD : hand ? Held.LAYER : Held.SPOT;
        } catch (RuntimeException | LinkageError e) {
            fail("finding the hands of", copy, e);
        }
        mirrorHands(player, copy, held == Held.OWN);
        return held;
    }

    /** The player's hand items on the copy, for a creature that draws them itself; nothing on one that does not (they would be drawn twice). */
    private static void mirrorHands(Player player, LivingEntity copy, boolean on) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack want = on ? player.getItemBySlot(slot) : ItemStack.EMPTY;
            if (!ItemStack.matches(copy.getItemBySlot(slot), want)) {
                copy.setItemSlot(slot, want.copy());
            }
        }
        if (on && copy instanceof Mob mob && mob.isLeftHanded() != (player.getMainArm() == HumanoidArm.LEFT)) {
            mob.setLeftHanded(player.getMainArm() == HumanoidArm.LEFT);
        }
    }

    static void begin(Player player, LivingEntity copy, Held held, HeldSpot spot, MultiBufferSource plain) {
        frame = new Frame(player, copy, held, spot, copy.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem, plain);
    }

    static void end() {
        frame = null;
    }

    /** The frame of {@code entity} if it is the copy being drawn now. */
    static Frame frameOf(Object entity) {
        Frame f = frame;
        return f != null && f.copy == entity && !failed ? f : null;
    }

    static void fail(String what, LivingEntity copy, Throwable e) {
        if (!failed) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: {} {} failed ({}); hands of creature forms are not drawn from now on", what, copy.getType(), e.toString());
        }
        failed = true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void attach(LivingEntityRenderer<?, ?> renderer) {
        if (ATTACHED.add(renderer)) {
            ((LivingEntityRenderer) renderer).addLayer(new HandLayer((LivingEntityRenderer) renderer));
        }
    }

    /** The box a model part's cubes fill, in the part's own frame (y down the arm). */
    static ArmBox boxOf(ModelPart part) {
        return BOXES.computeIfAbsent(part, p -> {
            float[] b = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
            p.visit(new PoseStack(), (pose, path, index, cube) -> {
                b[0] = Math.min(b[0], cube.minX);
                b[1] = Math.max(b[1], cube.maxX);
                b[2] = Math.min(b[2], cube.minY);
                b[3] = Math.max(b[3], cube.maxY);
                b[4] = Math.min(b[4], cube.minZ);
                b[5] = Math.max(b[5], cube.maxZ);
            });
            return b[0] > b[1] ? null : new ArmBox(b[0], b[1], b[2], b[3], b[4], b[5], true);
        });
    }

    /** The arm of a model that has no part to measure: the classic player's. */
    static ArmBox classic(boolean left) {
        return left ? new ArmBox(-1, 3, -2, 10, -2, 2, true) : new ArmBox(-3, 1, -2, 10, -2, 2, true);
    }

    /** The ring on a hand, drawn with {@code poses} at the arm part's own frame (as after {@code translateAndRotate}); {@code box} is the part's. */
    static void ringAtPart(Player player, boolean left, ArmBox box, boolean armored, PoseStack poses, MultiBufferSource buffers, int light) {
        if (!CopyRings.any()) {
            return;
        }
        poses.pushPose();
        poses.translate(box.cx() / 16f, box.handY() / 16f, box.cz() / 16f);
        CopyRings.paint(player, left, box, armored, poses, buffers, light);
        poses.popPose();
    }

    /**
     * A held item in the arm frame ({@code poses} at the arm part's origin, y down the arm), placed the way a vanilla item layer places it: turned to point
     * forward and {@code reachPx} down the arm, which is where the hand is, at {@code scale} times its size around that point.
     */
    static void itemInArmFrame(Player player, ItemStack stack, boolean left, float reachPx, float scale, PoseStack poses, MultiBufferSource buffers, int light) {
        if (stack.isEmpty()) {
            return;
        }
        poses.pushPose();
        poses.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poses.mulPose(Axis.YP.rotationDegrees(180.0F));
        poses.translate((left ? -1 : 1) / 16.0F, 0.125F, -reachPx / 16.0F);
        poses.scale(scale, scale, scale);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, poses, buffers, light);
        poses.popPose();
    }

    /**
     * {@code poses} is in a GeckoLib bone's frame (y up, the baked model's own coordinates). Both go to the arm's box, with the frame turned into the arm-part
     * frame (y down) that {@link CopyRings} and the vanilla item placement are made for: the ring on the end face of the arm, the item at the hand end.
     */
    static void ringAtGeoHand(Frame f, boolean left, ArmBox box, PoseStack poses, int light) {
        if (!CopyRings.any()) {
            return;
        }
        poses.pushPose();
        poses.translate(box.cx() / 16f, box.handY() / 16f, box.cz() / 16f);
        poses.scale(-1f, -1f, 1f);
        CopyRings.paint(f.player(), left, box, f.armored(), poses, f.plain(), light);
        poses.popPose();
    }

    /**
     * The item of a creature that carries it in its mouth, at the front of its head bone ({@code box}, in px of the baked frame, y up, the front at -z), a little
     * below the middle where the jaws are; {@code poses} is in that frame, the bone posed. The ring has no hand to go on.
     */
    static void itemAtGeoHead(Frame f, ArmBox box, PoseStack poses, int light) {
        HeldSpot spot = f.spot();
        poses.pushPose();
        poses.translate(box.cx() / 16f, (box.minY() + 0.3f * (box.maxY() - box.minY())) / 16f, box.minZ() / 16f);
        poses.translate(spot.x(), spot.y(), -spot.z());
        HeldItemSpot.item(f.player(), f.player().getMainHandItem(), HeldItemSpot.side(f.player()) < 0, spot, spot.scale(), poses, f.plain(), light);
        poses.popPose();
    }

    static void itemAtGeoHand(Frame f, boolean left, ArmBox box, PoseStack poses, int light) {
        poses.pushPose();
        poses.translate(box.cx() / 16f, box.maxY() / 16f, box.cz() / 16f);
        poses.scale(-1f, -1f, 1f);
        itemInArmFrame(f.player(), handItem(f, left), left, Math.max(0f, box.maxY() - box.minY() - 2f), f.handScale(), poses, f.plain(), light);
        poses.popPose();
    }

    /** Which of the player's two hand items is in this hand. */
    static ItemStack stackOf(Player player, boolean left) {
        boolean main = (player.getMainArm() == HumanoidArm.LEFT) == left;
        return main ? player.getMainHandItem() : player.getOffhandItem();
    }

    /** The item in this hand of a creature that has hands but draws no items itself: nothing for the off hand of a creature that carries one. */
    static ItemStack handItem(Frame f, boolean left) {
        boolean off = (f.player().getMainArm() == HumanoidArm.LEFT) != left;
        ItemStack stack = stackOf(f.player(), left);
        // Infinity's gauntlet is drawn worn on the hand (GauntletOnBody), not held as well
        return off && f.hidesOff() || net.ofatech.supernaturalbloodlines.compat.render.GauntletOnBody.wornNow(stack) ? ItemStack.EMPTY : stack;
    }

    /** The layer of a vanilla-style creature with arms: its arm part is posed by now, so the ring and (when the creature draws none) the item go on it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final class HandLayer extends RenderLayer {
        HandLayer(LivingEntityRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, net.minecraft.world.entity.Entity entity, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            Frame f = frameOf(entity);
            if (f == null) {
                return;
            }
            try {
                EntityModel<?> model = (EntityModel<?>) getParentModel();
                for (boolean left : new boolean[] {false, true}) {
                    ModelPart part = model instanceof HumanoidModel<?> h ? (left ? h.leftArm : h.rightArm) : null;
                    ArmBox box = part == null ? null : boxOf(part);
                    ArmBox use = box == null ? classic(left) : box;
                    poses.pushPose();
                    ((ArmedModel) model).translateToHand(left ? HumanoidArm.LEFT : HumanoidArm.RIGHT, poses);
                    ringAtPart(f.player, left, use, f.armored, poses, f.plain, light);
                    net.ofatech.supernaturalbloodlines.compat.render.GauntletOnBody.drawAtArmPart(f.copy, left, poses, f.plain, light);
                    if (f.held == Held.LAYER) {
                        itemInArmFrame(f.player, handItem(f, left), left, use.maxY(), f.handScale(), poses, f.plain, light);
                    }
                    poses.popPose();
                }
            } catch (RuntimeException | LinkageError e) {
                fail("drawing the hands of", f.copy, e);
            }
        }
    }
}
