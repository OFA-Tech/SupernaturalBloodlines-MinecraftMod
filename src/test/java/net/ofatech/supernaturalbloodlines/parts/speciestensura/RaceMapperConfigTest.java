package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RaceMapperConfigTest {
    @AfterEach
    void clearOverrides() {
        RaceMapperConfig.overrideBloodfiendToVampire(null);
        RaceMapperConfig.overrideDirewolfToWerewolf(null);
        RaceMapperConfig.overrideSpiritWolfToWerewolf(null);
        for (String key : new String[] {"race_map_enabled", "race_map_ghoul", "race_map_wolves", "race_map_beastfolk", "race_map_login"}) {
            RaceMapperConfig.override(key, null);
        }
    }

    @Test
    void defaultsAreOn() {
        assertTrue(RaceMapperConfig.bloodfiendToVampire());
        assertTrue(RaceMapperConfig.direwolfToWerewolf());
        assertTrue(RaceMapperConfig.spiritWolfToWerewolf());
    }

    @Test
    void overridesTakePrecedence() {
        RaceMapperConfig.overrideBloodfiendToVampire(false);
        assertFalse(RaceMapperConfig.bloodfiendToVampire());
        RaceMapperConfig.overrideBloodfiendToVampire(true);
        assertTrue(RaceMapperConfig.bloodfiendToVampire());
    }

    @Test
    void bloodfiendLevelFloorsHaveFiveDefaults() {
        assertEquals(5, RaceMapperConfig.bloodfiendLevelFloors().size());
    }

    @Test
    void everyKindSwitchIsOnByDefault() {
        var sw = RaceMapperConfig.switches("tensura:ghoul");
        assertTrue(sw.enabled() && sw.ghoul() && sw.wolves() && sw.beastfolk() && sw.bloodfiend());
        assertTrue(RaceMapperConfig.login());
    }

    @Test
    void theMasterSwitchIsReadFromItsOwnKey() {
        RaceMapperConfig.override("race_map_enabled", false);
        assertFalse(RaceMapperConfig.switches("tensura:ghoul").enabled());
        RaceMapperConfig.override("race_map_enabled", null);
        assertTrue(RaceMapperConfig.switches("tensura:ghoul").enabled());
    }

    @Test
    void theKindSwitchesAreIndependent() {
        RaceMapperConfig.override("race_map_ghoul", false);
        var sw = RaceMapperConfig.switches("tensura:ghoul");
        assertFalse(sw.ghoul());
        assertTrue(sw.wolves() && sw.beastfolk() && sw.bloodfiend());
        RaceMapperConfig.override("race_map_ghoul", null);
        RaceMapperConfig.override("race_map_beastfolk", false);
        assertFalse(RaceMapperConfig.switches("tensura:beastfolk").beastfolk());
        assertTrue(RaceMapperConfig.switches("tensura:beastfolk").ghoul());
    }

    @Test
    void theDirewolfAndSpiritWolfSwitchesStillGovernTheirOwnRaces() {
        RaceMapperConfig.overrideDirewolfToWerewolf(false);
        assertFalse(RaceMapperConfig.switches("mysticism:direwolf").wolves());
        assertTrue(RaceMapperConfig.switches("mysticism:divine_wolf").wolves());
        assertTrue(RaceMapperConfig.switches("mysticism:gale_spirit_wolf").wolves());
        RaceMapperConfig.overrideDirewolfToWerewolf(null);
        RaceMapperConfig.overrideSpiritWolfToWerewolf(false);
        assertFalse(RaceMapperConfig.switches("mysticism:gale_spirit_wolf").wolves());
        assertTrue(RaceMapperConfig.switches("mysticism:direwolf").wolves());
    }

    @Test
    void theWolvesSwitchGovernsEveryWolf() {
        RaceMapperConfig.override("race_map_wolves", false);
        for (String id : new String[] {"mysticism:direwolf", "mysticism:divine_wolf", "mysticism:gale_spirit_wolf", "mysticism:black_fang"}) {
            assertFalse(RaceMapperConfig.switches(id).wolves(), id);
        }
    }
}