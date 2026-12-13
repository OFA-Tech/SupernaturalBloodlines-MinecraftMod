package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.parts.artifacts.accessories.AccessoriesSlots;
import net.ofatech.supernaturalbloodlines.parts.artifacts.curios.CuriosSlots;

/** "Is this artifact worn": Accessories first, then Curios, then inventory, armor and offhand. */
public final class ArtifactSlots {
    private ArtifactSlots() {
    }

    public static boolean isWorn(Player p, Item item) {
        return findWorn(p, item).isPresent();
    }

    /** Any worn item of a tag: Accessories first, then Curios, then the inventory. */
    public static boolean isWorn(Player p, TagKey<Item> tag) {
        SlotViews views = SlotViews.current();
        if (views.readAccessories() && AccessoriesSlots.isEquipped(p, tag)) {
            return true;
        }
        if (views.readCurios() && ModList.get().isLoaded("curios") && CuriosSlots.isEquipped(p, tag)) {
            return true;
        }
        return InventorySlots.has(p, tag);
    }

    /**
     * Everything in a Curios or Accessories slot (Accessorify's slots are Accessories slots), the live stacks, not the inventory: what touches a creature
     * that wears it. With the Accessories Compatibility Layer Curios is a view of Accessories, so only Accessories is listed ({@link SlotViews}): a stack listed twice would be dropped twice by the ash scan.
     */
    public static List<ItemStack> slotted(Player p) {
        List<ItemStack> out = new ArrayList<>();
        SlotViews views = SlotViews.current();
        if (views.readAccessories()) {
            out.addAll(AccessoriesSlots.all(p));
        }
        if (views.readCurios() && ModList.get().isLoaded("curios")) {
            out.addAll(CuriosSlots.all(p));
        }
        return out;
    }

    /** The stack itself, so callers can read its data components (bound UUID, charges). */
    public static Optional<ItemStack> findWorn(Player p, Item item) {
        return findWorn(p, item, s -> true);
    }

    /** The first worn stack of {@code item} that passes {@code filter}: one copy that fails it must not hide another. */
    public static Optional<ItemStack> findWorn(Player p, Item item, Predicate<ItemStack> filter) {
        SlotViews views = SlotViews.current();
        if (views.readAccessories()) {
            Optional<ItemStack> acc = AccessoriesSlots.find(p, item, filter);
            if (acc.isPresent()) {
                return acc;
            }
        }
        if (views.readCurios() && ModList.get().isLoaded("curios")) {
            Optional<ItemStack> curio = CuriosSlots.find(p, item, filter);
            if (curio.isPresent()) {
                return curio;
            }
        }
        return InventorySlots.find(p, item, filter);
    }

    /** Tag form: the first worn stack of the tag that passes the filter. Accessories first, then Curios, then inventory. */
    public static Optional<ItemStack> findWorn(Player p, TagKey<Item> tag, Predicate<ItemStack> filter) {
        SlotViews views = SlotViews.current();
        if (views.readAccessories()) {
            Optional<ItemStack> acc = AccessoriesSlots.find(p, tag, filter);
            if (acc.isPresent()) {
                return acc;
            }
        }
        if (views.readCurios() && ModList.get().isLoaded("curios")) {
            Optional<ItemStack> curio = CuriosSlots.find(p, tag, filter);
            if (curio.isPresent()) {
                return curio;
            }
        }
        return InventorySlots.find(p, tag, filter);
    }
}
