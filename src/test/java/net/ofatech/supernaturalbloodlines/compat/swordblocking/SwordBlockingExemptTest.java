package net.ofatech.supernaturalbloodlines.compat.swordblocking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
    void emptyStackIsNeverExempt() {
        assertFalse(SwordBlockingExempt.hasOwnUse(ItemStack.EMPTY), "an empty stack cannot have a right-click");
    }

    /** A fake Item subclass that declares {@code use}, like Tensura's SimpleSpearItem. */
    static final class UsesItem extends Item {
        UsesItem() {
            super(new Properties());
        }

        @SuppressWarnings("unused")
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return InteractionResult.PASS;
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