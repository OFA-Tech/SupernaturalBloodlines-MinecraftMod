package net.ofatech.supernaturalbloodlines.core.mimicry;

import java.util.ArrayList;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;

/** The purely physical traits a form's box gives: a small body is light and falls softly, a heavy one is hard to knock back. No ability. */
public final class MimicTraits {
    public static final float SMALL_HEIGHT = 0.9f;
    public static final float HEAVY_WIDTH = 1.4f;
    public static final float HEAVY_HEIGHT = 2.5f;
    public static final double SAFE_FALL = 3.0;
    public static final double KNOCKBACK = 0.3;

    /** @param id the modifier's name under our namespace; @param attribute the attribute's registry id */
    public record Trait(String id, String attribute, double amount) {
    }

    private MimicTraits() {
    }

    public static List<Trait> of(Dims box) {
        List<Trait> out = new ArrayList<>();
        if (box.height() <= SMALL_HEIGHT) {
            out.add(new Trait("light", "minecraft:generic.safe_fall_distance", SAFE_FALL));
        }
        if (box.width() >= HEAVY_WIDTH || box.height() >= HEAVY_HEIGHT) {
            out.add(new Trait("heavy", "minecraft:generic.knockback_resistance", KNOCKBACK));
        }
        return List.copyOf(out);
    }
}
