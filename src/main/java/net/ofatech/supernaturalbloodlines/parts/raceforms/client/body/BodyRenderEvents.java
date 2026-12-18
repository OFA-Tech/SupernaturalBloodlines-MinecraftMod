package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import java.util.Optional;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.compat.render.GauntletOnBody;
import net.ofatech.supernaturalbloodlines.core.mimicry.HeldSpotDefault;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.FirstPass;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.ModelBodies;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Draws the creature copy, or a body of ours, in a player's place. {@code RenderPlayerEvent.Pre} fires before the player model is touched (and for an invisible
 * player too); when the player has a body it is cancelled and the body is drawn on a copy of the pose stack, so a draw that throws can leave nothing unbalanced
 * behind. A creature copy is multiplied by the race's tint and resized by its scale. Any exception ends in one warning and the player is drawn as themselves
 * from then on.
 */
public final class BodyRenderEvents {
    private BodyRenderEvents() {
    }

    /** True while the greyed skin is being drawn, so the render event it fires again passes through. The render thread only. */
    private static boolean greying;

    /** Set by a creature arm that threw: the player's own arm is drawn from then on. */
    private static boolean armFailed;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BodyRenderEvents::onRender);
        NeoForge.EVENT_BUS.addListener(BodyRenderEvents::onArm);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            BodyRender.clearAll();
            GreySkins.clear();
            FaceMasks.clear();
            HairPaint.clear();
            VampireMasks.clear();
            net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures.clear();
            FaceViews.clear();
            FaceMaps.clear();
        });
    }

    /**
     * A first-person animation mod (PlayerAnimator, under Better Combat's swings) draws the camera's own player in the world with the camera marked detached
     * while it stays first person: a whole creature drawn there has the camera inside it (a flat grey screen). Left to that mod, which draws the player model.
     */
    private static boolean forcedIntoView(Player player) {
        Minecraft mc = Minecraft.getInstance();
        return FirstPass.forcedIntoView(mc.getCameraEntity() == player, mc.options.getCameraType().isFirstPerson(), mc.gameRenderer.getMainCamera().isDetached());
    }

    private static void onRender(RenderPlayerEvent.Pre e) {
        Player player = e.getEntity();
        if (player.isSpectator() || greying || forcedIntoView(player) || RollFollow.fallBack(player)) {
            return;
        }
        FormLooks.Entry entry = FormLooks.of(player.getUUID()).orElse(null);
        if (entry != null && entry.model().isPresent() && entry.look() != null && player instanceof AbstractClientPlayer client) {
            try {
                PoseStack upright = uncrouched(e, player);
                if (ModelBodies.draw(entry.model().get(), entry.look(), entry.choices(), client, e.getPartialTick(), upright, e.getMultiBufferSource(), e.getPackedLight())) {
                    e.setCanceled(true);
                    drawHeld(player, entry, e, client, upright);
                    return;
                }
            } catch (RuntimeException | LinkageError ex) {
                FormLooks.clear(player.getUUID());
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the body {} failed ({}); the race wears pieces", entry.model().get(), ex.toString());
                return;
            }
        }
        LivingEntity copy = BodyRender.copyOf(player.getUUID()).orElse(null);
        if (copy == null) {
            if (entry != null && entry.grey() > 0f && !greying && player instanceof AbstractClientPlayer client) {
                drawGrey(client, entry, e);
            }
            return;
        }
        try {
            MimicView held = player.getData(MimicSaved.VIEW);
            if (held.active()) {
                BodyEquipment.mirror(player, copy);
            }
            LookAssets.HeldSpot spot = held.active() ? mimicSpot(held) : entry != null && entry.look() != null ? entry.look().held().orElse(null) : null;
            CopyHands.Held hands = CopyHands.prepare(player, copy, spot);
            PoseMirror.copy(player, copy, e.getPartialTick());
            PoseStack own = uncrouched(e, player);
            net.minecraft.client.model.HumanoidModel<?> humanoid = bendIfHumanoid(copy, player);
            MultiBufferSource buffers = e.getMultiBufferSource();
            float scale = entry != null && entry.look() != null && !held.active() ? entry.look().scale() * FormLooks.bodyScale(player) : 1f;
            if (player instanceof AbstractClientPlayer client) {
                RollFollow.applyAround(own, client, copy, e.getPartialTick(), scale);
                if (humanoid == null) {
                    // a GeckoLib creature plays its own clips: it braces as one piece while blocking
                    BlockFollow.braceAround(own, client, copy, e.getPartialTick(), scale);
                }
            }
            if (entry != null && entry.look() != null && !held.active()) {
                if (scale != 1f) {
                    own.scale(scale, scale, scale);
                }
                if (entry.look().tint() != Tint.NONE) {
                    buffers = new TintedBuffers(buffers, entry.look().tint());
                }
            }
            CopyHands.begin(player, copy, hands, spot, e.getMultiBufferSource());
            // a vanilla humanoid copy holds its guarding arm in the block pose while blocking
            net.minecraft.client.model.HumanoidModel.ArmPose[] arms = humanoid == null ? null : BlockFollow.pose(humanoid, player);
            // Infinity's worn gauntlet: out of the copy's hands for the draw, worn from the copy's hand layer (its arm part or GeckoLib hand bone) during it
            GauntletOnBody.Worn gauntlet = GauntletOnBody.begin(player, copy);
            if (humanoid != null) {
                RowingCopy.begin(player, e.getPartialTick());
            }
            try {
                if (net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.dummyIds().contains(player.getUUID())) {
                    // a screen model's copy: past the dispatcher's hooks, as the model itself (a pack's entity culling hid it)
                    net.ofatech.supernaturalbloodlines.shared.hub.kit.client.GuiEntities.render(copy, copy.getYRot(), e.getPartialTick(), own, buffers, e.getPackedLight());
                } else {
                    Minecraft.getInstance().getEntityRenderDispatcher().render(copy, 0, 0, 0, copy.getYRot(), e.getPartialTick(), own, buffers, e.getPackedLight());
                }
            } finally {
                if (arms != null) {
                    BlockFollow.restore(humanoid, arms);
                }
                CopyHands.end();
                GauntletOnBody.end(gauntlet);
                RowingCopy.end();
                PoseMirror.release(copy);
            }
            e.setCanceled(true);
            Form form = player.getData(RaceFormSaved.VIEW).form();
            if (hands != CopyHands.Held.SPOT) {
                return;
            }
            if (held.active()) {
                if (spot != null) {
                    HeldItemSpot.draw(player, spot, uncrouched(e, player), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick());
                }
            } else if (form == Form.TRUE) {
                drawHeld(player, entry, e, null, uncrouched(e, player));
            }
        } catch (RuntimeException | LinkageError ex) {
            PoseMirror.release(copy);
            BodyRender.drawFailed(player.getUUID(), ex);
        }
    }

    /**
     * The player's own model once more, on a copy of the pose stack, with the renderer given the greyed copy of the skin; the event it fires again is let
     * through ({@link #greying}). A skin that cannot be greyed leaves the event alone and the player is drawn as they are.
     */
    private static void drawGrey(AbstractClientPlayer player, FormLooks.Entry entry, RenderPlayerEvent.Pre e) {
        ResourceLocation skin = player.getSkin().texture();
        Optional<ResourceLocation> grey = GreySkins.of(skin, entry.grey(), entry.look().tint());
        if (grey.isEmpty()) {
            return;
        }
        e.setCanceled(true);
        PoseStack own = new PoseStack();
        own.last().pose().set(e.getPoseStack().last().pose());
        own.last().normal().set(e.getPoseStack().last().normal());
        greying = true;
        try {
            e.getRenderer().render(player, player.getYRot(), e.getPartialTick(), own, new GreyBuffers(e.getMultiBufferSource(), skin, grey.get()), e.getPackedLight());
        } catch (RuntimeException | LinkageError ex) {
            FormLooks.clear(player.getUUID());
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the greyed skin failed ({}); the player is drawn as they are", ex.toString());
        } finally {
            greying = false;
        }
    }

    /** The arm seen from the first person: the same grey skin. */
    private static void onArm(RenderArmEvent e) {
        AbstractClientPlayer player = e.getPlayer();
        FormLooks.Entry entry = FormLooks.of(player.getUUID()).orElse(null);
        if (!greying && copyArm(e, player, entry)) {
            return;
        }
        if (!greying && entry != null && WolfHumanDraw.active(player) && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer own) {
            // Werewolves' human form: the claws on the arm the vanilla draw is about to show, posed as it poses it
            FirstPersonHand.prepare(own.getModel(), player);
            net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PiecesLayer.drawArm(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), player,
                    e.getArm() == HumanoidArm.RIGHT);
            return;
        }
        if (entry == null || entry.grey() <= 0f || greying || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        ResourceLocation skin = player.getSkin().texture();
        Optional<ResourceLocation> grey = GreySkins.of(skin, entry.grey(), entry.look().tint());
        if (grey.isEmpty()) {
            return;
        }
        e.setCanceled(true);
        MultiBufferSource buffers = new GreyBuffers(e.getMultiBufferSource(), skin, grey.get());
        // other mods (first-person arm mods) fire RenderArmEvent again from renderRightHand/LeftHand: guard against re-entry
        greying = true;
        try {
            if (e.getArm() == HumanoidArm.RIGHT) {
                renderer.renderRightHand(e.getPoseStack(), buffers, e.getPackedLight(), player);
            } else {
                renderer.renderLeftHand(e.getPoseStack(), buffers, e.getPackedLight(), player);
            }
            // the event is cancelled here, so the ring listener never sees this arm
            FirstPersonHand.ring(e, player, e.getArm() == HumanoidArm.RIGHT ? renderer.getModel().rightArm : renderer.getModel().leftArm);
        } catch (RuntimeException | LinkageError ex) {
            FormLooks.clear(player.getUUID());
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the greyed arm failed ({}); the arm is drawn as it is", ex.toString());
        } finally {
            greying = false;
        }
    }

    /** The arm of a creature copy in the first person ({@link FirstPersonHand}); the same re-entry guard as the grey arm. False when the player has no copy. */
    private static boolean copyArm(RenderArmEvent e, AbstractClientPlayer player, FormLooks.Entry entry) {
        LivingEntity copy = armFailed ? null : BodyRender.copyOf(player.getUUID()).orElse(null);
        if (copy == null) {
            return false;
        }
        boolean mimic = player.getData(MimicSaved.VIEW).active();
        int tint = entry != null && entry.look() != null && !mimic ? entry.look().tint() : Tint.NONE;
        greying = true;
        try {
            if (FirstPersonHand.draw(e, player, copy, tint)) {
                e.setCanceled(true);
            }
        } catch (RuntimeException | LinkageError ex) {
            armFailed = true;
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Race forms: drawing the creature's arm failed ({}); the arm is drawn as it is", ex.toString());
        } finally {
            greying = false;
        }
        return true;
    }

    /** The item of a form of Mimicry with no spot of its own: in front of the body at about half its height, as big as the creature allows. */
    private static LookAssets.HeldSpot mimicSpot(MimicView view) {
        if (view.dims().isEmpty()) {
            return null;
        }
        Dims box = view.dims().get();
        float[] s = HeldSpotDefault.of(box);
        return new LookAssets.HeldSpot(HeldSpots.Anchor.BODY, s[0] / box.width(), s[1] / box.height(), s[2] / box.width(), 0.0F, s[3], 1.0F, 0.25F, false);
    }

    /** The item of a form that is drawn as a body of ours or as the player with a spot on the body: in the mouth of the body when its look says so, else on it. */
    private static void drawHeld(Player player, FormLooks.Entry entry, RenderPlayerEvent.Pre e, AbstractClientPlayer client, PoseStack pose) {
        if (entry == null || entry.look() == null || entry.look().held().isEmpty()) {
            return;
        }
        LookAssets.HeldSpot spot = entry.look().held().get();
        if (client != null && entry.model().isPresent()
                && ModelBodies.drawHeld(entry.model().get(), entry.look(), spot, client, e.getPartialTick(), pose, e.getMultiBufferSource(), e.getPackedLight())) {
            return;
        }
        HeldItemSpot.draw(player, spot, pose, e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick());
    }

    /**
     * A copy of the event's pose stack with the player renderer's crouch drop given back. The dispatcher moves a crouching player down by the player renderer's render
     * offset before the event fires; a body drawn in the player's place from that stack sank into the floor by it, and it has no crouch of its own that would account for
     * the drop (a GeckoLib creature plays no sneak clip, our bodies have none). The body's own renderer applies its own offset when it is drawn.
     */
    private static PoseStack uncrouched(RenderPlayerEvent.Pre e, Player player) {
        PoseStack own = new PoseStack();
        own.last().pose().set(e.getPoseStack().last().pose());
        own.last().normal().set(e.getPoseStack().last().normal());
        if (player instanceof AbstractClientPlayer client) {
            net.minecraft.world.phys.Vec3 drop = e.getRenderer().getRenderOffset(client, e.getPartialTick());
            double[] back = net.ofatech.supernaturalbloodlines.core.raceform.CrouchOffset.undo(drop.x, drop.y, drop.z);
            own.translate(back[0], back[1], back[2]);
        }
        return own;
    }

    /**
     * A creature copy that is a vanilla humanoid model (a zombie, a skeleton, a piglin) bends as a crouching player does; a GeckoLib creature plays its own clips. The
     * humanoid model, or null for any other copy.
     */
    private static net.minecraft.client.model.HumanoidModel<?> bendIfHumanoid(LivingEntity copy, Player player) {
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> living
                && living.getModel() instanceof net.minecraft.client.model.HumanoidModel<?> humanoid) {
            humanoid.crouching = player.isCrouching();
            return humanoid;
        }
        return null;
    }
}
