package net.ofatech.supernaturalbloodlines.compat.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Infinity's worn gauntlet on a body of ours that is drawn in a player's place. Infinity draws it as a layer on the player renderer ({@code GauntletLayer}),
 * which never runs for a body drawn instead of the player, so it is drawn here instead, by Infinity's own renderer, on the copy's hand: a vanilla humanoid
 * copy's arm part ({@link #drawOnHumanoid}, after the draw so the part is posed) or a GeckoLib copy's hand bone ({@link #drawAtGeoHand}, from our hand layer
 * while the bone is posed). {@link #begin} takes the gauntlet out of the copy's hands before the draw and {@link #end} puts it back, so it is not drawn a
 * second time as a held item. A copy with no hand (a wolf, a slime) wears nothing; the first person is Infinity's own ({@code GauntletHands}, a
 * {@code RenderHandEvent} hook that draws the gauntlet item and cancels nothing, so our arm and its gauntlet both show). Render thread only; reads Infinity
 * by name only.
 */
public final class GauntletOnBody {
    private static final String MOD = "infinity";
    private static final String RENDERER = "com.infinitystones.tensura.client.render.GauntletRenderer";
    private static final String WORN = "com.infinitystones.tensura.client.render.WornGauntlet";
    private static final String POSE = "com.infinitystones.tensura.client.render.BodyPoseClient";

    private record Handles(Method worn, Method arm, Method isAny, Method isBaby, Method render, Method holo, Method veiled) {
    }

    /** The gauntlet one player wears for the copy being drawn now, and the stacks taken from the copy's hands. */
    public record Worn(Player player, ItemStack stack, HumanoidArm arm, LivingEntity copy, ItemStack[] kept) {
    }

    private static Handles handles;
    private static boolean missing;
    private static Worn current;

    private GauntletOnBody() {
    }

    private static Handles handles() {
        if (handles == null && !missing) {
            try {
                ClassLoader loader = GauntletOnBody.class.getClassLoader();
                Class<?> r = Class.forName(RENDERER, false, loader);
                Class<?> w = Class.forName(WORN, false, loader);
                Class<?> p = Class.forName(POSE, false, loader);
                handles = new Handles(w.getMethod("worn", Player.class), w.getMethod("arm", Player.class, ItemStack.class), w.getMethod("isAny", ItemStack.class),
                        w.getMethod("isBaby", ItemStack.class),
                        r.getMethod("render", PoseStack.class, MultiBufferSource.class, int.class, int.class, Player.class, ItemDisplayContext.class),
                        r.getMethod("renderHolo", ItemStack.class, PoseStack.class, MultiBufferSource.class, int.class, int.class, Player.class, ItemDisplayContext.class),
                        p.getMethod("veiled", int.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                missing = true;
                SupernaturalBloodlines.LOGGER.warn("Race forms: Infinity's gauntlet renderer is not as expected ({}); bodies of ours do not wear it", e.toString());
            }
        }
        return handles;
    }

    /**
     * Before the copy is drawn: the gauntlet {@code player} wears, taken out of the copy's hands so the copy does not draw it as a held item. Null when there is
     * none to draw (Infinity absent, no gauntlet, the player hidden or veiled by Infinity). Pair with {@link #end}.
     */
    public static Worn begin(Player player, LivingEntity copy) {
        current = null;
        if (copy == null || player.isInvisible() || !ModList.get().isLoaded(MOD) || handles() == null) {
            return null;
        }
        try {
            Handles h = handles;
            if ((boolean) h.veiled().invoke(null, player.getId())) {
                return null;
            }
            ItemStack stack = (ItemStack) h.worn().invoke(null, player);
            if (stack == null || stack.isEmpty()) {
                return null;
            }
            HumanoidArm arm = (HumanoidArm) h.arm().invoke(null, player, stack);
            ItemStack[] kept = new ItemStack[2];
            for (int i = 0; i < 2; i++) {
                EquipmentSlot slot = i == 0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                ItemStack now = copy.getItemBySlot(slot);
                if (!now.isEmpty() && (boolean) h.isAny().invoke(null, now)) {
                    kept[i] = now;
                    copy.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            current = new Worn(player, stack, arm, copy, kept);
            return current;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(copy, e);
            return null;
        }
    }

    /** After the copy is drawn: its hands back as they were. */
    public static void end(Worn worn) {
        current = null;
        if (worn == null) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (worn.kept()[i] != null) {
                worn.copy().setItemSlot(i == 0 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, worn.kept()[i]);
            }
        }
    }

    /** Whether {@code stack} is the gauntlet being drawn worn now: a layer that draws the player's hand items leaves it out. */
    public static boolean wornNow(ItemStack stack) {
        Worn w = current;
        return w != null && stack == w.stack();
    }

    /**
     * After a vanilla humanoid copy is drawn: the gauntlet on its arm part, at {@code pose} (the body's pose stack at the player's feet). False for a copy with no
     * humanoid model (a GeckoLib copy wears it from its hand layer instead).
     */
    public static boolean drawOnHumanoid(Worn worn, PoseStack pose, MultiBufferSource buffers, int light) {
        if (worn == null) {
            return false;
        }
        EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(worn.copy());
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living) || !(living.getModel() instanceof HumanoidModel<?> humanoid)) {
            return false;
        }
        pose.pushPose();
        try {
            ((ArmedModel) humanoid).translateToHand(worn.arm(), pose);
            place(worn, pose, buffers, light);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(worn.copy(), e);
            return false;
        } finally {
            pose.popPose();
        }
    }

    /**
     * From a GeckoLib copy's hand layer, with {@code poses} in the frame of its posed hand bone: the gauntlet on that hand when it is the arm the gauntlet is
     * on. {@code cx}, {@code handY}, {@code cz}, {@code width}: the arm's box in px of the baked frame (y up, the hand end at {@code handY}).
     */
    public static void drawAtGeoHand(LivingEntity copy, boolean left, float cx, float handY, float cz, float width, PoseStack poses, MultiBufferSource buffers,
            int light) {
        Worn worn = current;
        if (worn == null || worn.copy() != copy || (worn.arm() == HumanoidArm.LEFT) != left) {
            return;
        }
        GauntletAnchors.GeoFrame at = GauntletAnchors.geoHand(cx, handY, cz, width, left);
        poses.pushPose();
        try {
            poses.translate(at.x(), at.y(), at.z());
            poses.scale(-at.scale(), -at.scale(), at.scale());
            poses.translate(at.shoulderX(), at.shoulderY(), 0F);
            place(worn, poses, buffers, light);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(copy, e);
        } finally {
            poses.popPose();
        }
    }

    /** Infinity's own placement on the arm part frame, then its renderer (the hologram one for a baby gauntlet), as {@code GauntletLayer.render} does. */
    private static void place(Worn worn, PoseStack pose, MultiBufferSource buffers, int light) throws ReflectiveOperationException {
        GauntletAnchors.Placement at = GauntletAnchors.worn(worn.arm() == HumanoidArm.LEFT);
        pose.translate(at.side(), at.down(), at.forward());
        pose.mulPose(Axis.YP.rotationDegrees(at.turnDegrees()));
        pose.scale(at.scaleX(), at.scaleY(), at.scaleZ());
        pose.translate(at.settleX(), at.settleY(), at.settleZ());
        ItemDisplayContext ctx = worn.arm() == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if ((boolean) handles.isBaby().invoke(null, worn.stack())) {
            handles.holo().invoke(null, worn.stack(), pose, buffers, light, OverlayTexture.NO_OVERLAY, worn.player(), ctx);
        } else {
            handles.render().invoke(null, pose, buffers, light, OverlayTexture.NO_OVERLAY, worn.player(), ctx);
        }
    }

    private static void fail(LivingEntity copy, Throwable e) {
        missing = true;
        handles = null;
        current = null;
        SupernaturalBloodlines.LOGGER.warn("Race forms: drawing Infinity's gauntlet on {} failed ({}); bodies of ours do not wear it from now on", copy.getType(), e.toString());
    }
}
