package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfEyes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Werewolves draws a werewolf player's glowing eyes with a layer on its beast and survivalist renderers, the eye type a colour of its own. This draws the painted
 * eyes in the rank's colour in its place ({@link WolfEyes#drawForm}) and cancels the layer for players; mobs have a layer of their own that is not touched. When
 * our draw says no, nothing is cancelled. {@code @Pseudo}, string target, {@code require = 0}: without Werewolves, or with a renamed method, nothing happens and
 * Werewolves keeps drawing; {@code RaceFormsMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = "de.teamlapen.werewolves.client.render.layer.WerewolfFaceOverlayLayer", remap = false)
public abstract class WerewolfEyesLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$painted(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float a, float b, float c, float d, float e, float f,
                                                CallbackInfo ci) {
        if (entity instanceof Player player && WolfEyes.drawForm(((RenderLayer<?, ?>) (Object) this).getParentModel(), pose, buffers, light, player)) {
            ci.cancel();
        }
    }
}
