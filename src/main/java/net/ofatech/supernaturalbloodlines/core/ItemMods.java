package net.ofatech.supernaturalbloodlines.core;

import java.util.Map;
import java.util.Optional;

/**
 * Items of ours that exist for a mod their part does not require, by item path: registered behind that mod's {@code isLoaded}, or registered
 * always and listed in a creative tab only with it. One table for the creative-tab scan ({@code VisibleGatingTest}) and
 * {@code PartOffVisibilityGameTests}; a tab entry behind an {@code isLoaded} guard that is not in here fails the scan.
 */
public final class ItemMods {
    public static final Map<String, String> BY_PATH = Map.of("moon_ring", "werewolves", "silver_poppet", "werewolves", "valet_pike", "werewolves",
            "mantle_of_the_beast", "werewolves", "the_cure", "enchanted",
            "sun_poppet", "vampirism", "dragon_blood", "bookofdragons");

    /** Families named by a part every path of theirs holds: the Wolfsbane strains with their seeds, plants and ashes. */
    public static final Map<String, String> FAMILIES = Map.of("wolfsbane", "werewolves", "wolf_lichen", "werewolves");

    private ItemMods() {
    }

    /** The mod an item of ours exists for, beyond its part's own; empty for the rest. */
    public static Optional<String> modOf(String path) {
        return Optional.ofNullable(BY_PATH.get(path))
                .or(() -> FAMILIES.entrySet().stream().filter(e -> path.contains(e.getKey())).map(Map.Entry::getValue).findFirst());
    }
}
