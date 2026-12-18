package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfFurSkin;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Werewolves draws the ears and claws of a werewolf in human form from the numbered texture it keeps ({@code HumanWerewolfLayer}, inside the lambda that
 * {@code render} hands to the werewolf). A player whose human form we draw ({@link WolfHumanDraw}) skips it; otherwise (the race forms part off), when the player has a custom ears colour this gives back our recoloured texture in its place ({@link WolfFurSkin}); with none,
 * or on any failure, the draw is Werewolves' own. {@code @Pseudo}, string target, {@code require = 0}: without Werewolves, or with a renamed lambda, nothing happens;
 * {@code RaceFormsMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = "de.teamlapen.werewolves.client.render.layer.HumanWerewolfLayer", remap = false)
public abstract class WerewolfEarsMixin {
    private static final String LAMBDA = "lambda$render$1(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFLde/teamlapen/werewolves/api/entities/werewolf/IWerewolf;)V";

    @Unique
    private LivingEntity supernaturalbloodlines$drawn;

    @Inject(method = LAMBDA, at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$who(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float a, float b, float c, float d, float e, float f,
                                            @Coerce Object werewolf, CallbackInfo ci) {
        supernaturalbloodlines$drawn = entity;
        // a player's human form is drawn by us on their own bones (WolfHumanDraw); Werewolves' mobs keep this layer
        if (entity instanceof AbstractClientPlayer player && WolfHumanDraw.active(player)) {
            ci.cancel();
        }
    }

    @ModifyArg(method = LAMBDA, at = @At(value = "INVOKE", target = "Lde/teamlapen/werewolves/client/render/layer/HumanWerewolfLayer;coloredCutoutModelCopyLayerRender("
            + "Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFFI)V"), index = 2, require = 0)
    private ResourceLocation supernaturalbloodlines$ears(ResourceLocation own) {
        ResourceLocation fur = supernaturalbloodlines$drawn instanceof AbstractClientPlayer player ? WolfFurSkin.of(player, "HUMAN") : null;
        return fur != null ? fur : own;
    }
}
