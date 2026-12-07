package net.ofatech.supernaturalbloodlines.core.hud;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/**
 * Which blood or food display the player sees (plan 13, "one blood value"). Pure.
 * <ul>
 * <li>A Vampirism vampire or a hybrid type (Hybrid, Original hybrid, tribrid) with Tensura installed, the setting on and the renderer ready: their blood in
 * Tensura's food spot, with Vampirism's own bar and Tensura's food number both hidden.</li>
 * <li>Without Tensura: a vampire keeps Vampirism's bar, untouched; a hybrid type gets blood drops in place of vanilla's food bar (R544).</li>
 * <li>Anyone else (or no Vampirism): the food, untouched.</li>
 * <li>Setting off, or the renderer could not reach what it needs from Tensura: both originals stay (nothing is hidden that we cannot replace).</li>
 * </ul>
 */
public final class BloodSpotRule {
    /** Whose blood the food spot would show: a Vampirism vampire's (read from Vampirism) or a hybrid type's (its thirst, R42). */
    public enum Blood { NONE, VAMPIRE, HYBRID }

    public enum Show {
        VAMPIRISM_BAR(false, false, false),
        TENSURA_FOOD(false, false, false),
        BLOOD_IN_FOOD_SPOT(true, true, false),
        BLOOD_IN_FOOD_BAR(false, false, true);

        private final boolean hidesBar;
        private final boolean hidesFood;
        private final boolean hidesVanilla;

        Show(boolean hidesBar, boolean hidesFood, boolean hidesVanilla) {
            this.hidesBar = hidesBar;
            this.hidesFood = hidesFood;
            this.hidesVanilla = hidesVanilla;
        }

        public boolean hidesVampirismBar() {
            return hidesBar;
        }

        public boolean hidesTensuraFood() {
            return hidesFood;
        }

        /** Vanilla's food bar is skipped and our blood drops are drawn in its place. */
        public boolean hidesVanillaFood() {
            return hidesVanilla;
        }
    }

    private BloodSpotRule() {
    }

    /** A hybrid type shows its thirst, but only with Werewolves (a saved hybrid species without it has no thirst effects); a Vampirism vampire shows Vampirism's blood. */
    public static Blood sourceOf(Species species, boolean vampirismVampire, boolean werewolves) {
        if (species.hybridType() && werewolves) {
            return Blood.HYBRID;
        }
        return vampirismVampire ? Blood.VAMPIRE : Blood.NONE;
    }

    public static Show decide(boolean tensura, boolean vampirism, boolean settingOn, Blood blood, boolean rendererReady) {
        if (!tensura) {
            return vampirism && blood == Blood.HYBRID ? Show.BLOOD_IN_FOOD_BAR : Show.VAMPIRISM_BAR;
        }
        if (!vampirism || blood == Blood.NONE) {
            return Show.TENSURA_FOOD;
        }
        return settingOn && rendererReady ? Show.BLOOD_IN_FOOD_SPOT : Show.VAMPIRISM_BAR;
    }

    /** Whole drops of a 0 to 20 level (two points each). */
    public static int fullDrops(int level) {
        return Math.max(0, Math.min(20, level)) / 2;
    }

    /** An odd level ends in half a drop. */
    public static boolean halfDrop(int level) {
        return level > 0 && level < 20 && level % 2 == 1;
    }
}
