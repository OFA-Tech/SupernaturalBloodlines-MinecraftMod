package net.ofatech.supernaturalbloodlines.core.blood;

import org.jetbrains.annotations.Nullable;

/** What one drink does to the drinker (R364): the only place that decides, for every bottle and every route, as a pure table. */
public final class BloodBottleRules {
    /** HUMAN = no faction or a Ghoul, outside the turning; HUMAN_IN_TURNING is the same already in the turning; werewolf faction players are WEREWOLF*; anyone else is OTHER. */
    public enum Drinker { HUMAN, HUMAN_IN_TURNING, WEREWOLF, WEREWOLF_IN_TRANSITION, OTHER }

    /**
     * @param canMark              vampire blood would change this drinker (a human outside the turning)
     * @param turningWouldComplete human blood would finish this drinker's turning
     * @param unstable             the drinker's transition is already ruined
     * @param thirsty              a hybrid type whose thirst is not full, with Werewolves loaded
     * @param venomed              the drinker has werewolf venom
     */
    public record Body(Drinker drinker, boolean canMark, boolean turningWouldComplete, boolean unstable, boolean thirsty, boolean venomed) {
    }

    /**
     * @param kind             null = human blood
     * @param startsTransition the source may start the hybrid transition under {@code hybrid_transition_blood}
     * @param lineDead         the kind names a sire and that Original's line is dead
     */
    public record Drink(@Nullable BloodKind kind, boolean startsTransition, boolean lineDead) {
        public static final Drink HUMAN_BLOOD = new Drink(null, false, false);
    }

    /** PASS: the table does not touch the click (a vampire drinks human blood through Vampirism). REFUSED: nothing happens and the bottle is kept. */
    public enum Effect { MARK, MARK_AND_NAME_SIRE, TRANSITION_BLOOD, UNSTABLE, FEED_TURNING, THIRST, CURE_VENOM, DEAD_LINE, NO_EFFECT, REFUSED, PASS }

    private BloodBottleRules() {
    }

    public static Effect decide(Body body, Drink drink) {
        BloodKind kind = drink.kind();
        if (kind == null) {
            return humanBlood(body);
        }
        Effect e = switch (body.drinker()) {
            case HUMAN -> body.canMark() ? (kind.namesSire() ? Effect.MARK_AND_NAME_SIRE : Effect.MARK) : Effect.REFUSED;
            case HUMAN_IN_TURNING, OTHER -> Effect.REFUSED;
            case WEREWOLF -> kind.namesSire() && drink.startsTransition() ? Effect.TRANSITION_BLOOD : Effect.NO_EFFECT;
            case WEREWOLF_IN_TRANSITION -> kind.namesSire() && drink.startsTransition() ? Effect.TRANSITION_BLOOD : Effect.UNSTABLE;
        };
        if (e == Effect.REFUSED && body.venomed()) {
            // a venomed drinker starts the same drink for every kind and uses the bottle up (D2): a refusal would tell a free test of the kind
            e = kind.curesVenom() ? Effect.CURE_VENOM : Effect.NO_EFFECT;
        }
        // a dead line only cures (R366): whatever the blood would have done to name a sire, or the venom it cured, it says the blood has gone still
        boolean sireNaming = e == Effect.MARK_AND_NAME_SIRE || e == Effect.TRANSITION_BLOOD || e == Effect.CURE_VENOM && kind.namesSire();
        return drink.lineDead() && sireNaming ? Effect.DEAD_LINE : e;
    }

    private static Effect humanBlood(Body body) {
        if (body.drinker() == Drinker.WEREWOLF_IN_TRANSITION && !body.unstable()) {
            return Effect.UNSTABLE;
        }
        if (body.drinker() == Drinker.HUMAN_IN_TURNING && body.turningWouldComplete()) {
            return Effect.FEED_TURNING;
        }
        return body.thirsty() ? Effect.THIRST : Effect.PASS;
    }

    /** Whether a drink of this kind also takes the drinker's werewolf venom away (R366): any consumed drink of a hybrid kind does. */
    public static boolean cures(Body body, Drink drink, Effect effect) {
        return body.venomed() && drink.kind() != null && drink.kind().curesVenom() && effect != Effect.REFUSED && effect != Effect.PASS;
    }

    public static boolean usesUpBottle(Effect effect) {
        return effect != Effect.REFUSED && effect != Effect.PASS;
    }
}
