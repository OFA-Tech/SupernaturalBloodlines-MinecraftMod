package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.favouriteless.modopedia.util.client.AdvancementHelper;
import net.favouriteless.modopedia.util.common.InventoryUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.client.Toasts;
import net.ofatech.supernaturalbloodlines.core.rite.LoadedRites;
import net.ofatech.supernaturalbloodlines.core.rite.RiteAdvancements;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.book.EnchantedBook;
import net.ofatech.supernaturalbloodlines.shared.hub.RiteLinkRule;
import org.jetbrains.annotations.Nullable;

/**
 * The hub's way to a rite: all of them live in Enchanted's book (plan {@code rites-unlock}), which the player must carry. A rite they have not learned
 * opens its "???" entry. Needs Enchanted and Modopedia; every method says "no book" without them.
 */
public final class RiteLinks {
    public static final String NEEDS_BOOK = "supernaturalbloodlines.hub.launcher.needs_book";

    private RiteLinks() {
    }

    /** Whether Enchanted and Modopedia are both installed: the book is a Modopedia book. */
    public static boolean available() {
        return ModList.get().isLoaded("modopedia") && ModList.get().isLoaded("enchanted");
    }

    /** The Art of Witchcraft is in the inventory or equipped in an Accessories/Curios charm slot. */
    public static boolean hasBook() {
        Minecraft mc = Minecraft.getInstance();
        if (!available() || mc.player == null) return false;
        if (InventoryUtils.hasBook(mc.player, EnchantedBook.BOOK)) return true;
        // Also check Accessories/Curios charm slots via reflection (avoids hard dependency).
        // EnchantedBook.BOOK is a Modopedia book identifier (enchanted:art_of_witchcraft), not an item registry key.
        // The actual item is modopedia:book — use that for slot matching.
        net.minecraft.world.item.ItemStack bookStack = new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("modopedia", "book")));
        if (bookStack.isEmpty()) return false;
        if (net.neoforged.fml.ModList.get().isLoaded("accessories")) {
            try {
                Class<?> capClass = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
                Object cap = capClass.getMethod("get", net.minecraft.world.entity.LivingEntity.class).invoke(null, mc.player);
                if (cap != null) {
                    // Try isEquipped(Item) first
                    try {
                        java.lang.reflect.Method isEquipped = capClass.getMethod("isEquipped", net.minecraft.world.item.Item.class);
                        if ((Boolean) isEquipped.invoke(cap, bookStack.getItem())) return true;
                    } catch (NoSuchMethodException ignored) {}
                    // Fallback: iterate all equipped stacks and match by registry name
                    try {
                        java.lang.reflect.Method getAllEquipped = capClass.getMethod("getAllEquipped");
                        @SuppressWarnings("unchecked")
                        java.util.List<Object> refs = (java.util.List<Object>) getAllEquipped.invoke(cap);
                        if (refs != null) {
                            Class<?> refClass = Class.forName("io.wispforest.accessories.api.slot.SlotEntryReference");
                            java.lang.reflect.Method stackMethod = refClass.getMethod("stack");
                            for (Object ref : refs) {
                                net.minecraft.world.item.ItemStack slotStack = (net.minecraft.world.item.ItemStack) stackMethod.invoke(ref);
                                if (slotStack != null && !slotStack.isEmpty()
                                        && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(slotStack.getItem())
                                                .equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("modopedia", "book"))) {
                                    return true;
                                }
                            }
                        }
                    } catch (NoSuchMethodException ignored) {}
                }
            } catch (Exception ignored) {}
        }
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            try {
                Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Object invCap = curiosApi.getMethod("getCuriosInventory", net.minecraft.world.entity.LivingEntity.class).invoke(null, mc.player);
                if (invCap instanceof java.util.Optional<?> opt && opt.isPresent()) {
                    Object handler = opt.get();
                    java.util.Map<?, ?> curios = (java.util.Map<?, ?>) handler.getClass().getMethod("getCurios").invoke(handler);
                    for (Object entry : curios.values()) {
                        Object stacks = entry.getClass().getMethod("getStacks").invoke(entry);
                        int slots = (Integer) stacks.getClass().getMethod("getSlots").invoke(stacks);
                        for (int i = 0; i < slots; i++) {
                            net.minecraft.world.item.ItemStack slotStack = (net.minecraft.world.item.ItemStack) stacks.getClass().getMethod("getStackInSlot", int.class).invoke(stacks, i);
                            if (net.minecraft.world.item.ItemStack.isSameItem(slotStack, bookStack)) return true;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    /**
     * Whether the player has learned the rite, as the book itself sees it (the client's advancements). A rite that is not gated is known, and so is one
     * that is not loaded: its entry shows the book's "switched off" note, never a "???" for a rite that is not there.
     */
    public static boolean known(String rite) {
        Minecraft mc = Minecraft.getInstance();
        if (!available() || mc.getConnection() == null || mc.level == null
                || !LoadedRites.presentOnClient(mc.level.registryAccess(), rite)) {
            return true;
        }
        return AdvancementHelper.hasAdvancement(ResourceLocation.parse(RiteAdvancements.known(rite)));
    }

    /** Why a link to a rite cannot be used now, or null when it can (the book is carried). */
    @Nullable
    public static Component blocked() {
        return hasBook() ? null : Component.translatable(NEEDS_BOOK);
    }

    /** The tooltip of a button that opens a rite: why it cannot be used (no book), or that the rite is still sealed, or {@code normal}. */
    @Nullable
    public static Component tip(String rite, @Nullable Component normal) {
        return switch (decide(rite)) {
            case NEED_BOOK -> Component.translatable(NEEDS_BOOK);
            case SEALED -> Component.translatable("supernaturalbloodlines.rites.sealed_tip");
            case ENTRY -> normal;
        };
    }

    /** What a link does now. */
    public static RiteLinkRule.Open decide(String rite) {
        return RiteLinkRule.decide(hasBook(), RiteUnlockTable.isGated(rite), known(rite));
    }

    /** Opens the book at the rite ({@code rite} is its path or its id), or its "???" entry when it is not learned; nothing without the book. */
    public static void open(String rite) {
        String path = rite.substring(rite.indexOf(':') + 1);
        switch (decide(path)) {
            case NEED_BOOK -> { // with no book (or no Enchanted/Modopedia) the book's class is never loaded
                // the toast fades after a few seconds, so the line also goes to chat
                Toasts.tell(Component.translatable(NEEDS_BOOK));
                if (Minecraft.getInstance().player != null) {
                    Minecraft.getInstance().player.displayClientMessage(Component.translatable(NEEDS_BOOK), false);
                }
            }
            case ENTRY -> EnchantedBook.openRite(path);
            case SEALED -> EnchantedBook.openEntry(RiteAdvancements.sealedEntry(path));
        }
    }
}
