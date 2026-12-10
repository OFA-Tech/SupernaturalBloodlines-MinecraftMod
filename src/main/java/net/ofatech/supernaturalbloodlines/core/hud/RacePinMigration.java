package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Before 0.6 the race ability was pinned in our Loadout and covered the Tensura slot under it in every preset. It is now a Tensura skill in Tensura's presets. At login an
 * old pin moves into the same HUD slot of the active preset when that slot is empty (never over a skill the player put there), and the Loadout entry is cleared. Pure.
 */
public final class RacePinMigration {
    /** {@code moveTo}: HUD slots (0 to 5) that get the race ability skill (at most one); {@code clearLoadout}: Loadout slots whose pin is removed. */
    public record Plan(List<Integer> moveTo, List<Integer> clearLoadout) {
    }

    private RacePinMigration() {
    }

    /**
     * @param pinned       for each HUD slot, whether the Loadout pins the race ability there
     * @param tensuraEmpty for each HUD slot, whether the Tensura slot under it (active preset view) is empty
     */
    public static Plan plan(List<Boolean> pinned, List<Boolean> tensuraEmpty) {
        List<Integer> move = new ArrayList<>();
        List<Integer> clear = new ArrayList<>();
        for (int i = 0; i < pinned.size(); i++) {
            if (!pinned.get(i)) {
                continue;
            }
            clear.add(i);
            if (move.isEmpty() && i < tensuraEmpty.size() && tensuraEmpty.get(i)) {
                move.add(i);
            }
        }
        return new Plan(List.copyOf(move), List.copyOf(clear));
    }
}
