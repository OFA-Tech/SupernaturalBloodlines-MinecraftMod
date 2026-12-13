package net.ofatech.supernaturalbloodlines.parts.bosses.item;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/**
 * Peter's reward (R183), an accessory since 2026-12-13: worn in a ring or hand slot they give a werewolf-like the hidden Memory Reading skill ({@link MemoryReading})
 * in Werewolves' human form. They do nothing by themselves, have no uses and no durability, and anyone may wear them; the tooltip tells a player who is no
 * werewolf-like why nothing happens. Claws already in a world keep their id and are this accessory now.
 */
public final class MemoryClawsItem extends Item {
    /** The player reading the tooltip, on the client; none on a server. Set by the client side of the bosses part. */
    private static volatile Supplier<Player> viewer = () -> null;

    public MemoryClawsItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    public static void viewer(Supplier<Player> who) {
        viewer = who == null ? () -> null : who;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.supernaturalbloodlines.memory_claws.tooltip").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.supernaturalbloodlines.memory_claws.tooltip_consent").withStyle(ChatFormatting.GRAY));
        Player p = viewer.get();
        if (p != null && !MemoryReading.werewolfLike(p)) {
            lines.add(Component.translatable("item.supernaturalbloodlines.memory_claws.tooltip_not_you").withStyle(ChatFormatting.RED));
        }
    }
}
