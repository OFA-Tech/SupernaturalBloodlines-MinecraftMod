package net.ofatech.supernaturalbloodlines.compat.swordblocking;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Detects whether an item has its own right-click behaviour that Sword Blocking Mechanics should not override.
 * An item is exempt when it overrides {@code Item#use} or {@code getUseAnimation} (checked by reflection on
 * declared methods, cached per {@link Item}), or when it is in the {@code supernaturalbloodlines:sword_blocking_exempt}
 * tag that pack makers can extend. Plain vanilla swords keep blocking.
 */
public final class SwordBlockingExempt {
    public static final TagKey<Item> EXEMPT_TAG = TagKey.create(BuiltInRegistries.ITEM.key(),
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "sword_blocking_exempt"));

    private static final Map<Class<?>, Boolean> CACHE = new ConcurrentHashMap<>();

    private SwordBlockingExempt() {
    }

    /** Whether this stack's item should keep its own right-click instead of being turned into a block by SBM. */
    public static boolean hasOwnUse(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(EXEMPT_TAG)) {
            return true;
        }
        Item item = stack.getItem();
        Class<?> cls = item.getClass();
        Boolean cached = CACHE.get(cls);
        if (cached != null) {
            return cached;
        }
        boolean exempt = declaresOverride(cls);
        CACHE.put(cls, exempt);
        return exempt;
    }

    /** True when the item's class (not Item itself) declares {@code use} or {@code getUseAnimation}. */
    static boolean declaresOverride(Class<?> cls) {
        for (Method m : cls.getDeclaredMethods()) {
            String name = m.getName();
            if ("use".equals(name) || "getUseAnimation".equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Clears the cache between tests. */
    public static void clearCache() {
        CACHE.clear();
    }
}