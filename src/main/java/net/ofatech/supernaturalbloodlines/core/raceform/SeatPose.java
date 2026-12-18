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
    /** The two top leg bones, and the root bone of each arm (null when that side has none, or the body is not seated as a biped). */
    public record Bones(Set<String> legs, String leftArm, String rightArm) {
    }

    /** Vanilla's riding leg ({@code HumanoidModel}: 1.4137167 forward). */
    public static final float LEG = 1.4137167F;

    /** Vanilla's riding arm ({@code HumanoidModel}: pi / 5 forward). */
    public static final float ARM = (float) (Math.PI / 5.0);

    /** A rowing arm's reach forward, radians: pulled in to the chest (20 degrees) to reaching out over the knees (75). */
    public static final float ROW_IN = 0.35F;
    public static final float ROW_OUT = 1.3F;

    private SeatPose() {
    }

    /**
     * How far under its vehicle's seat a rider's feet go, in blocks, for a box {@code width} by {@code height}: an upright (two-legged) body as vanilla's player,
     * whose {@code DEFAULT_VEHICLE_ATTACHMENT} is 0.6 for its 1.8 (a third of its height, so its hips are at the seat); any other shape rests on the seat (0).
     */
    public static float vehicleAttachment(float width, float height) {
        return height >= 1.5F * width ? height / 3.0F : 0.0F;
    }

    /**
     * Where an oar is in its sweep, 0 to 1, from {@code Boat.getRowingTime}: vanilla's {@code BoatModel.animatePaddle} turns the oar by
     * {@code clampedLerp(-pi/4, pi/4, (sin(1 - f) + 1) / 2)}, so this is that lerp's amount.
     */
    public static float oarSweep(float rowingTime) {
        return Math.max(0F, Math.min(1F, ((float) Math.sin(1F - rowingTime) + 1F) / 2F));
    }

    /**
     * How far forward the arm on an oar reaches (radians, forward positive). An oar turns about its rowlock: as its blade sweeps forward its handle comes back
     * to the chest, and the other way, so the arm goes against the sweep and the hand stays on the handle through the stroke (checked in shots at 147 and 327
     * degrees of rowing time).
     */
    public static float rowArm(float rowingTime) {
        return ROW_IN + (ROW_OUT - ROW_IN) * (1F - oarSweep(rowingTime));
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
        if (legs.isEmpty()) {
            return new Bones(Set.of(), null, null);
        }
        return new Bones(Set.copyOf(legs), ArmChain.select(parents, true).map(ArmChain.Chain::root).orElse(null),
                ArmChain.select(parents, false).map(ArmChain.Chain::root).orElse(null));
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
