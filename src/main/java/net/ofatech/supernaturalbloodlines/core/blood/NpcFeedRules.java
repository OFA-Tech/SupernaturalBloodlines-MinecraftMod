package net.ofatech.supernaturalbloodlines.core.blood;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.blood.ForceFeedRules.Refusal;

/** Force-feeding a creature (R540, R541): who may be fed, and what the creature rises as if it dies carrying the blood. */
public final class NpcFeedRules {
    public enum Kind { VILLAGER, WEREWOLF }

    public enum Rises { NOTHING, VAMPIRE_VILLAGER, HYBRID }

    private NpcFeedRules() {
    }

    /**
     * @param enabled        {@code npc_force_feed}
     * @param feedable       the creature is a villager or a werewolf of the Werewolves mod
     * @param restrained     leashed, a pack Brother or snapped: cannot resist at any health
     * @return the refusal; {@code NOT_A_PLAYER} (free, nothing said) for a creature that is not fed at all, {@code NOT_WILLING} for one that can still resist
     */
    public static Optional<Refusal> check(boolean enabled, boolean feedable, float healthFraction, float healthLimit, boolean restrained) {
        if (!enabled || !feedable) {
            return Optional.of(Refusal.NOT_A_PLAYER);
        }
        return restrained || healthFraction <= healthLimit ? Optional.empty() : Optional.of(Refusal.NOT_WILLING);
    }

    /** What a creature of {@code kind} that dies carrying {@code blood} rises as; {@code transitionAccepts} is {@code TransitionBlood.accepts} for that blood. */
    public static Rises rises(Kind kind, BloodKind blood, boolean transitionAccepts) {
        return switch (kind) {
            case VILLAGER -> Rises.VAMPIRE_VILLAGER;
            case WEREWOLF -> transitionAccepts ? Rises.HYBRID : Rises.NOTHING;
        };
    }

    /** The blood is in the creature until game time {@code until}; 0 is none. */
    public static boolean carrying(long until, long now) {
        return until > now;
    }
}
