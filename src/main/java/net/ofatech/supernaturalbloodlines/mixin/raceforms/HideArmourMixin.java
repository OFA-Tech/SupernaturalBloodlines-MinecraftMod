package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A slot of a player's look can ask for the armour on its part of the body to stay off (a cosmetic only: the armour still protects). Cancels the draw of one
 * armour piece for a player whose drawn slot with that setting sits on that armour slot. It targets the overload NeoForge's {@code render} calls (the one with
 * the six floats; the six-argument one only forwards to it and is called by nothing), at its head, so the piece's model, trim and glint are all skipped.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HideArmourMixin {
    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$hideArmour(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> model,
                                                   float a, float b, float c, float d, float e, float f, CallbackInfo ci) {
        if (entity instanceof Player player && FormLooks.of(player.getUUID()).map(entry -> entry.hidesArmour(slot)).orElse(false)) {
            ci.cancel();
        }
    }
}
