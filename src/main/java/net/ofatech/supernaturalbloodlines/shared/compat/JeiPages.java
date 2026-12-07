package net.ofatech.supernaturalbloodlines.shared.compat;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * What JEI is told about our items beyond their recipes: the information pages (items whose use is not a recipe), and which of our items it hides.
 * A page says only what the item's own tooltip or its book entry already says, never whose blood a bottle holds or which rite is sealed. Vanilla types only.
 */
public final class JeiPages {
    /** {@code items} are paths under our namespace; {@code key} is the lang key of the text. */
    public record Page(List<String> items, String key) {
    }

    public static final List<Page> PAGES = List.of(
            of("vampire_blood"),
            new Page(List.of("augustine_syringe"), "tooltip.supernaturalbloodlines.augustine_syringe"),
            of("sun_ring"),
            of("moon_ring"),
            of("resurrection_ring"),
            of("the_cure"),
            new Page(List.of("the_elixir"), "item.supernaturalbloodlines.the_elixir.tooltip"),
            new Page(List.of("the_true_cure"), "item.supernaturalbloodlines.the_true_cure.tooltip"),
            of("vampire_compass"),
            of("hearing_device"),
            of("mountain_ash_dust"),
            of("mountain_ash_jar"),
            of("vervain"),
            of("sealed_vervain_pouch"),
            of("sealed_wolfsbane_pouch"),
            of("cocoon"),
            of("condensed_magicule"),
            new Page(List.of("spirit_contract_fire", "spirit_contract_water", "spirit_contract_wind", "spirit_contract_earth", "spirit_contract_light",
                    "spirit_contract_dark"), "jei.supernaturalbloodlines.info.spirit_contract"));

    private JeiPages() {
    }

    private static Page of(String path) {
        return new Page(List.of(path), "jei.supernaturalbloodlines.info." + path);
    }

    /**
     * Our items JEI must not list: those no creative tab lists. That is the legacy items (Klaus's Blood, the old Hybrid's Blood), and an item that exists for
     * a mod that is not there (it is registered, but the tab leaves it out). An item of a part or mod that is off is not registered, so it is not here at all.
     */
    public static Set<String> hiddenItems(Collection<String> ours, Set<String> listedInATab) {
        Set<String> out = new LinkedHashSet<>(ours);
        out.removeAll(listedInATab);
        return out;
    }

    /** The rites a JEI rite page may not list: the gated ones the player has not learned, as the book sees it. An open rite is never hidden. */
    public static Set<String> hiddenRites(Collection<String> ritePaths, Predicate<String> gated, Predicate<String> known) {
        Set<String> out = new LinkedHashSet<>();
        for (String rite : ritePaths) {
            if (gated.test(rite) && !known.test(rite)) {
                out.add(rite);
            }
        }
        return out;
    }
}
