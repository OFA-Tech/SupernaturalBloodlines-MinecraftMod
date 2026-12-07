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
        if (ModList.get().isLoaded("accessories") && AccessoriesSlots.isEquipped(p, tag)) {
            return true;
        }
        if (ModList.get().isLoaded("curios") && CuriosSlots.isEquipped(p, tag)) {
            return true;
        }
        return InventorySlots.has(p, tag);
    }

    /**
     * Everything in a Curios or Accessories slot (Accessorify's slots are Accessories slots), the live stacks, not the inventory: what touches a creature
     * that wears it. A mod pair that mirrors one into the other (the Accessories Compatibility Layer) lists a stack twice, which no caller minds.
     */
    public static List<ItemStack> slotted(Player p) {
        List<ItemStack> out = new ArrayList<>();
        if (ModList.get().isLoaded("accessories")) {
            out.addAll(AccessoriesSlots.all(p));
        }
        if (ModList.get().isLoaded("curios")) {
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
        if (ModList.get().isLoaded("accessories")) {
            Optional<ItemStack> acc = AccessoriesSlots.find(p, item, filter);
            if (acc.isPresent()) {
                return acc;
            }
        }
        if (ModList.get().isLoaded("curios")) {
            Optional<ItemStack> curio = CuriosSlots.find(p, item, filter);
            if (curio.isPresent()) {
                return curio;
            }
        }
        return InventorySlots.find(p, item, filter);
    }
}
