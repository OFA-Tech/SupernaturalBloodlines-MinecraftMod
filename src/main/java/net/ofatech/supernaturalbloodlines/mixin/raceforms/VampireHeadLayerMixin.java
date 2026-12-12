package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.VampireHead;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vampirism's red eyes and fangs are two textures of Steve's face that its head layer draws over every vampire player, so they sit in the fringe of a skin whose
 * eyes are lower. This cancels that draw for players while our pieces layer can draw the same textures fitted to the skin ({@link VampireHead#takesOver}: the
 * layer is installed and Vampirism's attributes were read); anything else it draws, and every other entity, is untouched. It targets the overload with the six
 * floats (the one with an entity argument only forwards to it). {@code @Pseudo}, string target, {@code require = 0}: without Vampirism, or with a renamed method,
 * nothing happens and Vampirism keeps drawing; {@code RaceFormsMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = "de.teamlapen.vampirism.client.renderer.entity.layers.VampirePlayerHeadLayer", remap = false)
public abstract class VampireHeadLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/player/Player;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$fitted(PoseStack pose, MultiBufferSource buffers, int light, Player player, float a, float b, float c, float d, float e, float f,
                                               CallbackInfo ci) {
        if (VampireHead.takesOver(player)) {
            ci.cancel();
        }
    }
}
