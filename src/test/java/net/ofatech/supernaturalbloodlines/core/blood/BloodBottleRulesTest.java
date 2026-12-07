package net.ofatech.supernaturalbloodlines.core.blood;

import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.HUMAN;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.HUMAN_IN_TURNING;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.OTHER;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.WEREWOLF;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.WEREWOLF_IN_TRANSITION;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.CURE_VENOM;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.DEAD_LINE;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.FEED_TURNING;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.MARK;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.MARK_AND_NAME_SIRE;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.NO_EFFECT;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.PASS;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.REFUSED;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.THIRST;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.TRANSITION_BLOOD;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect.UNSTABLE;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.cures;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.decide;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.usesUpBottle;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.COMMON_VAMPIRE;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.HERETIC;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.HYBRID;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.ORIGINAL;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.ORIGINAL_HYBRID;
import static net.ofatech.supernaturalbloodlines.core.blood.BloodKind.TRIBRID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Body;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drink;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect;
import org.junit.jupiter.api.Test;

/** Every cell of the R364 table (batch B): one decide() for every drink. */
class BloodBottleRulesTest {
    @Test
    void forcedOnAVenomedTargetOnlyAHybridKindGivesTheCure() {
        Body venomedOther = new Body(OTHER, false, false, false, false, true);
        for (BloodKind k : BloodKind.values()) {
            Effect forced = ForceFeedRules.withoutConsent(decide(venomedOther, drink(k)));
            assertEquals(k.curesVenom() ? CURE_VENOM : NO_EFFECT, forced, k.name());
        }
    }

    private static final BloodKind[] NOT_NAMING = {COMMON_VAMPIRE, HYBRID, TRIBRID, HERETIC};

    private static Body body(Drinker d) {
        return new Body(d, false, false, false, false, false);
    }

    private static Body canMark(Drinker d) {
        return new Body(d, true, false, false, false, false);
    }

    private static Drink drink(BloodKind k) {
        return new Drink(k, false, false);
    }

    private static Drink starting(BloodKind k) {
        return new Drink(k, true, false);
    }

    private static Drink dead(BloodKind k, boolean starts) {
        return new Drink(k, starts, true);
    }

    @Test
    void humanWhoCanBeMarked() {
        assertEquals(MARK_AND_NAME_SIRE, decide(canMark(HUMAN), drink(ORIGINAL)));
        assertEquals(MARK_AND_NAME_SIRE, decide(canMark(HUMAN), drink(ORIGINAL_HYBRID)));
        for (BloodKind k : NOT_NAMING) {
            assertEquals(MARK, decide(canMark(HUMAN), drink(k)), k.name());
        }
    }

    @Test
    void humanWhoCannotBeMarkedIsRefused() {
        for (BloodKind k : BloodKind.values()) {
            assertEquals(REFUSED, decide(body(HUMAN), drink(k)), k.name());
        }
    }

    @Test
    void humanInTheTurningIsRefusedEveryKind() {
        for (BloodKind k : BloodKind.values()) {
            assertEquals(REFUSED, decide(body(HUMAN_IN_TURNING), drink(k)), k.name());
            assertEquals(REFUSED, decide(canMark(HUMAN_IN_TURNING), drink(k)), k.name() + " canMark");
        }
    }

