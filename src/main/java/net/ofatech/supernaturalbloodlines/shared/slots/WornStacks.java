package net.ofatech.supernaturalbloodlines.shared.slots;

import java.util.List;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a player wears in a Curios or Accessories slot, for the parts that do not import the artifacts part (the clan's Charter scan): the artifacts part
 * installs the reader that links those mods, and without it nothing is worn.
 */
public final class WornStacks {
    private static volatile Function<Player, List<ItemStack>> reader = p -> List.of();
    private static volatile Function<Player, List<ItemStack>> forTest;

    private WornStacks() {
    }

    public static void install(Function<Player, List<ItemStack>> read) {
        reader = read == null ? p -> List.of() : read;
    }

    /** For tests: the reader used instead of the installed one; null puts the installed one back. */
    public static void override(Function<Player, List<ItemStack>> read) {
        forTest = read;
    }

    /** The live stacks in the player's trinket slots (not the inventory). */
    public static List<ItemStack> of(Player p) {
        Function<Player, List<ItemStack>> test = forTest;
        return (test != null ? test : reader).apply(p);
    }
}
