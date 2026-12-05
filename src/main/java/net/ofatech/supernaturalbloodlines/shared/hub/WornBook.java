package net.ofatech.supernaturalbloodlines.shared.hub;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The Art of Witchcraft worn in a charm slot (R356): only that book counts and only it may be put there. The book is a Modopedia book item whose
 * {@code modopedia:book} data component names the book; both are read through the registries, so no class of Modopedia is linked.
 */
public final class WornBook {
    public static final ResourceLocation ITEM = ResourceLocation.fromNamespaceAndPath("modopedia", "book");
    public static final ResourceLocation BOOK_ID = ResourceLocation.fromNamespaceAndPath("enchanted", "art_of_witchcraft");

    private WornBook() {
    }

    /** Whether an item with this id and this book component is the Art of Witchcraft. */
    public static boolean isTheBook(ResourceLocation item, @Nullable Object component) {
        return ITEM.equals(item) && BOOK_ID.equals(component);
    }

    public static boolean isModopediaBook(ResourceLocation item) {
        return ITEM.equals(item);
    }

    public static boolean isTheBook(ItemStack stack) {
        if (stack.isEmpty() || !isModopediaBook(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
            return false;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ITEM);
        return type != null && isTheBook(ITEM, stack.get(type));
    }

    /** A Modopedia book that is not the Art of Witchcraft: the charm slot refuses it. */
    public static boolean isAnotherBook(ItemStack stack) {
        return !stack.isEmpty() && isModopediaBook(BuiltInRegistries.ITEM.getKey(stack.getItem())) && !isTheBook(stack);
    }
}
