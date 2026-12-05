package net.ofatech.supernaturalbloodlines.core.spirit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

class CommunionRulesTest {
    private static final Set<Spirit> ALL = EnumSet.allOf(Spirit.class);
    private static final Set<Spirit> NONE = EnumSet.noneOf(Spirit.class);

    private static CommunionRules.Facts at(long dayTime, boolean raining, boolean thundering, int y, boolean water, boolean overworld, int moon) {
        return new CommunionRules.Facts(dayTime, raining, thundering, y, water, overworld, moon);
    }

    private static CommunionRules.Facts clearDay() {
        return at(1000, false, false, 64, false, true, 0);
    }

    @Test
    void ifritNeedsDaylightAndAClearSky() {
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.FIRE, clearDay(), ALL));
        assertEquals(Optional.of("fire.day"), CommunionRules.refusal(Spirit.FIRE, at(14000, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("fire.sky"), CommunionRules.refusal(Spirit.FIRE, at(1000, true, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("fire.sky"), CommunionRules.refusal(Spirit.FIRE, at(1000, false, true, 64, false, true, 0), ALL));
    }

    @Test
    void aSwitchedOffConditionIsNotAsked() {
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.FIRE, at(14000, true, true, 64, false, true, 0), NONE));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.DARK, clearDay(), NONE));
    }

    @Test
    void undineNeedsRainOrWater() {
        assertEquals(Optional.of("water"), CommunionRules.refusal(Spirit.WATER, clearDay(), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.WATER, at(1000, true, false, 64, false, true, 0), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.WATER, at(1000, false, false, 64, true, true, 0), ALL));
    }

    @Test
    void sylphideNeedsHeightOrAThunderstorm() {
        assertEquals(Optional.of("wind"), CommunionRules.refusal(Spirit.WIND, at(1000, false, false, 100, false, true, 0), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.WIND, at(1000, false, false, 101, false, true, 0), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.WIND, at(1000, true, true, 64, false, true, 0), ALL));
    }

    @Test
    void warGnomeNeedsToBeUnderground() {
        assertEquals(Optional.of("earth"), CommunionRules.refusal(Spirit.EARTH, at(1000, false, false, 40, false, true, 0), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.EARTH, at(1000, false, false, 39, false, true, 0), ALL));
    }

    @Test
    void lightNeedsNoonInTheOverworldUnderAClearSky() {
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.LIGHT, at(6500, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.LIGHT, at(5500, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("light.noon"), CommunionRules.refusal(Spirit.LIGHT, at(6501, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("light.noon"), CommunionRules.refusal(Spirit.LIGHT, at(5499, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("light.sky"), CommunionRules.refusal(Spirit.LIGHT, at(6000, true, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("light.dimension"), CommunionRules.refusal(Spirit.LIGHT, at(6000, false, false, 64, false, false, 0), ALL));
    }

    @Test
    void darknessNeedsMidnightOnANewMoon() {
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.DARK, at(18000, false, false, 64, false, true, 4), ALL));
        assertEquals(Optional.empty(), CommunionRules.refusal(Spirit.DARK, at(18000 + 24000L * 3, false, false, 64, false, true, 4), ALL));
        assertEquals(Optional.of("dark.midnight"), CommunionRules.refusal(Spirit.DARK, at(17000, false, false, 64, false, true, 4), ALL));
        assertEquals(Optional.of("dark.moon"), CommunionRules.refusal(Spirit.DARK, at(18000, false, false, 64, false, true, 0), ALL));
        assertEquals(Optional.of("dark.dimension"), CommunionRules.refusal(Spirit.DARK, at(18000, false, false, 64, false, false, 4), ALL));
    }

    @Test
    void theCooldownRunsFromTheStartAndEndsAtItsTime() {
        Map<String, Long> none = Map.of();
        assertEquals(0, CommunionRules.cooldownLeft(none, Spirit.FIRE, 500));
        Map<String, Long> started = CommunionRules.startCooldown(none, Spirit.FIRE, 1000, 3);
        assertEquals(1000 + 72000, started.get("fire"));
        assertEquals(72000, CommunionRules.cooldownLeft(started, Spirit.FIRE, 1000));
        assertEquals(1, CommunionRules.cooldownLeft(started, Spirit.FIRE, 1000 + 72000 - 1));
        assertEquals(0, CommunionRules.cooldownLeft(started, Spirit.FIRE, 1000 + 72000));
        assertEquals(0, CommunionRules.cooldownLeft(started, Spirit.WATER, 1000), "another spirit has its own clock");
        assertEquals(started.get("fire"), CommunionRules.startCooldown(started, Spirit.WATER, 1000, 3).get("fire"), "starting one keeps the others");
    }

    @Test
    void aWitchTypeMayCallAndAnyoneMayWhenThereAreNoSpecies() {
        for (Species s : Species.values()) {
            boolean witchType = s == Species.WITCH || s == Species.HERETIC || s == Species.TRIBRID || s == Species.SIPHONER;
            assertEquals(witchType, CommunionRules.casterAllowed(s, true), s + " with the species part on");
            assertTrue(CommunionRules.casterAllowed(s, false), s + " with the species part off");
        }
    }

    @Test
    void theContractMaskIsOneBitPerSpiritAndFullWhenAllSixAreHeld() {
        assertEquals(0, ContractMask.of(Set.of()));
        assertEquals(0b000101, ContractMask.of(Set.of(Spirit.FIRE, Spirit.WIND)));
        assertTrue(ContractMask.has(0b000101, Spirit.WIND));
        assertFalse(ContractMask.has(0b000101, Spirit.WATER));
        assertFalse(ContractMask.complete(0b011111));
        assertTrue(ContractMask.complete(0b111111));
        assertEquals(Set.of(Spirit.WATER, Spirit.DARK), ContractMask.spirits(0b100010));
    }

    @Test
    void theArenaHoldsTheSpiritInsideTheRadius() {
        assertFalse(ArenaRules.outside(0, 0, 10, 10, 16));
        assertTrue(ArenaRules.outside(0, 0, 16, 1, 16));
        double[] back = ArenaRules.clamp(0, 0, 32, 0, 16);
        assertEquals(15, back[0], 1e-9);
        assertEquals(0, back[1], 1e-9);
        double[] same = ArenaRules.clamp(5, 5, 6, 6, 16);
        assertEquals(6, same[0], 1e-9);
        assertEquals(6, same[1], 1e-9);
    }

    @Test
    void anArenaEndsAtItsDeadline() {
        assertFalse(ArenaRules.expired(11999, 12000));
        assertTrue(ArenaRules.expired(12000, 12000));
    }

    @Test
    void everySpiritHasADistinctIdAndContractItem() {
        assertEquals(6, Spirit.values().length);
        assertEquals(6, java.util.Arrays.stream(Spirit.values()).map(Spirit::id).distinct().count());
        assertEquals("spirit_contract_fire", Spirit.FIRE.contractItem());
        assertEquals(Optional.of(Spirit.DARK), Spirit.byId("dark"));
        assertEquals(Optional.empty(), Spirit.byId("space"));
    }
}
