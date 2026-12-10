package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.server.MinecraftServer;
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
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;

/**
 * A bottle of ours that is drunk with the item's own use (werewolves cannot drink Vampirism's bottles): Vampire Blood and the legacy blood items. What a
 * drink does is {@link BloodBottles}' table (R364); a subclass only says whose blood the stack holds. The client is not told the source (R210), so the server
 * decides at the start and again at the end of the drink.
 */
public abstract class BloodDrinkItem extends Item {
    private static final int DRINK_TICKS = 32;

    protected BloodDrinkItem(Properties properties) {
        super(properties);
    }

    /** Whose blood this stack holds, as the drink sees it. */
    protected abstract BloodSource sourceOf(MinecraftServer server, ItemStack stack);

    /** Whether this stack can be drunk at all; one that cannot does nothing and is kept. */
    protected boolean drinkable(ItemStack stack) {
        return true;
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
        if (level.isClientSide || !(player instanceof ServerPlayer p)) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }
        // owner 2026-12-10: every bottle can be drunk, always; one the rules refuse (or a sealed Sire's Blood) is drunk and does nothing
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer p)) {
            return stack;
        }
        BloodSource source = sourceOf(p.server, stack);
        var drink = BloodBottles.drink(p.server, source);
        Effect effect = drinkable(stack) ? BloodBottles.forDrink(p, BloodBottles.decide(p, drink)) : Effect.NO_EFFECT;
        BloodBottles.run(p, drinkable(stack) ? source : null, drink, effect);
        return ItemUtils.createFilledResult(stack, p, new ItemStack(Items.GLASS_BOTTLE));
    }
}