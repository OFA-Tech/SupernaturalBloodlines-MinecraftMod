package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Reflection-based accessor for Accessories API. Call only behind {@code ModList.isLoaded("accessories")}.
 * {@code AccessoriesCapability.getEquipped(Predicate)} lists every match (so a ring that fails the filter does not hide another), and the
 * stack is read through its {@code SlotReference.getStack()}: the one in the slot, so a change to it (a ring's charge) is kept.
 */
public final class AccessoriesSlots {
    private static final Method GET_METHOD;
    private static final Method GET_EQUIPPED_METHOD;
    private static final Method ENTRY_REFERENCE_METHOD;
    private static final Method ENTRY_STACK_METHOD;
    private static final Method REFERENCE_GET_STACK_METHOD;
    private static boolean warned;

    static {
        try {
            Class<?> capability = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
            GET_METHOD = capability.getMethod("get", LivingEntity.class);
            GET_EQUIPPED_METHOD = capability.getMethod("getEquipped", Predicate.class);
            Class<?> entry = Class.forName("io.wispforest.accessories.api.slot.SlotEntryReference");
            ENTRY_REFERENCE_METHOD = entry.getMethod("reference");
            ENTRY_STACK_METHOD = entry.getMethod("stack");
            REFERENCE_GET_STACK_METHOD = Class.forName("io.wispforest.accessories.api.slot.SlotReference").getMethod("getStack");
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new RuntimeException("Failed to initialize Accessories reflection", e);
        }
    }

    private AccessoriesSlots() {
    }

    public static boolean isEquipped(Player p, Item item) {
        return find(p, item).isPresent();
    }

    public static boolean isEquipped(Player p, TagKey<Item> tag) {
        return first(p, s -> s.is(tag)).isPresent();
    }

    public static Optional<ItemStack> find(Player p, Item item) {
        return find(p, item, s -> true);
    }

    public static Optional<ItemStack> find(Player p, Item item, Predicate<ItemStack> filter) {
        return first(p, s -> s.is(item) && filter.test(s));
    }

    private static Optional<ItemStack> first(Player p, Predicate<ItemStack> match) {
        try {
            Object cap = GET_METHOD.invoke(null, p);
            if (cap == null) {
                return Optional.empty();
            }
            for (Object entry : (List<?>) GET_EQUIPPED_METHOD.invoke(cap, match)) {
                ItemStack live = (ItemStack) REFERENCE_GET_STACK_METHOD.invoke(ENTRY_REFERENCE_METHOD.invoke(entry));
                ItemStack stack = live != null && !live.isEmpty() ? live : (ItemStack) ENTRY_STACK_METHOD.invoke(entry);
                if (match.test(stack)) {
                    return Optional.of(stack);
                }
            }
            return Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) {
                warned = true;
                SupernaturalBloodlines.LOGGER.warn("Accessories lookup failed; artifacts in Accessories slots are not seen", e);
            }
            return Optional.empty();
        }
    }
}
