package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.RollPose;

/**
 * Makes our bodies and creature copies follow the dodge roll of Bosses'Rise ({@code block_factorys_bosses}, the "Dodge Roll" key). That mod poses the vanilla player
 * model's parts while a roll plays ({@code PlayerAnimationHandler}, a GeckoLib clip read in a mixin on {@code HumanoidModel.setupAnim}), so a body of ours or a creature
 * that is drawn instead of the player never sees it. While a roll plays the player model is set up once more and its torso pose is read ({@link RollPose}); the body
 * then turns and moves as one piece the way that torso does. Pieces worn on the player ride the model's own parts and need nothing. The mod is reached by name
 * only: if it is absent, or not as expected, nothing here does anything; if the pose cannot be read while a roll plays, {@link #fallBack} says so and the caller
 * lets the player be drawn as themselves (rolling through that mod's own animation).
 */
public final class RollFollow {
    private static final String MOD = "block_factorys_bosses";
    private static final String HANDLER = "net.unusual.block_factorys_bosses.attachment.entity.PlayerAnimationHandler";

    private record Handles(Method fromPlayer, Method tick, Method current, Method name) {
    }

    private static Handles handles;
    private static boolean missing;
    private static boolean readFailed;

    private RollFollow() {
    }

    private static synchronized Handles handles() {
        if (handles == null && !missing) {
            try {
                Class<?> h = Class.forName(HANDLER);
                Method current = h.getMethod("getCurrentAnimation");
                handles = new Handles(h.getMethod("fromPlayer", Player.class), h.getMethod("getTick"), current, current.getReturnType().getMethod("name"));
            } catch (ReflectiveOperationException | LinkageError e) {
                missing = true;
                SupernaturalBloodlines.LOGGER.warn("Race forms: Bosses'Rise's player animation is not as expected ({}); bodies do not follow its dodge roll", e.toString());
            }
        }
        return handles;
    }

    /** A dodge roll of Bosses'Rise is playing on this player now. */
    public static boolean rolling(Player player) {
        if (!ModList.get().isLoaded(MOD)) {
            return false;
        }
        Handles h = handles();
        if (h == null) {
            return false;
        }
        try {
            Object handler = h.fromPlayer().invoke(null, player);
            if (handler == null || (int) h.tick().invoke(handler) <= 0) {
                return false;
            }
            Object clip = h.current().invoke(handler);
            return clip != null && String.valueOf(h.name().invoke(clip)).startsWith("roll");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            missing = true;
            handles = null;
            SupernaturalBloodlines.LOGGER.warn("Race forms: Bosses'Rise's dodge roll could not be read ({}); bodies do not follow it", e.toString());
            return false;
        }
    }

    /** A roll plays but its pose could not be read: the caller draws the player as themselves. */
    public static boolean fallBack(Player player) {
        return readFailed && rolling(player);
    }

    /** The torso of the player model while the roll plays, empty when no roll plays, or at rest (the first-person camera is not animated by that mod). */
    private static RollPose torso(AbstractClientPlayer player, float partial) {
        if (!rolling(player)) {
            return null;
        }
        try {
            if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
                return null;
            }
            PlayerModel<AbstractClientPlayer> model = renderer.getModel();
            model.attackTime = 0.0F;
            model.riding = false;
            model.crouching = false;
            model.setupAnim(player, 0.0F, 0.0F, player.tickCount + partial, 0.0F, 0.0F);
            RollPose pose = new RollPose(model.body.x, model.body.y, model.body.z, model.body.xRot, model.body.yRot, model.body.zRot);
            return pose.atRest() ? null : pose;
        } catch (RuntimeException | LinkageError e) {
            readFailed = true;
            SupernaturalBloodlines.LOGGER.warn("Race forms: the player model's roll pose could not be read ({}); the player is drawn as themselves while rolling", e.toString());
            return null;
        }
    }

    /**
     * For a body drawn with the pose stack at the player's feet, already turned to the body's yaw ({@code mulPose(YP(180 - yaw))}) and not yet flipped or scaled: moves
     * the stack as the roll moves the player's torso. {@code middle}: the height in blocks of the middle of the body.
     */
    public static void apply(PoseStack pose, AbstractClientPlayer player, float partial, float middle) {
        RollPose torso = torso(player, partial);
        if (torso != null) {
            pose.mulPose(torso.fit(middle));
        }
    }

    /**
     * For a creature copy drawn by the entity renderer dispatcher (which turns the entity to its yaw itself), with the pose stack at the feet: turns to the player's
     * body yaw, moves as {@link #apply} does, and turns back.
     */
    public static void applyAround(PoseStack pose, AbstractClientPlayer player, LivingEntity copy, float partial, float scale) {
        if (!rolling(player)) {
            return;
        }
        float yaw = 180.0F - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        apply(pose, player, partial, copy.getBbHeight() * scale * 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
    }
}
