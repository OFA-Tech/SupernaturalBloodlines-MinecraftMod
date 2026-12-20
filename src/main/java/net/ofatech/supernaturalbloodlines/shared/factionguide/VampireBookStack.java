package net.ofatech.supernaturalbloodlines.shared.factionguide;

import de.teamlapen.vampirism.api.VampirismDataComponents;
import de.teamlapen.vampirism.api.components.IVampireBookContent;
import net.minecraft.world.item.ItemStack;

/** The lore id of a Vampirism book stack, read from its book component. Needs Vampirism: call only while it is loaded. */
final class VampireBookStack {
    private VampireBookStack() {
    }

    /** Null for a book without contents or with an id the mod's json does not have. */
    static String idOf(ItemStack s) {
        IVampireBookContent c = s.get(VampirismDataComponents.VAMPIRE_BOOK.get());
        return c != null && LoreText.vampireBooks().containsKey(c.id()) ? LoreBooks.id(LoreBooks.VAMPIRISM, c.id()) : null;
    }
}
