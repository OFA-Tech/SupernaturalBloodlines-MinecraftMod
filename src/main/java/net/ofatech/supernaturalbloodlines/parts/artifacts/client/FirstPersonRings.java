package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import net.ofatech.supernaturalbloodlines.shared.raceform.CopyRings;
import org.jetbrains.annotations.Nullable;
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

        /** The bracelet drawn on this wrist (the bracelet or wrist slot), toggles applied. */
        default Optional<ItemStack> bracelet(LivingEntity wearer, boolean left) {
            return Optional.empty();
        }
    }

    private static boolean failed;
    private static boolean copyFailed;
    private static final java.util.List<Source> SOURCES = new java.util.concurrent.CopyOnWriteArrayList<>();

    private FirstPersonRings() {
    }

    public static void register(Source source) {
        if (SOURCES.isEmpty()) {
            CopyRings.register(FirstPersonRings::paintOnCopy);
        }
        boolean first = SOURCES.isEmpty();
        SOURCES.add(source);
        if (first) {
            // one listener for every source: it draws the first ring any of them shows on the hand, so two inventories never put two rings on one finger
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FirstPersonRings::onArm);
        }
    }

    /** The ring any source shows on this hand of the wearer, or null. */
    @Nullable
    private static ItemStack shown(LivingEntity wearer, boolean left) {
        for (Source source : SOURCES) {
            Optional<ItemStack> ring = source.shown(wearer, left).filter(s -> RingDraw.ringOf(s) != null);
            if (ring.isPresent()) {
                return ring.get();
            }
        }
        return null;
    }

    /** The bracelet any source shows on this wrist of the wearer, or null. */
    @Nullable
    private static ItemStack bracelet(LivingEntity wearer, boolean left) {
        for (Source source : SOURCES) {
            Optional<ItemStack> bracelet = source.bracelet(wearer, left).filter(s -> RingDraw.braceletOf(s) != null);
            if (bracelet.isPresent()) {
                return bracelet.get();
            }
        }
        return null;
    }

    /**
     * The ring on the hand of a creature copy that stands in the player's place, in the first person and the third: the race forms part places it
     * ({@link CopyRings}), this says which ring and draws it, as wide as the creature's arm is.
     */
    private static void paintOnCopy(Player wearer, boolean left, ArmBox arm, boolean armored, PoseStack poses, MultiBufferSource buffers, int light) {
        if (copyFailed || wearer.isInvisible() || wearer.isSpectator()) {
            return;
        }
        try {
            ItemStack ring = shown(wearer, left);
            if (ring != null) {
                RingDraw.drawAt(poses, buffers, light, ring, false, left, RingPose.onCreature(arm.width(), arm.depth()));
            }
        } catch (RuntimeException | LinkageError ex) {
            copyFailed = true;
            SupernaturalBloodlines.LOGGER.warn("Worn rings: drawing the ring on a creature's hand failed ({}); it is not drawn there any more this session", ex.toString());
        }
    }

    private static void onArm(RenderArmEvent e) {
        AbstractClientPlayer player = e.getPlayer();
        if (failed || player.isInvisible() || player.isSpectator()) {
            return;
        }
        boolean left = e.getArm() == HumanoidArm.LEFT;
        try {
            ItemStack ring = shown(player, left);
            ItemStack bracelet = bracelet(player, left);
            if ((ring == null && bracelet == null) || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
                return;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            model.attackTime = 0f;
            model.crouching = false;
            model.swimAmount = 0f;
            model.setupAnim(player, 0f, 0f, 0f, 0f, 0f);
            ModelPart arm = left ? model.leftArm : model.rightArm;
            arm.xRot = 0f;
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            if (ring != null) {
                RingDraw.draw(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), ring, slim, left, arm);
            }
            if (bracelet != null) {
                RingDraw.drawBracelet(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), bracelet, slim, left, arm);
            }
        } catch (RuntimeException | LinkageError ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Worn rings: drawing the ring on the first person arm failed ({}); it is not drawn there any more this session", ex.toString());
        }
    }
}
