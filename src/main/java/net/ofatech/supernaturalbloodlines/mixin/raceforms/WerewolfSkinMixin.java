package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfFurSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Werewolves picks the skin texture of a player in its beast and survivalist forms in {@code getTextureLocation(AbstractClientPlayer)} of the two player renderers (the
 * world draw and the first-person arm both ask it). When the player has chosen a fur colour for that form, this gives back our recoloured pattern ({@link WolfFurSkin})
 * in place of the numbered skin; with no colour chosen, or when anything is not as expected, the answer is Werewolves' own. {@code @Pseudo}, string targets,
 * {@code require = 0}: without Werewolves, or with a renamed method, nothing happens; {@code RaceFormsMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = {"de.teamlapen.werewolves.client.render.player.WerewolfPlayerBeastRenderer", "de.teamlapen.werewolves.client.render.player.WerewolfPlayerSurvivalistRenderer"}, remap = false)
public abstract class WerewolfSkinMixin {
    @Inject(method = "getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;", at = @At("RETURN"), cancellable = true, require = 0)
    private void supernaturalbloodlines$fur(AbstractClientPlayer player, CallbackInfoReturnable<ResourceLocation> cir) {
        ResourceLocation fur = WolfFurSkin.of(player, getClass().getSimpleName().contains("Survivalist") ? "SURVIVALIST" : "BEAST");
        if (fur != null) {
            cir.setReturnValue(fur);
        }
    }
}
