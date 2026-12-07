package net.ofatech.supernaturalbloodlines.mixin.backpacks;

import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.ofatech.supernaturalbloodlines.compat.backpacks.Backpacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * R611: the pickup upgrade of a worn or carried backpack. Backpacks listens to the pickup event at normal priority and puts the item in the pack whatever the
 * event says, so our refusal on the event is not enough: it must not start. Named by string, the class is not on our compile classpath.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler")
public abstract class BackpackPickupMixin {
    @Inject(method = "onItemPickup", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$refuseAsh(ItemEntityPickupEvent.Pre event, CallbackInfo ci) {
        if (Backpacks.refusesPickup(event.getPlayer(), event.getItemEntity().getItem())) {
            ci.cancel();
        }
    }
}
