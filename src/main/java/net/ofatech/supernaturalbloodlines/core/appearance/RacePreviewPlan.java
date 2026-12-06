package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;
import java.util.Locale;

/** What the race preview shows for the race on the picker's page, and what each shot is called. Pure. */
public final class RacePreviewPlan {
    /** TRUE: the true form as this mod draws it; HUMAN: the human form; MARKS: the player as they look (a race with no other form), with the marks it wears. */
    public enum Shot { TRUE, HUMAN, MARKS }

    private RacePreviewPlan() {
    }

    /**
     * @param resolved the race has a family
     * @param unchanged the family already looks human (no form)
     * @param rendersItself another mod draws the race
     */
    public static List<Shot> of(boolean resolved, boolean unchanged, boolean rendersItself) {
        if (resolved && rendersItself) {
            return List.of();
        }
        if (!resolved || unchanged) {
            return List.of(Shot.MARKS);
        }
        return List.of(Shot.TRUE, Shot.HUMAN);
    }

    /** The lang key of a shot's label: "True form" and "Human form" side by side, "As you look" when the race has the one look. */
    public static String labelKey(Shot shot) {
        return "supernaturalbloodlines.race_preview." + shot.name().toLowerCase(Locale.ROOT);
    }
}
