package net.ofatech.supernaturalbloodlines.mixin.backpacks;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.shared.supernatural.EatingVeto;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * R612: the feeding upgrade starts the meal itself and finishes it whatever the use-item start event says, so the denials that stop a player's own meal do not
 * reach it. It picks what to eat with {@code isEdible}: a food that is not edible for this player is skipped. Named by string, the class is not on our compile
 * classpath.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper")
public abstract class FeedingUpgradeMixin {
    @Inject(method = "isEdible", at = @At("HEAD"), cancellable = true, require = 0)
    private static void supernaturalbloodlines$veto(ItemStack stack, LivingEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (EatingVeto.denied(player, stack)) {
            cir.setReturnValue(false);
        }
    }
}
