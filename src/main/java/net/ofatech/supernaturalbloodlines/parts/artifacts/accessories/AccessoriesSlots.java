package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/**
 * Reflection-based accessor for Accessories API. Call only behind {@code ModList.isLoaded("accessories")}.
 * {@code AccessoriesCapability.getEquipped(Predicate)} lists every match (so a ring that fails the filter does not hide another), and the
 * stack is read through its {@code SlotReference.getStack()}: the one in the slot, so a change to it (a ring's charge) is kept.
 * Every handle is looked up on its own: on an Accessories build without one, the lookup falls back ({@code getFirstEquipped(Predicate)},
 * the entry's own stack) or finds nothing, with one warning; it never throws.
 */
public final class AccessoriesSlots {
    static final String CAPABILITY = "io.wispforest.accessories.api.AccessoriesCapability";
    static final String ENTRY = "io.wispforest.accessories.api.slot.SlotEntryReference";
    static final String REFERENCE = "io.wispforest.accessories.api.slot.SlotReference";

    /**
     * The reflected handles; any may be null when that build of Accessories lacks it. {@code lookup} is {@code getEquipped(Predicate)} (a list) when
     * {@code listing}, else {@code getFirstEquipped(Predicate)} (one nullable entry).
     */
    record Api(@Nullable Method get, @Nullable Method lookup, boolean listing, @Nullable Method entryReference, @Nullable Method entryStack,
               @Nullable Method referenceGetStack, List<String> missing) {
        boolean usable() {
            return get != null && lookup != null && (entryStack != null || live());
        }

        /** Whether the stack is read live from the slot; without it the entry's own stack is used, which may be a copy. */
        boolean live() {
            return entryReference != null && referenceGetStack != null;
        }

        /** The one startup warning, or null when nothing is missing. */
        @Nullable
        String warning() {
            if (missing.isEmpty()) {
                return null;
            }
            String head = "Accessories API differs from the build this mod was made for (missing: " + String.join(", ", missing) + "); ";
            if (!usable()) {
                return head + "artifacts in Accessories slots are not seen";
            }
            return head + (live() ? "using a fallback" : "using a fallback: a ring's charges may not be kept on this build (the stack read may be a copy)");
        }
    }

    private static final Api API = resolve(CAPABILITY, ENTRY, REFERENCE);
    private static boolean warned;

    static {
        String warning = API.warning();
        if (warning != null) {
            warnOnce(warning, null);
        }
    }

    private AccessoriesSlots() {
    }

    /** Looks up each handle on its own; a missing class or method leaves that handle null and is named in {@link Api#missing}. */
    @VisibleForTesting
    static Api resolve(String capability, String entry, String reference) {
        List<String> missing = new ArrayList<>();
        Class<?> cap = type(capability, missing);
        Class<?> ent = type(entry, missing);
        Class<?> ref = type(reference, missing);
        Method lookup = method(cap, "getEquipped", missing, Predicate.class);
        boolean listing = lookup != null;
        if (!listing) {
            lookup = method(cap, "getFirstEquipped", missing, Predicate.class);
        }
        return new Api(method(cap, "get", missing, LivingEntity.class), lookup, listing, method(ent, "reference", missing),
                method(ent, "stack", missing), method(ref, "getStack", missing), List.copyOf(missing));
    }

    @Nullable
    private static Class<?> type(String name, List<String> missing) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException | LinkageError e) {
            missing.add(name);
            return null;
        }
    }

    @Nullable
    private static Method method(@Nullable Class<?> owner, String name, List<String> missing, Class<?>... args) {
        if (owner == null) {
            return null;
        }
        try {
            return owner.getMethod(name, args);
        } catch (NoSuchMethodException | LinkageError e) {
            missing.add(owner.getSimpleName() + "#" + name);
            return null;
        }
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

    /** Tag form: the first worn stack of the tag that passes the filter. */
    public static Optional<ItemStack> find(Player p, TagKey<Item> tag, Predicate<ItemStack> filter) {
        return first(p, s -> s.is(tag) && filter.test(s));
    }

    private static Optional<ItemStack> first(Player p, Predicate<ItemStack> match) {
        return first(API, p, match);
    }

    @VisibleForTesting
    static Optional<ItemStack> first(Api api, LivingEntity p, Predicate<ItemStack> match) {
        List<ItemStack> found = matching(api, p, match, true);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    /** Every stack in an Accessories slot, the live ones (a stack emptied here empties the slot): what a creature wears, whatever it is. */
    public static List<ItemStack> all(Player p) {
        return matching(API, p, s -> !s.isEmpty(), false);
    }

    private static List<ItemStack> matching(Api api, LivingEntity p, Predicate<ItemStack> match, boolean firstOnly) {
        if (!api.usable()) {
            return List.of();
        }
        try {
            Object cap = api.get().invoke(null, p);
            if (cap == null) {
                return List.of();
            }
            Object found = api.lookup().invoke(cap, match);
            List<?> entries = api.listing() ? (List<?>) found : found == null ? List.of() : List.of(found);
            List<ItemStack> out = new ArrayList<>();
            for (Object entry : entries) {
                ItemStack stack = stackOf(api, entry);
                if (stack != null && match.test(stack)) {
                    out.add(stack);
                    if (firstOnly) {
                        break;
                    }
                }
            }
            return out;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            warnOnce("Accessories lookup failed; artifacts in Accessories slots are not seen", e);
            return List.of();
        }
    }

    @Nullable
    private static ItemStack stackOf(Api api, Object entry) throws ReflectiveOperationException {
        if (api.live()) {
            ItemStack live = (ItemStack) api.referenceGetStack().invoke(api.entryReference().invoke(entry));
            if (live != null && !live.isEmpty()) {
                return live;
            }
        }
        return api.entryStack() != null ? (ItemStack) api.entryStack().invoke(entry) : null;
    }

    private static void warnOnce(String message, @Nullable Throwable e) {
        if (!warned) {
            warned = true;
            SupernaturalBloodlines.LOGGER.warn(message, e);
        }
    }
}
