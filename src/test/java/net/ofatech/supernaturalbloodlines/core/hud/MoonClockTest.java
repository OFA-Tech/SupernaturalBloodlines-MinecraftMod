package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;
import org.junit.jupiter.api.Test;

class MoonClockTest {
    @Test
    void theShiftComesWhenTheRulesNightOfAFullMoonBegins() {
        assertEquals(MoonRule.NIGHT_START + 1, MoonClock.ticksUntilForcedShift(false, 0, 0));
        assertEquals(2_000, MoonClock.ticksUntilForcedShift(false, 0, MoonRule.NIGHT_START + 1 - 2_000));
        assertEquals(2_000, MoonClock.ticksUntilForcedShift(false, 0, 8L * 24_000 + MoonRule.NIGHT_START + 1 - 2_000));
        assertEquals(0, MoonClock.ticksUntilForcedShift(false, 0, MoonRule.NIGHT_START + 1));
        assertEquals(0, MoonClock.ticksUntilForcedShift(false, 0, MoonRule.NIGHT_END - 1));
    }

    @Test
    void itAgreesWithTheRuleForEveryTickOfTheDay() {
        // the warning is 0 exactly while MoonRule says the night is on: the HUD and the server cannot disagree
        for (long t = 0; t < 24_000; t++) {
            assertEquals(MoonRule.isFullMoonNight(false, 0, t), MoonClock.ticksUntilForcedShift(false, 0, t) == 0, "tick " + t);
        }
    }

    @Test
    void otherPhasesTheMorningAfterAndFixedTimeDimensionsHaveNoShift() {
        assertEquals(-1, MoonClock.ticksUntilForcedShift(false, 0, MoonRule.NIGHT_END));
        for (int phase = 1; phase < 8; phase++) {
            assertEquals(-1, MoonClock.ticksUntilForcedShift(false, phase, 5_000), "phase " + phase);
        }
        assertEquals(-1, MoonClock.ticksUntilForcedShift(true, 0, 5_000), "the Nether and the End report phase 0 forever");
    }

    @Test
    void dayTicksBecomeGameTicksAtTheServersDayClockSpeed() {
        assertEquals(2_000, MoonClock.realTicks(2_000, 1f));
        assertEquals(4_000, MoonClock.realTicks(2_000, 0.5f), "a slow night clock: each day tick takes two game ticks");
        assertEquals(1_000, MoonClock.realTicks(2_000, 2f));
        assertEquals(1_835, MoonClock.realTicks(2_000, 1.09f), "rounded up: the shift is never earlier than shown");
        assertEquals(2_000, MoonClock.realTicks(2_000, -1f), "no speed set: vanilla's one tick a tick");
        assertEquals(0, MoonClock.realTicks(0, 0.5f));
        assertEquals(-1, MoonClock.realTicks(-1, 0.5f));
    }

    @Test
    void theStateTellsWhyTheShiftWillOrWillNotCome() {
        assertEquals(MoonClock.State.NONE, MoonClock.state(false, true, true, true, true));
        assertEquals(MoonClock.State.NO_FORM, MoonClock.state(true, true, true, true, true), "no form: Werewolves has nothing to force, whatever else holds");
        assertEquals(MoonClock.State.SPARED_TONIGHT, MoonClock.state(true, false, true, true, false), "the eclipse or Shocked cancels every form, control or not");
        assertEquals(MoonClock.State.CONTROLLED, MoonClock.state(true, false, false, true, true));
        assertEquals(MoonClock.State.SPARED_TONIGHT, MoonClock.state(true, false, false, false, true));
        assertEquals(MoonClock.State.WILL_SHIFT, MoonClock.state(true, false, false, false, false));
    }

    @Test
    void theCountdownShowsBeforeTheNightAndTheOtherStatesThroughItToo() {
        assertEquals(true, MoonClock.shown(MoonClock.State.WILL_SHIFT, MoonClock.WARNING_TICKS));
        assertEquals(false, MoonClock.shown(MoonClock.State.WILL_SHIFT, MoonClock.WARNING_TICKS + 1));
        assertEquals(false, MoonClock.shown(MoonClock.State.WILL_SHIFT, 0), "during the night the wolf has shifted: no countdown");
        for (MoonClock.State s : new MoonClock.State[] {MoonClock.State.CONTROLLED, MoonClock.State.SPARED_TONIGHT, MoonClock.State.NO_FORM}) {
            assertEquals(true, MoonClock.shown(s, 0), s + " at night");
            assertEquals(true, MoonClock.shown(s, 100), s.name());
            assertEquals(false, MoonClock.shown(s, MoonClock.WARNING_TICKS + 1), s.name());
            assertEquals(false, MoonClock.shown(s, -1), s + " on another day");
        }
        assertEquals(false, MoonClock.shown(MoonClock.State.NONE, 100));
    }

    @Test
    void theClockIsMinutesAndSeconds() {
        assertEquals("1:40", MoonClock.clock(2_000));
        assertEquals("0:05", MoonClock.clock(100));
        assertEquals("0:00", MoonClock.clock(-3));
    }
}
