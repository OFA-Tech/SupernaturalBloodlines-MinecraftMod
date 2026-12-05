package net.ofatech.supernaturalbloodlines.compat.jei;

import java.util.List;
import java.util.Set;
import mezz.jei.api.recipe.IRecipeManager;
import net.favouriteless.enchanted.integrations.jei.EJeiRecipeTypes;
import net.favouriteless.enchanted.integrations.jei.recipes.JeiRiteRecipe;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.RiteLinks;
import net.ofatech.supernaturalbloodlines.shared.compat.JeiPages;

/**
 * Enchanted's JEI page already lists every rite in its registry, ours included, with their items. A rite the player has not learned is sealed in the book
 * (a "???" entry), so JEI must not spoil it: this hides the sealed ones from that page and shows them again when they are learned, by the same answer the book
 * uses ({@link RiteLinks#known}). If JEI cannot be asked, the whole rite page is hidden: a sealed rite is never shown by mistake. Reached only after
 * {@code isLoaded("enchanted")}.
 */
final class RiteVisibility {
    private static Set<String> hidden;
    private static boolean failed;

    private RiteVisibility() {
    }

    static void reset() {
        hidden = null;
        failed = false;
    }

    static void sync(IRecipeManager manager) {
        if (failed) {
            return;
        }
        try {
            List<JeiRiteRecipe> ours = manager.createRecipeLookup(EJeiRecipeTypes.RITE).includeHidden().get()
                    .filter(r -> r.id().getNamespace().equals(SupernaturalBloodlines.MODID)).toList();
            Set<String> now = JeiPages.hiddenRites(ours.stream().map(r -> r.id().getPath()).toList(), RiteUnlockTable::isGated, rite -> RiteLinks.known(rite));
            if (now.equals(hidden)) {
                return;
            }
            List<JeiRiteRecipe> hide = ours.stream().filter(r -> now.contains(r.id().getPath())).toList();
            List<JeiRiteRecipe> show = ours.stream().filter(r -> !now.contains(r.id().getPath())).toList();
            manager.hideRecipes(EJeiRecipeTypes.RITE, hide);
            manager.unhideRecipes(EJeiRecipeTypes.RITE, show);
            hidden = now;
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("JEI: could not filter the rite page, so it is hidden whole", e);
            manager.hideRecipeCategory(EJeiRecipeTypes.RITE);
        }
    }
}
