package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;

/**
 * A blood item that existed before Vampire Blood (R367): Klaus's Blood and the first release's Hybrid's Blood. It cannot be a registry alias (an alias keeps the
 * stack, and these carry no seal, so the source would be lost). Until it is touched it drinks through the same table with its own source; the first time it is
 * carried, opened in a container, dropped or used on a server, {@link BloodMigration#convert} turns it into Vampire Blood. Hidden from the creative tab and from recipe viewers.
 */
public abstract class LegacyBloodItem extends BloodDrinkItem {
    protected LegacyBloodItem(Properties properties) {
        super(properties);
    }

    /** The source of a stack that carries no seal. */
    protected abstract BloodSource unsealedSource();

    /** Whose blood a stack holds: its seal if it has one, else the item's own source. */
    final BloodSource legacySource(ItemStack stack) {
        return BloodStamp.read(stack).orElseGet(this::unsealedSource);
    }

    @Override
    protected final BloodSource sourceOf(MinecraftServer server, ItemStack stack) {
        return legacySource(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer p)) {
            return;
        }
        var inv = p.getInventory();
        if (slotId >= 0 && slotId < inv.items.size() && inv.items.get(slotId) == stack) {
            inv.items.set(slotId, BloodMigration.convert(stack));
        } else if (inv.offhand.get(0) == stack) {
            inv.offhand.set(0, BloodMigration.convert(stack));
        }
    }
}