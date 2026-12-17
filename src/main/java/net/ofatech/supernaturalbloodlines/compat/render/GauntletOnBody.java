package net.ofatech.supernaturalbloodlines.compat.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Infinity's worn gauntlet on a body of ours that is drawn in a player's place. Infinity draws it as a layer on the player renderer
 * ({@code GauntletLayer}), which never runs for a body drawn instead of the player, so it is drawn here instead: on the copy's own arm part, at the pose the
 * player's arm is in, by Infinity's own renderer. The copy is stripped of its held item while this draws, so the gauntlet is not drawn twice (once as the held
 * item, once worn). A copy whose model has no arm part, or Infinity that is absent or not as expected, draws nothing and Infinity's first-person hand is left
 * to do its own thing. Render thread only; reads Infinity by name only.
 */
public final class GauntletOnBody {
    private static final String MOD = "infinity";
    private static final String RENDERER = "com.infinitystones.tensura.client.render.GauntletRenderer";
    private static final String WORN = "com.infinitystones.tensura.client.render.WornGauntlet";

    private static Class<?> rendererClass;
    private static Class<?> wornClass;
    private static boolean missing;

    private GauntletOnBody() {
    }

    private static boolean loaded() {
        return ModList.get().isLoaded(MOD);
    }

    /** Infinity's classes are there and as expected: the renderer and the worn-gauntlet reader. */
    private static boolean classes() {
        if (missing) {
            return false;
        }
        try {
            rendererClass = Class.forName(RENDERER, false, GauntletOnBody.class.getClassLoader());
            wornClass = Class.forName(WORN, false, GauntletOnBody.class.getClassLoader());
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            missing = true;
            SupernaturalBloodlines.LOGGER.warn("Race forms: Infinity's gauntlet renderer is not as expected ({}); bodies of ours do not wear it", e.toString());
            return false;
        }
    }

    /**
     * Draw the worn gauntlet on {@code copy}'s arm, at {@code pose} (the body's pose stack, at the player's feet, already turned to the body's yaw). Returns
     * false when there is nothing to draw (no gauntlet, no arm part, Infinity absent). The copy is stripped of the gauntlet in its hands while this draws, so
     * the gauntlet is not drawn twice (once as the held item, once worn); the hands are put back after.
     */
    public static boolean draw(Player player, LivingEntity copy, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!loaded() || copy == null) {
            return false;
        }
        if (!classes()) {
            return false;
        }
        try {
            ItemStack worn = wornStack(player);
            if (worn.isEmpty()) {
                return false;
            }
            HumanoidArm arm = wornArm(player, worn);
            HumanoidModel<?> humanoid = humanoidModel(copy);
            if (humanoid == null) {
                // a body with no arm part (a wolf, the drake, a GeckoLib creature): Infinity's first-person hand covers the first person, and the third
                // person has nowhere to put it, so nothing is drawn here rather than a gauntlet floating off the body
                return false;
            }
            // the copy is given the player's hand items by CopyHands; the gauntlet in a hand would be drawn again as the worn one, so it is taken off
            ItemStack[] kept = stripHands(copy);
            pose.pushPose();
            try {
                // turn the stack to the arm part's own frame, the way the player renderer's layer does
                ((ArmedModel) humanoid).translateToHand(arm, pose);
                GauntletAnchors.Placement at = GauntletAnchors.worn(arm == HumanoidArm.LEFT);
                pose.translate(at.side(), at.down(), at.forward());
                pose.mulPose(Axis.YP.rotationDegrees(at.turnDegrees()));
                pose.scale(at.scaleX(), at.scaleY(), at.scaleZ());
                pose.translate(at.settleX(), at.settleY(), at.settleZ());
                InfinityRender.render(pose, buffers, light, player,
                        arm == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
            } finally {
                pose.popPose();
                dressHands(copy, kept);
            }
            return true;
        } catch (RuntimeException | LinkageError | ReflectiveOperationException e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the gauntlet on {} failed ({}); it is not drawn on the body", copy.getType(), e.toString());
            return false;
        }
    }

    /** Take the gauntlet out of the copy's hands, so the worn one is not drawn twice; the items taken, for {@link #dressHands}. */
    private static ItemStack[] stripHands(LivingEntity copy) {
        ItemStack[] kept = new ItemStack[2];
        for (int i = 0; i < 2; i++) {
            net.minecraft.world.entity.EquipmentSlot slot = i == 0 ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
            ItemStack now = copy.getItemBySlot(slot);
            if (isGauntlet(now)) {
                kept[i] = now;
                copy.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        return kept;
    }

    private static void dressHands(LivingEntity copy, ItemStack[] kept) {
        for (int i = 0; i < 2; i++) {
            if (kept[i] != null) {
                net.minecraft.world.entity.EquipmentSlot slot = i == 0 ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
                copy.setItemSlot(slot, kept[i]);
            }
        }
    }

    /** Whether this stack is an Infinity gauntlet (real or baby), by Infinity's own reader. */
    private static boolean isGauntlet(ItemStack stack) {
        if (stack.isEmpty() || wornClass == null) {
            return false;
        }
        try {
            return (boolean) wornClass.getMethod("isAny", ItemStack.class).invoke(null, stack);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** The gauntlet the player wears: Infinity's own answer, by reflection so the class is only loaded when Infinity is. */
    private static ItemStack wornStack(Player player) {
        try {
            Object stack = wornClass.getMethod("worn", net.minecraft.world.entity.player.Player.class).invoke(null, player);
            return stack instanceof ItemStack s ? s : ItemStack.EMPTY;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    /** Which arm the gauntlet is on, by Infinity's own rule. */
    private static HumanoidArm wornArm(Player player, ItemStack worn) {
        try {
            Object arm = wornClass.getMethod("arm", net.minecraft.world.entity.player.Player.class, ItemStack.class).invoke(null, player, worn);
            return arm instanceof HumanoidArm a ? a : player.getMainArm();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return player.getMainArm();
        }
    }

    /** The copy's humanoid model, or null when its model is not a humanoid one (a GeckoLib creature, a slime). */
    private static HumanoidModel<?> humanoidModel(LivingEntity copy) {
        EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy);
        if (renderer instanceof LivingEntityRenderer<?, ?> living && living.getModel() instanceof HumanoidModel<?> humanoid) {
            return humanoid;
        }
        return null;
    }

    /** Infinity's gauntlet renderer, by reflection. */
    private static final class InfinityRender {
        static void render(PoseStack pose, MultiBufferSource buffers, int light, Player player, ItemDisplayContext ctx) throws ReflectiveOperationException {
            rendererClass.getMethod("render", PoseStack.class, MultiBufferSource.class, int.class, int.class,
                    net.minecraft.world.entity.player.Player.class, ItemDisplayContext.class)
                    .invoke(null, pose, buffers, light, light, player, ctx);
        }
    }
}