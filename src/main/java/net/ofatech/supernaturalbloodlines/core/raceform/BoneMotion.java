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
        return of(bone, in, 0f);
    }

    public static Delta of(String bone, Inputs in, float attack) {
        if (bone.equals("strike")) {
            return new Delta(0.035f * (float) Math.sin(in.age() * 0.1) + 0.55f * (float) Math.sin(attack * Math.PI), 0, 0, 0);
        }
        if (bone.equals("head")) {
            return new Delta(in.headPitchDeg() * DEG, in.headYawDeg() * DEG, 0, 0);
        }
        if (bone.equals("howl")) {
            // the neck and head lift while the body stands, as a flourish every so often
            return new Delta(-0.75f * howl(in), 0, 0, 0);
        }
        if (bone.equals("jaw") || bone.equals("howl_jaw")) {
            // the mouth opens on the attack; a howling body also opens it while its head is up
            float open = 0.7f * (float) Math.sin(attack * Math.PI) + (bone.equals("howl_jaw") ? 0.55f * howl(in) : 0f);
            return new Delta(open, 0, 0, 0);
        }
        if (bone.startsWith("ear_")) {
            // an ear flicks every so often
            float t = (in.age() + (bone.endsWith("_l") ? 0 : 37)) % EAR_PERIOD;
            float flick = t < 10f ? (float) Math.sin(t / 10f * Math.PI) : 0f;
            return new Delta(0, 0, (bone.endsWith("_l") ? 1f : -1f) * 0.4f * flick, 0);
        }
        if (bone.startsWith("leg_")) {
            return leg(bone.substring(4), in);
        }
        if (bone.startsWith("arm_")) {
            return arm(bone.substring(4), in, attack);
        }
        if (bone.startsWith("wing_")) {
            float flap = in.onGround() ? (float) Math.sin(in.age() * 0.08) * 0.05f : (float) Math.sin(in.age() * 0.4) * 0.6f;
            return new Delta(0, 0, bone.endsWith("_l") ? -flap : flap, 0);
        }
        if (bone.equals("fly")) {
            // a bird's whole body pitches forward in the air
            return new Delta(in.onGround() ? 0f : 0.35f, 0, 0, 0);
        }
        if (bone.startsWith("talon_")) {
            // a bird's legs walk as a quadruped's hind legs and fold back under it in the air
            boolean low = bone.endsWith("_low");
            if (in.onGround()) {
                return leg((bone.charAt(6) == 'l' ? "bl" : "br") + (low ? "_low" : ""), in);
            }
            return new Delta(low ? 0.8f : 1.0f, 0, 0, 0);
        }
        if (bone.startsWith("tailfan")) {
            // the plumes of a tail fan: they sway and, in the air, spread (the middle one stays, the outer ones open out)
            int n = bone.charAt(bone.length() - 1) - '0';
            float sway = (float) Math.sin(in.age() * 0.12 + n) * 0.1f;
            return new Delta(0, sway + (in.onGround() ? 0f : (n - 3) * 0.14f), 0, 0);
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
        if (bone.equals("hop")) {
            // a body with no legs (a slime) bounces along: up by up to three sixteenths of a block per step, nothing at rest
            return new Delta(0, 0, 0, -Math.abs((float) Math.sin(in.limbSwing() * 0.9)) * 3.0f * in.limbSwingAmount());
        }
        return Delta.NONE;
    }

    /**
     * The claw swing shared by the storm drake and other bodies that hold an item in a front claw. The neck ({@code strike}) only breathes and the head keeps following the view; the
     * forelimb of the swinging hand ({@code leg_fl} holds the main-hand item, {@code leg_fr} is the off hand) slashes, raised forward and turned in across the chest at the
     * height of the swing. Every other bone moves as {@link #of(String, Inputs, float)} has it.
     */
    public static Delta drake(String bone, Inputs in, float attack, boolean mainHand) {
        if (bone.equals("strike")) {
            return of(bone, in, 0f);
        }
        if (bone.equals(mainHand ? "leg_fl" : "leg_fr")) {
            Delta walk = of(bone, in, 0f);
            float s = (float) Math.sin(attack * Math.PI);
            return new Delta(walk.rx() - SLASH_RAISE * s, (bone.equals("leg_fl") ? -1f : 1f) * SLASH_TURN * s, walk.rz(), walk.dy());
        }
        return of(bone, in, attack);
    }

    static final float SLASH_RAISE = 1.5f;
    static final float SLASH_TURN = 0.45f;

    /**
     * The scale of a bone ({@code x, y, z}, 1 for most): {@code squash} breathes at rest and stretches while the body is in the air of its hop and squashes as it lands, about
     * the pivot of the bone (the floor). Volume is kept roughly.
     */
    public static float[] scaleOf(String bone, Inputs in) {
        if (!bone.equals("squash")) {
            return new float[] {1f, 1f, 1f};
        }
        float breath = (float) Math.sin(in.age() * 0.1);
        float amount = in.limbSwingAmount();
        float air = Math.abs((float) Math.sin(in.limbSwing() * 0.9)) - 0.5f;
        float y = 1f + (1f - amount) * 0.03f * breath + amount * 0.14f * air;
        float xz = 1f - (1f - amount) * 0.015f * breath - amount * 0.07f * air;
        return new float[] {xz, y, xz};
    }

    private static final float EAR_PERIOD = 170f;
    private static final float HOWL_PERIOD = 640f;
    private static final float HOWL_LENGTH = 90f;

    /** How far into a howl the body is, 0 to 1 and back to 0 over {@link #HOWL_LENGTH} ticks every {@link #HOWL_PERIOD}, and nothing while it walks. */
    public static float howl(Inputs in) {
        if (in.limbSwingAmount() > 0.05f) {
            return 0f;
        }
        float t = in.age() % HOWL_PERIOD;
        return t < HOWL_LENGTH ? (float) Math.sin(t / HOWL_LENGTH * Math.PI) : 0f;
    }

    /**
     * The arms of a two-legged body ({@code arm_l}, {@code arm_r}, and their forearms {@code arm_l_low}, {@code arm_r_low}): they swing against the legs of their side while
     * it walks, breathe a little at rest, and swing up and over on the attack (the right, main-hand arm all the way, the left half as far). The forearm bends where its arm is
     * raised.
     */
    private static Delta arm(String id, Inputs in, float attack) {
        if (id.endsWith("_low")) {
            Delta up = arm(id.substring(0, id.length() - 4), in, attack);
            return new Delta(0.6f * Math.max(0f, -up.rx()) + 0.1f, 0, 0, 0);
        }
        boolean right = id.equals("r");
        if (!right && !id.equals("l")) {
            return Delta.NONE;
        }
        float walk = (float) Math.cos(in.limbSwing() * 0.6662f + (right ? 0f : Math.PI)) * 0.8f * in.limbSwingAmount();
        float breath = (float) Math.sin(in.age() * 0.09 + (right ? 0f : 1.3f)) * 0.03f;
        float swing = -(right ? 1.9f : 0.9f) * (float) Math.sin(attack * Math.PI);
        return new Delta(walk + swing, 0, (right ? -1f : 1f) * breath, 0);
    }

    /**
     * The guard of a two-legged body while its player blocks (a sword under Sword Blocking Mechanics, a shield), added to the arm's other motion: the guarding arm comes
     * up and across the chest as the vanilla block pose has it (forward 54 degrees, turned in 30), its forearm bent as a raised arm's is; the other arm a little forward.
     * {@code rightGuards}: the body's right arm holds the block. Every other bone: nothing.
     */
    public static Delta guard(String bone, boolean rightGuards) {
        if (!bone.startsWith("arm_")) {
            return Delta.NONE;
        }
        String id = bone.substring(4);
        boolean low = id.endsWith("_low");
        String side = low ? id.substring(0, id.length() - 4) : id;
        if (!side.equals("r") && !side.equals("l")) {
            return Delta.NONE;
        }
        boolean right = side.equals("r");
        boolean guarding = right == rightGuards;
        if (low) {
            return guarding ? new Delta(0.6f * GUARD_RAISE, 0, 0, 0) : Delta.NONE;
        }
        return guarding ? new Delta(-GUARD_RAISE, (right ? -1f : 1f) * GUARD_TURN, 0, 0) : new Delta(-0.25f, 0, 0, 0);
    }

    /** The vanilla block pose's arm: raised 54 degrees forward and turned 30 degrees in. */
    static final float GUARD_RAISE = 0.9424779f;
    static final float GUARD_TURN = 0.5235988f;

    private static Delta leg(String id, Inputs in) {
        if (id.endsWith("_low")) {
            // the lower leg bends back while the leg swings forward
            Delta up = leg(id.substring(0, id.length() - 4), in);
            return new Delta(0.8f * Math.max(0f, -up.rx()), 0, 0, 0);
        }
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
