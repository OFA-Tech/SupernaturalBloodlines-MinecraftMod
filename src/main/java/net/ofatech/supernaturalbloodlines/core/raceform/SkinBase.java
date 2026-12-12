package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;

/**
 * A skin piece takes the place of the body it covers: the player's own clothes must not show through it. Four of the skin pieces are drawn on a texture that has holes or is
 * partly see-through (bone's ribs, the cracks of stone and bark, the oni skin's 80% alpha), so under them the layer first draws the same cubes solid. Pure.
 */
public final class SkinBase {
    /** The skin pieces whose texture does not cover its cubes on its own (the others are opaque on every face; the veins and the doll's joints are marks, not a skin). */
    public static final Set<String> SEE_THROUGH = Set.of("bone_overlay", "stone_overlay", "bark", "oni_skin");

    private SkinBase() {
    }

    /**
     * Which of the pieces, in the order they are drawn, get the solid base: a see-through skin piece with no other skin piece drawn before it (a piece laid over another,
     * like bone over the oni skin or over fur, stays the pattern it is meant to be).
     */
    public static boolean[] bases(List<String> pieces) {
        boolean[] out = new boolean[pieces.size()];
        boolean skinBelow = false;
        for (int i = 0; i < pieces.size(); i++) {
            String name = pieces.get(i);
            boolean skin = SlotCatalog.slotOf(name).filter(Slot.SKIN::equals).isPresent();
            out[i] = SEE_THROUGH.contains(name) && !skinBelow;
            skinBelow |= skin;
        }
        return out;
    }
}
