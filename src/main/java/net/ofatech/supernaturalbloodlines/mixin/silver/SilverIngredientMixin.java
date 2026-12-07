package net.ofatech.supernaturalbloodlines.mixin.silver;

import net.favouriteless.enchanted.common.util.ItemUtils;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverIngredients;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enchanted's rites and spinning wheel compare an ingredient to an item with {@code isSameItemPartial} and their files hold exact item ids, so a silver ingot
 * that AlmostUnified turned into another mod's would never fill {@code werewolves:silver_ingot}. A silver ingot (or nugget) of our silver tags fills a requirement
 * that is one itself. See {@link SilverIngredients#takes}.
 */
@Mixin(ItemUtils.class)
public abstract class SilverIngredientMixin {
    @Inject(method = "isSameItemPartial", at = @At("HEAD"), cancellable = true, require = 0)
    private static void supernaturalbloodlines$silver(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (SilverIngredients.takes(a, b)) {
            cir.setReturnValue(true);
        }
    }
}
