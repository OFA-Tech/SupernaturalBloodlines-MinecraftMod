package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect;

/**
 * The one bottle of vampire blood (R363): its name says nothing about whose it is, and the source (a kind and a name) lives only in the sealed
 * {@code blood_seal} component. Our own drinkable item, because werewolves cannot drink Vampirism's bottles. What a drink does is decided by
 * {@link BloodBottles} (R364), the same table as every other route.
 */
public final class VampireBloodItem extends Item {
    private static final int DRINK_TICKS = 32;

    public VampireBloodItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // the client is not told the source (R210), so it cannot judge the drink: the server decides and tells the player why
        if (level.isClientSide || !(player instanceof ServerPlayer p)) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }
        Effect effect = BloodBottles.decide(p, BloodBottles.drink(p.server, BloodBottles.sourceOf(p.server, stack)));
        if (!BloodBottleRules.usesUpBottle(effect)) {
            p.displayClientMessage(BloodBottles.refusal(p), true); // the bottle is kept; the drinker is told why, the same for every kind
            return InteractionResultHolder.fail(stack);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer p)) {
            return stack; // the client never drinks: the server decides and sends the result
        }
        var source = BloodBottles.sourceOf(p.server, stack);
        var drink = BloodBottles.drink(p.server, source);
        Effect effect = BloodBottles.decide(p, drink);
        if (!BloodBottleRules.usesUpBottle(effect)) {
            return stack; // not drunk by any other route either; nothing is used up
        }
        BloodBottles.run(p, source, drink, effect);
        return ItemUtils.createFilledResult(stack, p, new ItemStack(Items.GLASS_BOTTLE));
    }
}
