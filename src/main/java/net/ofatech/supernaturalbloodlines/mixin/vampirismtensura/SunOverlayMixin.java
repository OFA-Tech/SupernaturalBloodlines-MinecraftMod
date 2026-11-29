package net.ofatech.supernaturalbloodlines.mixin.vampirismtensura;

import net.minecraft.client.player.LocalPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses Vampirism's yellow sun damage vignette overlay when the player
 * has the Sun Ring equipped or is a Hybrid/Tribrid species.
 */
@Mixin(targets = "de.teamlapen.vampirism.client.gui.overlay.SunOverlay")
public abstract class SunOverlayMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void supernaturalbloodlines$suppressSunOverlay(CallbackInfo ci) {
        try {
            // Access the player field from TextureOverlay (parent of SunOverlay)
            var playerField = this.getClass().getSuperclass().getDeclaredField("player");
            playerField.setAccessible(true);
            Object playerObj = playerField.get(this);
            if (!(playerObj instanceof LocalPlayer player)) return;

            // Check if player has Sun Ring equipped
            boolean hasSunRing = ArtifactItems.isBoundWorn(player, ArtifactItems.SUN_RING.get());

            // Check if player is Hybrid or Tribrid
            var state = BloodlineAccess.get(player);
            Species species = state.species();
            boolean isHybridOrTribrid = species == Species.HYBRID || species == Species.TRIBRID;

            if (hasSunRing || isHybridOrTribrid) {
                ci.cancel();
            }
        } catch (Exception ignored) {
            // If reflection fails, let the original render proceed
        }
    }
}