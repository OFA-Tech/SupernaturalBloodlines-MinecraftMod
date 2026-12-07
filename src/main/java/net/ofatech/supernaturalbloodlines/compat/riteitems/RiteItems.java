package net.ofatech.supernaturalbloodlines.compat.riteitems;

import java.util.Collection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** The stack side of {@link RiteItemTable}: what {@code SilverIngredientMixin} and the Mastery rite ask. */
public final class RiteItems {
    private RiteItems() {
    }

    /** @return whether {@code have} fills the slot {@code need} through the table: a tag member fills the named item, and a requirement with components stays exact. */
    public static boolean takes(ItemStack have, ItemStack need) {
        RiteItemTable table = RiteItemTable.current();
        if (table.size() == 0 || have.isEmpty()) {
            return false;
        }
        return table.accepts(BuiltInRegistries.ITEM.getKey(need.getItem()), !need.getComponentsPatch().isEmpty(), tag -> have.is(TagKey.create(Registries.ITEM, tag)));
    }

    /** @return the id among {@code needIds} that {@code stack} counts as, or its own id. */
    public static String kindOf(ItemStack stack, Collection<String> needIds) {
        ResourceLocation own = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return RiteItemTable.current().kindOf(own.toString(), tag -> stack.is(TagKey.create(Registries.ITEM, tag)), needIds);
    }
}
