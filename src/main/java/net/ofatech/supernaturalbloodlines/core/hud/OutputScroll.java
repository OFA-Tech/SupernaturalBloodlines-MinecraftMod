package net.ofatech.supernaturalbloodlines.core.hud;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * The pure half of the skill output key (hold it and scroll): which slot a scroll goes to, how wheel deltas become whole notches, and what a slot shows. The value itself, its
 * step, its bounds and its storage are the skill's own ({@code ManasSkill.onScroll}, run on the server by ManasCore's {@code RequestSkillScrollPacket}): see
 * docs/compat/skill-output-audit.md.
 */
public final class OutputScroll {
    /** The most notches one scroll event sends: a free-spinning wheel or a trackpad fling must not jump a skill from one end of its range to the other. */
    public static final int MAX_NOTCHES = 3;
    /** The NBT keys Tensura's skills keep their output in, in the order they are looked for (Reflector/Fighter/Haki, the sight skills, Giantification, Reaper). */
    public static final List<String> TAGS = List.of("scale", "range", "size", "clones");
    /** Shown for a skill that scales but keeps its value under another key. */
    public static final String UNKNOWN = "\u00b1";

    private double carry;

    /**
     * Adds a wheel delta and returns the whole notches to send now, between -{@link #MAX_NOTCHES} and {@link #MAX_NOTCHES}. A trackpad sends fractions: they add up until
     * they make a notch (Tensura's Fighter drops a fraction, {@code (int) delta}). Turning the other way drops what was carried.
     */
    public int take(double delta) {
        if (!Double.isFinite(delta) || delta == 0) {
            return 0;
        }
        if (Math.signum(delta) != Math.signum(carry)) {
            carry = 0;
        }
        carry += delta;
        int whole = (int) carry;
        carry -= whole;
        return Math.max(-MAX_NOTCHES, Math.min(MAX_NOTCHES, whole));
    }

    public void reset() {
        carry = 0;
    }

    /** The slot a scroll goes to: the one whose key is held (Tensura's own way is its slot key plus the wheel), else the last one used; -1 for none. */
    public static int target(int heldSlot, int lastUsed) {
        return heldSlot >= 0 ? heldSlot : lastUsed;
    }

    /**
     * What a slot shows for a skill that scales: a share as a percentage ({@code scale} of 0 to 1), a size as a multiplier, anything else as its number.
     *
     * @param key   the tag key it was found under ({@link #TAGS}), null when none was
     * @param value its value
     */
    public static String label(@Nullable String key, double value) {
        if (key == null || !Double.isFinite(value)) {
            return UNKNOWN;
        }
        if (key.equals("scale") && value > 0 && value <= 1) {
            return Math.round(value * 100) + "%";
        }
        return (key.equals("size") ? "x" : "") + number(value);
    }

    private static String number(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText.decimal(v, 1);
    }
}
