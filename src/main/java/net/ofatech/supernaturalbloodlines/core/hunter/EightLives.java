package net.ofatech.supernaturalbloodlines.core.hunter;

import net.ofatech.supernaturalbloodlines.core.boss.ElixirRules;

/**
 * Eight Lives (R823): the numbers. {@code left} is the lives a holder still has (0 = not a holder); 8 at the start. A death with 2 or more left is a
 * revive, the death with 1 left is final. Pure.
 */
public final class EightLives {
    public static final int START = 8;
    public static final double ATTACK_PER_LIFE = 0.06;
    public static final double SPEED_PER_LIFE = 0.02;
    public static final double HEALTH_PER_LIFE = 2.0;

    private EightLives() {
    }

    public static boolean holds(int left) {
        return left >= 1;
    }

    public static boolean revives(int left) {
        return left >= 2;
    }

    public static boolean isFinal(int left) {
        return left == 1;
    }

    public static int after(int left) {
        return Math.max(0, left - 1);
    }

    public static int used(int left) {
        return holds(left) ? START - left : 0;
    }

    public static double attackBonus(int used) {
        return ATTACK_PER_LIFE * used;
    }

    public static double speedBonus(int used) {
        return SPEED_PER_LIFE * used;
    }

    public static double healthBonus(int used) {
        return HEALTH_PER_LIFE * used;
    }

    /** The deaths a life saves: the ones the Elixir would save too (no line death, no /kill, no turning, not the void). */
    public static boolean saves(ElixirRules.Kind kind) {
        return kind == ElixirRules.Kind.OTHER;
    }
}
