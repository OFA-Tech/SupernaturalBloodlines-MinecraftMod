package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.HumanoidModel;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.RowingCopy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A vanilla-model copy of ours in a boat rows: its arms are put on the oars just before the humanoid model is drawn, after every setupAnim (a zombie's raises
 * its arms after vanilla's riding pose). Does nothing unless {@link RowingCopy} is drawing a copy.
 */
@Mixin(AgeableListModel.class)
public abstract class RowingArmsMixin {
    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"), require = 0)
    private void supernaturalbloodlines$row(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour, CallbackInfo ci) {
        if ((Object) this instanceof HumanoidModel<?> humanoid) {
            RowingCopy.pose(humanoid);
        }
    }
}
