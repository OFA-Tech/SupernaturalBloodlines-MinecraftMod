package net.ofatech.supernaturalbloodlines.compat.swordblocking;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Whether an item has its own right-click that Sword Blocking Mechanics must not turn into a block: its class, or a class of ours or another mod's between it and
 * Minecraft's own (Tensura's {@code IceBladeItem} under {@code TwoHandedSwordItem}), declares {@code use} or {@code getUseAnimation}; or it is in the
 * {@code supernaturalbloodlines:sword_blocking_exempt} tag pack makers can extend. Minecraft's own classes (SwordItem, TieredItem) are not counted, so a plain sword,
 * a plain Tensura sword, the Phoenix Sword and the Valet Pike keep blocking.
 */
public final class SwordBlockingExempt {
    public static final TagKey<Item> EXEMPT_TAG = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "sword_blocking_exempt"));
    /** SBM's tag of the items that block on right-click. */
    public static final ResourceLocation SBM_TAG = ResourceLocation.fromNamespaceAndPath("swordblockingmechanics", "can_perform_sword_blocking");

    private static final Map<Class<?>, Boolean> CACHE = new ConcurrentHashMap<>();

    private SwordBlockingExempt() {
    }

    /** SBM's own tag check, answered for it: {@code stack.is(tag)}, except no for SBM's blocking tag when the item keeps its own right-click. */
    public static boolean keepsTag(ItemStack stack, TagKey<Item> tag) {
        return stack.is(tag) && !(SBM_TAG.equals(tag.location()) && hasOwnUse(stack));
    }

    /** Whether this stack's item should keep its own right-click instead of being turned into a block by SBM. */
    public static boolean hasOwnUse(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(EXEMPT_TAG)) {
            return true;
        }
        return CACHE.computeIfAbsent(stack.getItem().getClass(), SwordBlockingExempt::declaresOverride);
    }

    /** True when the class or a superclass of it outside Minecraft's own packages declares {@code use} or {@code getUseAnimation}. */
    static boolean declaresOverride(Class<?> cls) {
        for (Class<?> c = cls; c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                String name = m.getName();
                if ("use".equals(name) || "getUseAnimation".equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Clears the cache between tests. */
    public static void clearCache() {
        CACHE.clear();
    }
}
