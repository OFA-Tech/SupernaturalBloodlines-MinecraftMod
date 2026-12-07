package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The ring on the arm you see in the first person. One listener for Curios and Accessories alike ({@link Source} says which ring is shown on a hand,
 * toggles included). It runs last and does not take a cancelled event: when another mod or a creature form has drawn the hand itself, the ring is left
 * to it. Vanilla fires the event with the pose stack where the arm will be drawn, so the arm part is set up the way {@code PlayerRenderer.renderHand}
 * will set it up a moment later and the ring is placed from it.
 */
public final class FirstPersonRings {
    /** Which ring item is drawn on a hand of this wearer, with the player's own show/hide toggles already applied. */
    public interface Source {
        Optional<ItemStack> shown(LivingEntity wearer, boolean left);
    }

    private static boolean failed;

    private FirstPersonRings() {
    }

    public static void register(Source source) {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderArmEvent e) -> onArm(e, source));
    }

    private static void onArm(RenderArmEvent e, Source source) {
        AbstractClientPlayer player = e.getPlayer();
        if (failed || player.isInvisible() || player.isSpectator()) {
            return;
        }
        boolean left = e.getArm() == HumanoidArm.LEFT;
        try {
            String ring = source.shown(player, left).map(RingDraw::ringOf).orElse(null);
            if (ring == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
                return;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            model.attackTime = 0f;
            model.crouching = false;
            model.swimAmount = 0f;
            model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
            ModelPart arm = left ? model.leftArm : model.rightArm;
            arm.xRot = 0f;
            RingDraw.draw(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), ring, player.getSkin().model() == PlayerSkin.Model.SLIM, left, arm, false);
        } catch (RuntimeException | LinkageError ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Worn rings: drawing the ring on the first person arm failed ({}); it is not drawn there any more this session", ex.toString());
        }
    }
}
