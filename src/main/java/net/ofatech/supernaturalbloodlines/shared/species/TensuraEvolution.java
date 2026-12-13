package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.List;

/**
 * A Tensura evolution target for the hub TEN tab: the race name, overall progress (0 to 1), and each requirement line with its own text and progress (0 to 1).
 * Built on the server from Tensura's own API (Tensura is optional) and sent in the hub snapshot. Empty list when Tensura is absent or the player has no race.
 * A progress of {@link #UNREAD} marks what could not be read: the row or line is listed with what it is, never a guessed number.
 */
public record TensuraEvolution(String targetName, float progress, List<RequirementLine> requirements) {
    public static final float UNREAD = -1f;

    public record RequirementLine(String text, float progress) {
        public boolean readable() {
            return progress >= 0;
        }
    }

    public TensuraEvolution {
        requirements = List.copyOf(requirements);
    }

    public boolean readable() {
        return progress >= 0;
    }

    /** Overall progress as Tensura counts it: each requirement's weight (its share, the weights summing to 100) times its progress capped at 1. */
    public static float overall(List<Float> weights, List<Float> progress) {
        float sum = 0;
        for (int i = 0; i < weights.size(); i++) {
            sum += weights.get(i) * Math.min(1f, Math.max(0f, progress.get(i)));
        }
        return Math.min(100f, sum) / 100f;
    }
}
