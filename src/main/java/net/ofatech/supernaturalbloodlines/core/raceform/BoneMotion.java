package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * How a bone of one of our own bodies moves, from its name alone: {@code head} follows the view, {@code leg_fl/fr/bl/br} swing as a quadruped's,
 * {@code leg_l1...} and {@code leg_r1...} as an insect's, {@code wing_*_l/_r} flap in the air, {@code tail*} sway, {@code stalk*} wave, {@code spin*} turn and
 * {@code hover} bobs. Every other bone stays at its pose. Angles in radians, {@code dy} in model units (sixteenths of a block). Pure maths.
 */
public final class BoneMotion {
    public record Inputs(float limbSwing, float limbSwingAmount, float age, float headYawDeg, float headPitchDeg, boolean onGround) {
    }

    public record Delta(float rx, float ry, float rz, float dy) {
        static final Delta NONE = new Delta(0, 0, 0, 0);
    }

    private static final float DEG = (float) (Math.PI / 180.0);

    private BoneMotion() {
    }

    public static Delta of(String bone, Inputs in) {
        if (bone.equals("head")) {
            return new Delta(in.headPitchDeg() * DEG, in.headYawDeg() * DEG, 0, 0);
        }
        if (bone.startsWith("leg_")) {
            return leg(bone.substring(4), in);
        }
        if (bone.startsWith("wing_")) {
            float flap = in.onGround() ? (float) Math.sin(in.age() * 0.08) * 0.05f : (float) Math.sin(in.age() * 0.4) * 0.6f;
            return new Delta(0, 0, bone.endsWith("_l") ? -flap : flap, 0);
        }
        if (bone.startsWith("tail")) {
            int index = bone.length() > 4 && Character.isDigit(bone.charAt(bone.length() - 1)) ? bone.charAt(bone.length() - 1) - '0' : 0;
            float sway = (float) Math.sin(in.age() * 0.12 + index) * 0.18f + (float) Math.cos(in.limbSwing() * 0.6662) * 0.3f * in.limbSwingAmount();
            return new Delta(0, sway, 0, 0);
        }
        if (bone.startsWith("stalk")) {
            float phase = Math.abs(bone.hashCode() % 7);
            return new Delta((float) Math.cos(in.age() * 0.09 + phase) * 0.1f, 0, (float) Math.sin(in.age() * 0.1 + phase) * 0.12f, 0);
        }
        if (bone.startsWith("spin")) {
            return new Delta(0, in.age() * 0.06f, 0, 0);
        }
        if (bone.equals("hover")) {
            return new Delta(0, 0, 0, (float) Math.sin(in.age() * 0.08) * 1.2f);
        }
        return Delta.NONE;
    }

    private static Delta leg(String id, Inputs in) {
        float amount = in.limbSwingAmount();
        float phase = in.limbSwing() * 0.6662f;
        switch (id) {
            case "fl", "br" -> {
                return new Delta((float) Math.cos(phase) * 1.0f * amount, 0, 0, 0);
            }
            case "fr", "bl" -> {
                return new Delta((float) Math.cos(phase + Math.PI) * 1.0f * amount, 0, 0, 0);
            }
            default -> {
                if (id.length() == 2 && (id.charAt(0) == 'l' || id.charAt(0) == 'r') && Character.isDigit(id.charAt(1))) {
                    int n = id.charAt(1) - '0';
                    boolean flip = (n % 2 == 0) != (id.charAt(0) == 'r');
                    return new Delta(0, (float) Math.cos(phase + (flip ? Math.PI : 0)) * 0.45f * amount, 0, 0);
                }
                return Delta.NONE;
            }
        }
    }
}
