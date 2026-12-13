package net.ofatech.supernaturalbloodlines.mixin.swordblocking;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.compat.swordblocking.SwordBlockingExempt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sword Blocking Mechanics intercepts right-click before the item's own {@code use()} runs and turns every tagged sword into a block, even when the sword has
 * its own ability (Tensura spears, Ice Blade, Meat Crusher, etc.). This cancels SBM's interception at HEAD when the held item has its own right-click behaviour
 * ({@link SwordBlockingExempt#hasOwnUse}), so the item's ability runs instead. Plain vanilla swords are not exempt and keep blocking. {@code @Pseudo}, string
 * target, {@code require = 0}: without SBM nothing happens; {@code SwordBlockingMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = "fuzs.swordblockingmechanics.handler.SwordBlockingHandler", remap = false)
public abstract class SwordBlockingHandlerMixin {
    @Inject(method = "onUseItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/InteractionHand;)L" +
            "fuzs/puzzleslib/api/event/v1/core/EventResultHolder;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void supernaturalbloodlines$swordAbilityWins(Player player, Level level, InteractionHand hand, CallbackInfoReturnable<?> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (SwordBlockingExempt.hasOwnUse(stack)) {
            cir.setReturnValue(null);
        }
    }
}