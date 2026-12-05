package net.ofatech.supernaturalbloodlines.shared.spirit;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;

/** A pact with one Greater Spirit (R374). It does nothing by itself; six of them forge the Hero Egg. Names no other mod's class, so it stays registered. */
public final class SpiritContractItem extends Item {
    private final Spirit spirit;

    public SpiritContractItem(Spirit spirit, Properties properties) {
        super(properties);
        this.spirit = spirit;
    }

    public Spirit spirit() {
        return spirit;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip"));
    }
}
