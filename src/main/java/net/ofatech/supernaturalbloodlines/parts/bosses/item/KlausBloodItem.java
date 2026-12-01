package net.ofatech.supernaturalbloodlines.parts.bosses.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodMigration;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineIndex;

/**
 * Klaus's Blood (R164, R367): now a legacy item. With the species part on it turns into Vampire Blood sealed with Klaus the first time it is touched
 * ({@link BloodMigration}), and until then drinking it runs the same {@link BloodBottles#decide table} as that bottle. With the species part off it behaves
 * as before: it cures werewolf venom, and starts the hybrid transition in Klaus's line for whoever it works on. It records no source on the stack, the source
 * is always Klaus. If his line is dead it only cures. It has no tooltip (R363): nothing on a blood bottle tells what it is.
 */
public final class KlausBloodItem extends Item {
    private static final int DRINK_TICKS = 32;

    public KlausBloodItem(Properties properties) {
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
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof ServerPlayer p && BloodMigration.active()) {
            var inv = p.getInventory();
            if (slotId >= 0 && slotId < inv.items.size() && inv.items.get(slotId) == stack) {
                inv.items.set(slotId, BloodMigration.convert(stack));
            } else if (inv.offhand.get(0) == stack) {
                inv.offhand.set(0, BloodMigration.convert(stack));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer p && BloodMigration.active()) {
            BloodSource source = klaus();
            if (!BloodBottleRules.usesUpBottle(BloodBottles.decide(p, BloodBottles.drink(p.server, source)))) {
                p.displayClientMessage(BloodBottles.refusal(p), true); // kept, with the line every bottle gets
                return InteractionResultHolder.fail(stack);
            }
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || level.getServer() == null) {
            entity.removeEffect(SpeciesRegistries.HYBRID_VENOM);
            return entity instanceof Player p ? ItemUtils.createFilledResult(stack, p, new ItemStack(Items.GLASS_BOTTLE)) : stack;
        }
        BloodSource source = klaus();
        if (BloodMigration.active()) {
            var drink = BloodBottles.drink(player.server, source);
            var effect = BloodBottles.decide(player, drink);
            if (!BloodBottleRules.usesUpBottle(effect)) {
                return stack;
            }
            BloodBottles.run(player, source, drink, effect, true); // his own name, as the item's name says it
            return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
        }
        player.removeEffect(SpeciesRegistries.HYBRID_VENOM);
        if (LineIndex.get(level.getServer()).isDead(NpcOriginal.KLAUS.uuid())) {
            // his line is gone (he died to white oak): the blood still cures, but there is no sire left to turn anyone for
            player.displayClientMessage(Component.translatable(BloodBottles.DEAD_LINE), true);
        } else {
            // a human is marked with vampire blood too and names Klaus its pending sire; whoever the rules refuse (a vampire, cured of venom by it) is only cured
            BloodBottles.apply(player, source, true);
        }
        return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
    }

    private static BloodSource klaus() {
        return new BloodSource(NpcOriginal.KLAUS.uuid(), "Klaus", true, BloodKind.ORIGINAL_HYBRID);
    }
}
