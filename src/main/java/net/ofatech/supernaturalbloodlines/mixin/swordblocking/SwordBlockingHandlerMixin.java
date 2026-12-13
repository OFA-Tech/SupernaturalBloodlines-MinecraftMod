package net.ofatech.supernaturalbloodlines.mixin.swordblocking;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.compat.swordblocking.SwordBlockingExempt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sword Blocking Mechanics turns every item of its {@code can_perform_sword_blocking} tag into a block on right-click, before the item's own {@code use()} runs, even
 * when the sword has its own ability (Tensura's Ice Blade, Meat Crusher, Spatial Blade). Its handler asks that tag in four places: starting the block
 * ({@code onUseItem}), the block's use duration ({@code onUseItemStart}), the parry on release ({@code onUseItemStop}) and "is blocking now"
 * ({@code isActiveItemStackBlocking}, which its damage, knockback, pose and slowdown read). Here each of those tag checks answers no for an item with its own right-click
 * ({@link SwordBlockingExempt#keepsTag}), so SBM itself goes down its own "not a blocking sword" path and returns its own pass result: no type of SBM or
 * puzzleslib is named here and nothing is returned in its place. {@code @Pseudo}, string target, {@code require = 0}: without SBM nothing happens;
 * {@code SwordBlockingMixinPlugin#postApply} logs when the hook did not land.
 */
@Pseudo
@Mixin(targets = "fuzs.swordblockingmechanics.handler.SwordBlockingHandler", remap = false)
public abstract class SwordBlockingHandlerMixin {
    @Redirect(method = {"onUseItem", "onUseItemStart", "onUseItemStop", "isActiveItemStackBlocking"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private static boolean supernaturalbloodlines$swordAbilityWins(ItemStack stack, TagKey<Item> tag) {
        return SwordBlockingExempt.keepsTag(stack, tag);
    }
}
