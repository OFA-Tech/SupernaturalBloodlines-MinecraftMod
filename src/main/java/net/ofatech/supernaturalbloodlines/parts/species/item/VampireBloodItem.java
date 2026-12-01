package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;

/**
 * The one bottle of vampire blood (R363): its name says nothing about whose it is, and the source (a kind and a name) lives only in the sealed
 * {@code blood_seal} component. A seal that does not open is common vampire blood.
 */
public final class VampireBloodItem extends BloodDrinkItem {
    public VampireBloodItem(Properties properties) {
        super(properties);
    }

    @Override
    protected BloodSource sourceOf(MinecraftServer server, ItemStack stack) {
        return BloodBottles.sourceOf(server, stack);
    }
}