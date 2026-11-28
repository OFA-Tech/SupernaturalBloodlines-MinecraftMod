package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Reflection-based accessor for Accessories API. Call only behind {@code ModList.isLoaded("accessories")}. */
public final class AccessoriesSlots {
    private static final Class<?> CAPABILITY_CLASS;
    private static final Method GET_METHOD;
    private static final Method GET_FIRST_EQUIPPED_METHOD;
    private static final Method IS_EQUIPPED_TAG_METHOD;
    private static final Method SLOT_ENTRY_STACK_METHOD;

    static {
        try {
            CAPABILITY_CLASS = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
            GET_METHOD = CAPABILITY_CLASS.getMethod("get", LivingEntity.class);
            GET_FIRST_EQUIPPED_METHOD = CAPABILITY_CLASS.getMethod("getFirstEquipped", Item.class);
            IS_EQUIPPED_TAG_METHOD = CAPABILITY_CLASS.getMethod("isEquipped", TagKey.class);
            Class<?> slotEntryClass = Class.forName("io.wispforest.accessories.api.slot.SlotEntryReference");
            SLOT_ENTRY_STACK_METHOD = slotEntryClass.getMethod("stack");
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            throw new RuntimeException("Failed to initialize Accessories reflection", e);
        }
    }

    private AccessoriesSlots() {
    }

    public static boolean isEquipped(Player p, Item item) {
        try {
            Object cap = GET_METHOD.invoke(null, p);
            if (cap == null) {
                return false;
            }
            Optional<?> ref = (Optional<?>) GET_FIRST_EQUIPPED_METHOD.invoke(cap, item);
            return ref.isPresent();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isEquipped(Player p, TagKey<Item> tag) {
        try {
            Object cap = GET_METHOD.invoke(null, p);
            if (cap == null) {
                return false;
            }
            return (boolean) IS_EQUIPPED_TAG_METHOD.invoke(cap, tag);
        } catch (Exception e) {
            return false;
        }
    }

    public static Optional<ItemStack> find(Player p, Item item) {
        return find(p, item, s -> true);
    }

    public static Optional<ItemStack> find(Player p, Item item, Predicate<ItemStack> filter) {
        try {
            Object cap = GET_METHOD.invoke(null, p);
            if (cap == null) {
                return Optional.empty();
            }
            Optional<?> ref = (Optional<?>) GET_FIRST_EQUIPPED_METHOD.invoke(cap, item);
            if (ref.isEmpty()) {
                return Optional.empty();
            }
            ItemStack stack = (ItemStack) SLOT_ENTRY_STACK_METHOD.invoke(ref.get());
            return filter.test(stack) ? Optional.of(stack) : Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}