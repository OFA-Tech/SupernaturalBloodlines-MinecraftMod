package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The seat of a GeckoLib creature copy whose player rides a boat, a minecart or a mount. A GeckoLib model has no riding clip (the vanilla humanoid model bends
 * its legs from {@code riding}), so the two top leg bones of a two-legged creature are bent forward and its arms raised, as vanilla's riding pose has them
 * (legs about 81 degrees forward, arms 36). Angles in radians, in GeckoLib's frame (Bedrock's x rotation negated: forward is positive). A creature with any
 * other number of legs (a wolf, a slime) is left standing. Pure.
 */
public final class SeatPose {
    public record Bones(Set<String> legs, Set<String> arms) {
    }

    /** Vanilla's riding leg ({@code HumanoidModel}: 1.4137167 forward). */
    public static final float LEG = 1.4137167F;

    /** Vanilla's riding arm ({@code HumanoidModel}: pi / 5 forward). */
    public static final float ARM = (float) (Math.PI / 5.0);

    private SeatPose() {
    }

    /** @param parents bone name to its parent's name (null for a top bone) */
    public static Bones of(Map<String, String> parents) {
        Set<String> legs = new LinkedHashSet<>();
        for (String bone : parents.keySet()) {
            if (leg(bone) && !underLeg(parents, bone)) {
                legs.add(bone);
            }
        }
        if (legs.size() != 2) {
            legs.clear();
        }
        Set<String> arms = new LinkedHashSet<>();
        if (!legs.isEmpty()) {
            ArmChain.select(parents, true).ifPresent(c -> arms.add(c.root()));
            ArmChain.select(parents, false).ifPresent(c -> arms.add(c.root()));
        }
        return new Bones(Set.copyOf(legs), Set.copyOf(arms));
    }

    /**
     * One of our own bodies, seated (its bones are vanilla model parts, forward is negative): a two-legged body ({@code leg_fl}, {@code leg_fr}, no hind legs)
     * sits as vanilla's rider, its legs forward and its arms raised; a four-legged one lies down, forelegs forward and hind legs back; their lower bones straight.
     * Any other bone (an insect's legs, a tail): nothing.
     */
    public static BoneMotion.Delta ours(String bone, boolean fourLegged) {
        switch (bone) {
            case "leg_fl", "leg_fr" -> {
                return new BoneMotion.Delta(fourLegged ? -HALF_TURN : -LEG, 0, 0, 0);
            }
            case "leg_bl", "leg_br" -> {
                return new BoneMotion.Delta(fourLegged ? HALF_TURN : 0, 0, 0, 0);
            }
            case "arm_l", "arm_r" -> {
                return new BoneMotion.Delta(fourLegged ? 0 : -ARM, 0, 0, 0);
            }
            default -> {
                return new BoneMotion.Delta(0, 0, 0, 0);
            }
        }
    }

    private static final float HALF_TURN = (float) (Math.PI / 2.0);

    /**
     * How far one of our four-legged bodies sinks when it lies down, in sixteenths: its lowest hip over its feet, less two for the folded leg. Its bones hang
     * from a root 24 over the feet, y down, as {@code Geometry} has them. 0 for a body with no hind legs (a two-legged one sits as vanilla's rider does).
     */
    public static float sink(java.util.List<Geometry.Bone> roots) {
        float[] hip = {Float.MAX_VALUE};
        roots.forEach(b -> hips(b, 24f, hip));
        return hip[0] == Float.MAX_VALUE ? 0f : Math.max(0f, hip[0] - 2f);
    }

    private static void hips(Geometry.Bone bone, float parentY, float[] hip) {
        float y = parentY - bone.pivot().y();
        if (bone.name().equals("leg_bl") || bone.name().equals("leg_br")) {
            hip[0] = Math.min(hip[0], y);
            return;
        }
        bone.children().forEach(kid -> hips(kid, y, hip));
    }

    private static boolean leg(String bone) {
        String n = bone.toLowerCase(Locale.ROOT);
        return n.contains("leg") && !ArmChain.armor(bone) && !n.contains("boot");
    }

    private static boolean underLeg(Map<String, String> parents, String bone) {
        String at = parents.get(bone);
        for (int steps = 0; at != null && steps <= parents.size(); steps++) {
            if (leg(at)) {
                return true;
            }
            at = parents.get(at);
        }
        return false;
    }
}
