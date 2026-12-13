package net.ofatech.supernaturalbloodlines.compat.swordblocking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The detection that decides whether an item keeps its own right-click instead of being turned into a block by SBM. */
class SwordBlockingExemptTest {
    @BeforeEach
    void clear() {
        SwordBlockingExempt.clearCache();
    }

    @Test
    void vanillaSwordIsNotExempt() {
        assertFalse(SwordBlockingExempt.declaresOverride(Items.IRON_SWORD.getClass()),
                "a plain sword has no override and should keep blocking");
    }

    @Test
    void itemThatOverridesUseIsExempt() {
        assertTrue(SwordBlockingExempt.declaresOverride(UsesItem.class),
                "an item that declares use() is exempt from blocking");
    }

    @Test
    void itemThatOverridesGetUseAnimationIsExempt() {
        assertTrue(SwordBlockingExempt.declaresOverride(AnimatesItem.class),
                "an item that declares getUseAnimation() is exempt from blocking");
    }

    @Test
    void anOverrideHigherUpTheModsOwnClassesCountsButMinecraftsOwnDoNot() {
        assertTrue(SwordBlockingExempt.declaresOverride(UnderUses.class), "Ice Blade's case: the use() is on a class above the item's own");
        assertFalse(SwordBlockingExempt.declaresOverride(net.minecraft.world.item.SwordItem.class), "SwordItem and TieredItem are Minecraft's: a plain sword blocks");
        assertFalse(SwordBlockingExempt.declaresOverride(PlainSword.class), "the Phoenix Sword's and the pike's case");
    }

    @Test
    void emptyStackIsNeverExempt() {
        assertFalse(SwordBlockingExempt.hasOwnUse(ItemStack.EMPTY), "an empty stack cannot have a right-click");
    }

    /** A fake Item subclass that declares {@code use}, like Tensura's SimpleSpearItem. */
    static final class UsesItem extends Item {
        UsesItem() {
            super(new Properties());
        }

        @SuppressWarnings("unused")
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return InteractionResultHolder.pass(ItemStack.EMPTY);
        }
    }

    /** A subclass of an item with its own use(), declaring nothing itself. */
    static class UnderUses extends UsesItemBase {
    }

    static class UsesItemBase extends Item {
        UsesItemBase() {
            super(new Properties());
        }

        @SuppressWarnings("unused")
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return InteractionResultHolder.pass(ItemStack.EMPTY);
        }
    }

    /** A sword of ours that adds only a tooltip, as the pike does. */
    static final class PlainSword extends net.minecraft.world.item.SwordItem {
        PlainSword() {
            super(net.minecraft.world.item.Tiers.IRON, new Properties());
        }
    }

    /** A fake Item subclass that declares {@code getUseAnimation}, like Tensura's KunaiItem. */
    static final class AnimatesItem extends Item {
        AnimatesItem() {
            super(new Properties());
        }

        @SuppressWarnings("unused")
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BOW;
        }
    }
}