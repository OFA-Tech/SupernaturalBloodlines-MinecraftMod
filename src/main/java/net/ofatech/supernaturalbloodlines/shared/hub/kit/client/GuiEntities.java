package net.ofatech.supernaturalbloodlines.shared.hub.kit.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.core.appearance.GuiSpot;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Screen models that are never placed in the world (the race picker's preview, gallery tiles, the hub's model and their creature copies). A pack's entity culling that
 * hooks {@code EntityRenderDispatcher.render} runs on screen models too and judges them by where they stand: Astran Optimisation 1.0.0 hides any entity 32 blocks from
 * the player or not in front of them, so a model left at 0,0,0 vanished once the player was far from the world's origin (the owner's race picker after a restart,
 * 2026-12-14). These are drawn through their renderer, past the dispatcher's hooks, and stand a block in front of the player ({@link GuiSpot}) for any culling that
 * reads the position later.
 */
public final class GuiEntities {
    private GuiEntities() {
    }

    /** Puts the model a block in front of the local player; the local player itself, and any model when there is no player, stay where they are. */
    public static void inFront(Entity model) {
        var player = Minecraft.getInstance().player;
        if (model == null || player == null || model == player) {
            return;
        }
        double[] at = GuiSpot.inFront(player.getX(), player.getY(), player.getZ(), player.getYRot());
        model.setPos(at[0], at[1], at[2]);
        model.xo = model.xOld = at[0];
        model.yo = model.yOld = at[1];
        model.zo = model.zOld = at[2];
    }

    /** What {@code EntityRenderDispatcher.render} does for a screen model at the origin of {@code pose}, without its hooks, shadow or hitbox. */
    public static void render(Entity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        Vec3 offset = renderer.getRenderOffset(e, partial);
        pose.pushPose();
        try {
            pose.translate(offset.x, offset.y, offset.z);
            renderer.render(e, yaw, partial, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }

    /** Vanilla's {@code InventoryScreen.renderEntityInInventoryFollowsMouse}, drawn through {@link #render} with the model in front of the player. */
    public static void drawFollowingMouse(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, float yOffset, float mouseX, float mouseY, LivingEntity e) {
        drawFollowingMouse(g, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, e, 1f, 1f, 1f);
    }

    /** The Bestiary's silhouette of a creature not yet seen (the colour of {@link #drawFollowingMouse} with a tint). */
    public static final float[] SILHOUETTE = {0.08f, 0.06f, 0.14f};

    /** As above, the model tinted {@code r, g, b} (a silhouette); the colour is reset after, whatever happens. */
    public static void drawFollowingMouse(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, float yOffset, float mouseX, float mouseY, LivingEntity e,
            float r, float gr, float b) {
        inFront(e);
        float cx = (x1 + x2) / 2.0F;
        float cy = (y1 + y2) / 2.0F;
        g.enableScissor(x1, y1, x2, y2);
        float turn = (float) Math.atan((cx - mouseX) / 40.0F);
        float tilt = (float) Math.atan((cy - mouseY) / 40.0F);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(tilt * 20.0F * (float) (Math.PI / 180.0));
        pose.mul(camera);
        float oBody = e.yBodyRot;
        float oYRot = e.getYRot();
        float oXRot = e.getXRot();
        float oHeadO = e.yHeadRotO;
        float oHead = e.yHeadRot;
        e.yBodyRot = 180.0F + turn * 20.0F;
        e.setYRot(180.0F + turn * 40.0F);
        e.setXRot(-tilt * 20.0F);
        e.yHeadRot = e.getYRot();
        e.yHeadRotO = e.getYRot();
        float s = e.getScale();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        g.pose().pushPose();
        try {
            g.pose().translate(cx, cy, 50.0);
            g.pose().scale(scale / s, scale / s, -scale / s);
            Vector3f lift = new Vector3f(0.0F, e.getBbHeight() / 2.0F + yOffset * s, 0.0F);
            g.pose().translate(lift.x, lift.y, lift.z);
            g.pose().mulPose(pose);
            Lighting.setupForEntityInInventory();
            camera.conjugate();
            dispatcher.overrideCameraOrientation(camera);
            dispatcher.setRenderShadow(false);
            g.flush(); // anything queued before is drawn untinted
            RenderSystem.setShaderColor(r, gr, b, 1.0F);
            RenderSystem.runAsFancy(() -> render(e, 0.0F, 1.0F, g.pose(), g.bufferSource(), 15728880));
            g.flush();
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            dispatcher.setRenderShadow(true);
            g.pose().popPose();
            Lighting.setupFor3DItems();
            e.yBodyRot = oBody;
            e.setYRot(oYRot);
            e.setXRot(oXRot);
            e.yHeadRotO = oHeadO;
            e.yHeadRot = oHead;
            g.disableScissor();
        }
    }
}
