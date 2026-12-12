package net.ofatech.supernaturalbloodlines.mixin.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.DevSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Development only (see docs/mixins.md, "Dev tooling"). Applied by {@code DevShotsMixinPlugin} only when {@code -Dsupernaturalbloodlines.devshots.skin} is set: the
 * local player is drawn with {@link DevSkin}'s low-eyes skin (once it is made), so a dev screenshot can show Vampirism's eyes and our marks on a skin whose eyes
 * are not where Steve's are.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class DevSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 1)
    private void supernaturalbloodlines$devSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        ResourceLocation dev = DevSkin.texture;
        if (dev != null && (Object) this == Minecraft.getInstance().player) {
            PlayerSkin real = cir.getReturnValue();
            cir.setReturnValue(new PlayerSkin(dev, real.textureUrl(), real.capeTexture(), real.elytraTexture(), PlayerSkin.Model.WIDE, real.secure()));
        }
    }
}
