package net.ofatech.supernaturalbloodlines.mixin.backpacks;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.compat.backpacks.Backpacks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * R661: the magnet upgrade never fires the pickup event, so it is asked where it decides whether it may take an item. {@code entity} is the wearer, or null for a
 * placed backpack, which is storage and keeps its magnet. Named by string, the class is not on our compile classpath.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper")
public abstract class MagnetUpgradeMixin {
    @Inject(method = "canNotPickup", at = @At("HEAD"), cancellable = true, require = 0)
    private void supernaturalbloodlines$refuseAsh(Entity pickedUpEntity, @Nullable Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (pickedUpEntity instanceof ItemEntity item && entity instanceof Player p && Backpacks.refusesPickup(p, item.getItem())) {
            cir.setReturnValue(true);
        }
    }
}
