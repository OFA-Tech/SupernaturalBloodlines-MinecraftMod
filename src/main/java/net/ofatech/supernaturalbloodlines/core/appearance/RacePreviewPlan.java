package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.List;

/** What the race preview beside Tensura's race picker shows for the race on its page. Pure. */
public final class RacePreviewPlan {
    /** TRUE: the true form as this mod draws it; HUMAN: the human form; MARKS: a human-like race with the marks it always wears. */
    public enum Shot { TRUE, HUMAN, MARKS }

    private RacePreviewPlan() {
    }

    /**
     * @param resolved the race has a family
     * @param unchanged the family already looks human (no form)
     * @param rendersItself another mod draws the race
     * @param hasMarks the race wears marks of its own
     */
    public static List<Shot> of(boolean resolved, boolean unchanged, boolean rendersItself, boolean hasMarks) {
        if (resolved && rendersItself) {
            return List.of();
        }
        if (!resolved || unchanged) {
            return hasMarks ? List.of(Shot.MARKS) : List.of();
        }
        return List.of(Shot.TRUE, Shot.HUMAN);
    }
}
