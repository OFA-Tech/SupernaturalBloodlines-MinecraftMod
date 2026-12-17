package net.ofatech.supernaturalbloodlines.core.blood;

import java.util.List;
import java.util.Map;

/**
 * The blood a hybrid type gets from eating raw meat (R545): in the same points as its blood level (0 to 20, a bottle gives 5), on top of the food's own
 * value. Raw meat only (no fish, no rotten flesh, no cooked meat); the Werewolves liver is the best. Pure; item ids as text so no game class is needed.
 */
public final class RawMeatBlood {
    public static final int RAW_MEAT = 1;
    public static final int LIVER = 3;
    public static final String LIVER_ID = "werewolves:liver";
    public static final List<String> RAW_MEATS = List.of("minecraft:beef", "minecraft:porkchop", "minecraft:mutton", "minecraft:chicken", "minecraft:rabbit");

    /**
     * Vampirism's hearts give a hybrid type the blood they give a vampire (owner 2026-12-17): their vampire food nutrition, 20 and 10 in Vampirism 1.10.13.
     * Vampirism's blood bar and our thirst both run 0 to 20, so the share of a full bar is the same number of points.
     */
    public static final Map<String, Integer> HEARTS = Map.of("vampirism:human_heart", 20, "vampirism:weak_human_heart", 10);

    private static final Map<String, Integer> TABLE = Map.of(
            LIVER_ID, LIVER,
            "vampirism:human_heart", HEARTS.get("vampirism:human_heart"),
            "vampirism:weak_human_heart", HEARTS.get("vampirism:weak_human_heart"),
            "minecraft:beef", RAW_MEAT,
            "minecraft:porkchop", RAW_MEAT,
            "minecraft:mutton", RAW_MEAT,
            "minecraft:chicken", RAW_MEAT,
            "minecraft:rabbit", RAW_MEAT);

    private RawMeatBlood() {
    }

    /** The blood points this food gives, 0 for any food that is not a raw meat. */
    public static int drops(String itemId) {
        return TABLE.getOrDefault(itemId, 0);
    }

    /** Same, and a liver of another mod ({@code #supernaturalbloodlines:livers}) is a liver too, the best raw meat (owner rule 2026-12-07). */
    public static int drops(String itemId, boolean taggedRawMeat, boolean taggedLiver) {
        return taggedLiver ? LIVER : drops(itemId, taggedRawMeat);
    }

    /** Same, and a raw meat of another mod ({@code #c:foods/raw_meat}) counts like a vanilla one (R705); the liver stays the best. */
    public static int drops(String itemId, boolean taggedRawMeat) {
        int own = drops(itemId);
        return own == 0 && taggedRawMeat ? RAW_MEAT : own;
    }
}
