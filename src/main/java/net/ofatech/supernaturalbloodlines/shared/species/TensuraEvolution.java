package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.List;

/**
 * A Tensura evolution target for the hub TEN tab: the race name, overall progress (0–1), and each requirement line with its own text and progress.
 * Built on the server via reflection (Tensura is optional) and sent in the hub snapshot. Empty list when Tensura is absent or the player has no race.
 */
public record TensuraEvolution(String targetName, float progress, List<RequirementLine> requirements) {

    public record RequirementLine(String text, float progress) {
    }

    public TensuraEvolution {
        requirements = List.copyOf(requirements);
    }
}