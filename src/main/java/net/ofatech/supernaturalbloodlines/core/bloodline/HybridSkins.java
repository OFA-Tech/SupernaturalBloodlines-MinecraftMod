package net.ofatech.supernaturalbloodlines.core.bloodline;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The Hybrid mob's skins (R550): pictures of the Werewolves and Vampirism mods, named by resource location and read at run time, never copied.
 * A variant is an index into {@link #ALL}: the werewolf humans first, then the vampires. Only the wide 64x64 player layout is listed (checked in
 * Werewolves 2.0.3.4 and Vampirism 1.10.13): their slim skins would draw wrong on the wide player model, so they are left out. Pure: no game classes.
 */
public final class HybridSkins {
    public static final int UNSET = -1;
    /** Our own overlay (glowing eyes), below {@code assets/supernaturalbloodlines/}. */
    public static final String EYES_PATH = "textures/entity/hybrid/hybrid_eyes.png";
    /** A werewolf that rises as a Hybrid keeps a werewolf human skin this often (lead's pick), else a vampire one. */
    static final double WEREWOLF_PREFERENCE = 0.7;

    public static final List<String> WEREWOLF_HUMAN = List.of(
            "werewolves:textures/entity/human/human_0.png",
            "werewolves:textures/entity/human/human_1.png");

    /** {@code vampire2} and {@code vampire7} do not exist in Vampirism 1.10.13. */
    public static final List<String> VAMPIRE = IntStream.of(1, 3, 4, 5, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17)
            .mapToObj(n -> "vampirism:textures/entity/vampire/vampire" + n + ".png").toList();

    public static final List<String> ALL = concat(WEREWOLF_HUMAN, VAMPIRE);

    private HybridSkins() {
    }

    private static List<String> concat(List<String> a, List<String> b) {
        List<String> all = new ArrayList<>(a);
        all.addAll(b);
        return List.copyOf(all);
    }

    /** The rolls come from the caller's random source, so the same rolls give the same skin. */
    public static int pick(boolean fromWerewolf, double preferenceRoll, int roll) {
        if (fromWerewolf) {
            return preferenceRoll < WEREWOLF_PREFERENCE
                    ? Math.floorMod(roll, WEREWOLF_HUMAN.size())
                    : WEREWOLF_HUMAN.size() + Math.floorMod(roll, VAMPIRE.size());
        }
        return Math.floorMod(roll, ALL.size());
    }

    public static boolean valid(int variant) {
        return variant >= 0 && variant < ALL.size();
    }

    /** The resource location of a variant as text, or null when it is not one (unset, or saved by a build with a longer list). */
    public static String path(int variant) {
        return valid(variant) ? ALL.get(variant) : null;
    }
}
