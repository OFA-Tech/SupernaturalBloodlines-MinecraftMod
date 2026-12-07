package net.ofatech.supernaturalbloodlines.mixin.silver;

import net.favouriteless.enchanted.common.util.ItemUtils;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.compat.riteitems.RiteItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enchanted's rites, spinning wheel and kettle compare an ingredient to an item with {@code isSameItemPartial} and their files hold exact item ids, so a silver
 * ingot that AlmostUnified turned into another mod's would never fill {@code werewolves:silver_ingot}, nor another mod's amethyst {@code minecraft:amethyst_shard}.
 * An item of a tag that {@code rite_item_tags} names for the requirement's item fills it (the first argument is what is held, the second what is asked for). The
 * silver was the first entry of that table; the class keeps its name for it. See {@link RiteItems#takes}.
 */
@Mixin(ItemUtils.class)
public abstract class SilverIngredientMixin {
    @Inject(method = "isSameItemPartial", at = @At("HEAD"), cancellable = true, require = 0)
    private static void supernaturalbloodlines$silver(ItemStack a, ItemStack b, CallbackInfoReturnable<Boolean> cir) {
        if (RiteItems.takes(a, b)) {
            cir.setReturnValue(true);
        }
    }
}