    @Test
    void werewolf() {
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF), starting(ORIGINAL_HYBRID)));
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF), starting(ORIGINAL)));
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF), starting(TRIBRID)), "a tribrid's blood names the tribrid for the transition");
        assertEquals(NO_EFFECT, decide(body(WEREWOLF), starting(HYBRID)), "a plain hybrid's blood never does");
        assertEquals(NO_EFFECT, decide(body(WEREWOLF), drink(TRIBRID)));
        assertEquals(NO_EFFECT, decide(body(WEREWOLF), drink(ORIGINAL)));
        assertEquals(NO_EFFECT, decide(body(WEREWOLF), drink(ORIGINAL_HYBRID)));
        for (BloodKind k : NOT_NAMING) {
            assertEquals(NO_EFFECT, decide(body(WEREWOLF), drink(k)), k.name());
        }
    }

    @Test
    void werewolfInTransition() {
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF_IN_TRANSITION), starting(ORIGINAL)));
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF_IN_TRANSITION), starting(ORIGINAL_HYBRID)));
        assertEquals(TRANSITION_BLOOD, decide(body(WEREWOLF_IN_TRANSITION), starting(TRIBRID)));
        assertEquals(UNSTABLE, decide(body(WEREWOLF_IN_TRANSITION), starting(HYBRID)));
        assertEquals(UNSTABLE, decide(body(WEREWOLF_IN_TRANSITION), drink(ORIGINAL)));
        assertEquals(UNSTABLE, decide(body(WEREWOLF_IN_TRANSITION), drink(COMMON_VAMPIRE)));
        for (BloodKind k : NOT_NAMING) {
            assertEquals(UNSTABLE, decide(body(WEREWOLF_IN_TRANSITION), drink(k)), k.name());
        }
    }

    @Test
    void otherIsRefused() {
        for (BloodKind k : BloodKind.values()) {
            assertEquals(REFUSED, decide(body(OTHER), drink(k)), k.name());
            assertEquals(REFUSED, decide(canMark(OTHER), starting(k)), k.name() + " canMark");
        }
    }

    @Test
    void deadLine() {
        assertEquals(DEAD_LINE, decide(canMark(HUMAN), dead(ORIGINAL_HYBRID, false)));
        assertEquals(DEAD_LINE, decide(canMark(HUMAN), dead(ORIGINAL, false)));
        assertEquals(DEAD_LINE, decide(body(WEREWOLF), dead(ORIGINAL_HYBRID, true)));
        assertEquals(DEAD_LINE, decide(body(WEREWOLF_IN_TRANSITION), dead(ORIGINAL, true)));
        assertEquals(MARK, decide(canMark(HUMAN), dead(COMMON_VAMPIRE, false)));
        assertEquals(NO_EFFECT, decide(body(WEREWOLF), dead(ORIGINAL, false)), "a werewolf the blood would not start anyway hears nothing about the line");
        assertEquals(REFUSED, decide(body(HUMAN_IN_TURNING), dead(ORIGINAL, false)));
    }

    @Test
    void venom() {
        Body venomedOther = new Body(OTHER, false, false, false, false, true);
        assertEquals(CURE_VENOM, decide(venomedOther, drink(HYBRID)));
        assertEquals(CURE_VENOM, decide(venomedOther, drink(ORIGINAL_HYBRID)));
        assertEquals(CURE_VENOM, decide(venomedOther, drink(TRIBRID)));
        // D2: a venomed drinker starts the same drink for every kind and uses the bottle up: a refusal would be a free test of the kind
        assertEquals(NO_EFFECT, decide(venomedOther, drink(COMMON_VAMPIRE)));
        assertEquals(NO_EFFECT, decide(venomedOther, drink(ORIGINAL)));
        assertEquals(NO_EFFECT, decide(venomedOther, drink(HERETIC)));
        for (BloodKind k : BloodKind.values()) {
            assertTrue(usesUpBottle(decide(venomedOther, drink(k))), k.name());
        }
        Body venomedHuman = new Body(HUMAN, true, false, false, false, true);
        assertTrue(cures(venomedHuman, drink(ORIGINAL_HYBRID), MARK_AND_NAME_SIRE));
        assertFalse(cures(venomedHuman, drink(ORIGINAL_HYBRID), REFUSED));
        assertFalse(cures(venomedHuman, drink(ORIGINAL_HYBRID), PASS));
        assertFalse(cures(venomedHuman, drink(COMMON_VAMPIRE), MARK));
        assertFalse(cures(body(HUMAN), drink(HYBRID), MARK));
        assertFalse(cures(venomedHuman, Drink.HUMAN_BLOOD, PASS));
    }

    @Test
    void deadLineBottleOfAHybridKindStillCuresAVenomedVampire() {
        Body venomedOther = new Body(OTHER, false, false, false, false, true);
        assertEquals(DEAD_LINE, decide(venomedOther, dead(ORIGINAL_HYBRID, false)), "cured, and told the blood has gone still");
        assertTrue(cures(venomedOther, dead(ORIGINAL_HYBRID, false), DEAD_LINE));
        assertEquals(REFUSED, decide(body(OTHER), dead(ORIGINAL_HYBRID, false)), "not venomed: kept, and nothing about the line");
        assertEquals(CURE_VENOM, decide(venomedOther, dead(HYBRID, false)), "a kind that names no sire has no line to be dead");
        Body venomedHuman = new Body(HUMAN, true, false, false, false, true);
        assertEquals(DEAD_LINE, decide(venomedHuman, dead(ORIGINAL_HYBRID, false)));
        assertTrue(cures(venomedHuman, dead(ORIGINAL_HYBRID, false), DEAD_LINE));
    }

    @Test
    void humanBlood() {
        Drink h = Drink.HUMAN_BLOOD;
        assertEquals(UNSTABLE, decide(body(WEREWOLF_IN_TRANSITION), h));
        assertEquals(PASS, decide(new Body(WEREWOLF_IN_TRANSITION, false, false, true, false, false), h));
        assertEquals(FEED_TURNING, decide(new Body(HUMAN_IN_TURNING, false, true, false, false, false), h));
        assertEquals(PASS, decide(body(HUMAN_IN_TURNING), h));
        assertEquals(THIRST, decide(new Body(WEREWOLF, false, false, false, true, false), h));
        assertEquals(PASS, decide(body(WEREWOLF), h));
        assertEquals(UNSTABLE, decide(new Body(WEREWOLF_IN_TRANSITION, false, false, false, true, false), h), "the transition goes first");
        assertEquals(PASS, decide(body(HUMAN), h));
        assertEquals(PASS, decide(body(OTHER), h));
    }

    @Test
    void humanBloodHasNoKindSoItIsNeverRefusedAndNeverCures() {
        Body venomed = new Body(OTHER, true, true, false, false, true);
        assertEquals(PASS, decide(venomed, Drink.HUMAN_BLOOD));
        assertFalse(cures(venomed, Drink.HUMAN_BLOOD, PASS));
    }

    @Test
    void usesUpBottleUnlessRefusedOrPassed() {
        for (Effect e : Effect.values()) {
            assertEquals(e != REFUSED && e != PASS, usesUpBottle(e), e.name());
        }
    }

    @Test
    void noRefusalDependsOnKindExceptTheVenomCure() {
        boolean[] flags = {false, true};
        for (Drinker d : Drinker.values()) {
            for (boolean canMark : flags) {
                for (boolean would : flags) {
                    for (boolean unstable : flags) {
                        for (boolean thirsty : flags) {
                            for (boolean starts : flags) {
                                for (boolean lineDead : flags) {
                                    Body clean = new Body(d, canMark, would, unstable, thirsty, false);
                                    Set<BloodKind> refused = EnumSet.noneOf(BloodKind.class);
                                    for (BloodKind k : BloodKind.values()) {
                                        if (decide(clean, new Drink(k, starts, lineDead)) == REFUSED) {
                                            refused.add(k);
                                        }
                                    }
                                    String at = clean + " starts=" + starts + " lineDead=" + lineDead;
                                    assertTrue(refused.isEmpty() || refused.size() == BloodKind.values().length, "a refusal depends on the kind: " + at + " " + refused);
                                    Body venomed = new Body(d, canMark, would, unstable, thirsty, true);
                                    for (BloodKind k : BloodKind.values()) {
                                        Effect plain = decide(clean, new Drink(k, starts, lineDead));
                                        Effect withVenom = decide(venomed, new Drink(k, starts, lineDead));
                                        Effect cured = lineDead && k.namesSire() ? DEAD_LINE : CURE_VENOM;
                                        assertNotEquals(REFUSED, withVenom, k + " " + at + ": a venomed drinker is never refused");
                                        assertEquals(plain == REFUSED ? (k.curesVenom() ? cured : NO_EFFECT) : plain, withVenom, k + " " + at);
                                    }
                                    // D4 (R368): forced on a venomed body the only difference between kinds is the cure a hybrid kind still gives
                                    Effect venomedCommon = ForceFeedRules.withoutConsent(decide(venomed, new Drink(BloodKind.COMMON_VAMPIRE, starts, false)));
                                    for (BloodKind k : BloodKind.values()) {
                                        Effect forced = ForceFeedRules.withoutConsent(decide(venomed, new Drink(k, starts, false)));
                                        assertTrue(forced == venomedCommon || (k.curesVenom() && forced == CURE_VENOM), k + " " + at + ": forced on a venomed body gives " + forced + " (common gives " + venomedCommon + ")");
                                    }
                                    // the forced path (no consent, the line alive): what the target hears is the same for every kind (R368)
                                    Effect forcedFirst = null;
                                    for (BloodKind k : BloodKind.values()) {
                                        Effect forced = ForceFeedRules.withoutConsent(decide(clean, new Drink(k, starts, false)));
                                        assertTrue(forced != Effect.MARK_AND_NAME_SIRE && forced != Effect.TRANSITION_BLOOD && forced != Effect.UNSTABLE && forced != Effect.DEAD_LINE, k + " " + at + ": " + forced);
                                        if (forcedFirst == null) {
                                            forcedFirst = forced;
                                        }
                                        assertEquals(forcedFirst, forced, k + " " + at + ": the forced effect depends on the kind");
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}