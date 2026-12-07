package net.ofatech.supernaturalbloodlines.compat.backpacks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;

/**
 * What a player carries inside a Sophisticated Backpack counts as carried (R660). Backpacks' own slot walk finds every backpack the player has (the pack, the
 * hands, the chest slot, and Curios or Accessories slots when those are loaded), so we do not guess where one can be worn. A backpack inside a backpack is read
 * to {@link #MAX_DEPTH}. A backpack that has no storage id yet has never held anything and is left alone (reading one would give it an id).
 */
final class BackpackCarrier implements Touch.Carrier {
    static final int MAX_DEPTH = 8;

    @Override
    public void forEach(Player p, Consumer<ItemStack> each) {
        PlayerInventoryProvider.get().runOnBackpacks(p, (backpack, handler, identifier, slot) -> {
            read(backpack, each, 0);
            return false;
        });
    }

    @Override
    public List<ItemStack> take(Player p, Predicate<ItemStack> accept) {
        List<ItemStack> taken = new ArrayList<>();
        PlayerInventoryProvider.get().runOnBackpacks(p, (backpack, handler, identifier, slot) -> {
            takeFrom(backpack, accept, taken, 0);
            return false;
        });
        return taken;
    }

    /** {@code fromExistingData} only finds a wrapper that is already cached for this very stack object, which a stack loaded from disk or copied is not, so the wrapper is asked for by id. */
    private static Optional<IBackpackWrapper> wrapperOf(ItemStack backpack) {
        if (!(backpack.getItem() instanceof BackpackItem) || !backpack.has(ModCoreDataComponents.STORAGE_UUID.get())) {
            return Optional.empty();
        }
        return Optional.of(BackpackWrapper.fromStack(backpack));
    }

    private static void read(ItemStack backpack, Consumer<ItemStack> each, int depth) {
        wrapperOf(backpack).ifPresent(wrapper -> {
            InventoryHandler contents = wrapper.getInventoryHandler();
            for (int i = 0; i < contents.getSlots(); i++) {
                ItemStack stack = contents.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                each.accept(stack);
                if (depth < MAX_DEPTH && stack.getItem() instanceof BackpackItem) {
                    read(stack, each, depth + 1);
                }
            }
        });
    }

    private static void takeFrom(ItemStack backpack, Predicate<ItemStack> accept, List<ItemStack> taken, int depth) {
        wrapperOf(backpack).ifPresent(wrapper -> {
            InventoryHandler contents = wrapper.getInventoryHandler();
            for (int i = 0; i < contents.getSlots(); i++) {
                ItemStack stack = contents.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (accept.test(stack)) {
                    ItemStack out = contents.extractItem(i, stack.getCount(), false);
                    if (!out.isEmpty()) {
                        taken.add(out);
                    }
                } else if (depth < MAX_DEPTH && stack.getItem() instanceof BackpackItem) {
                    takeFrom(stack, accept, taken, depth + 1);
                }
            }
        });
    }
}
