package net.ofatech.supernaturalbloodlines.parts.artifacts.touch;

/**
 * What a creature feels from what it holds or carries (R551 to R554), as pure logic: who it is ({@link Kind}) and what it has ({@link Carried}) give what
 * happens ({@link Outcome}). {@link Touch} reads the player and applies the outcome.
 */
public final class TouchRules {
    private TouchRules() {
    }

    /** {@code ashBound}: what Mountain Ash stops; {@code vampire}: vampire kinds; {@code werewolf}: werewolf kinds (a hybrid is both). */
    public record Kind(boolean ashBound, boolean vampire, boolean werewolf) {
    }

    /** {@code *InHand}: in the main or off hand; the others: anywhere on the player (hands included). */
    public record Carried(boolean looseAsh, boolean jarCarried, boolean jarInHand, boolean vervainInHand, boolean wolfsbaneInHand,
            boolean vervainPouch, boolean wolfsbanePouch, boolean garlicInHand) {
    }

    public record Outcome(boolean dropAsh, boolean weakness, boolean slowness, boolean burn, boolean garlic) {
    }

    public static Outcome decide(Kind kind, Carried c) {
        boolean burn = kind.vampire() && c.vervainInHand() || kind.werewolf() && c.wolfsbaneInHand();
        boolean weakness = burn
                || kind.ashBound() && c.jarCarried()
                || kind.vampire() && c.vervainPouch()
                || kind.werewolf() && c.wolfsbanePouch();
        return new Outcome(kind.ashBound() && c.looseAsh(), weakness, kind.ashBound() && c.jarInHand(), burn, kind.vampire() && c.garlicInHand());
    }
}
