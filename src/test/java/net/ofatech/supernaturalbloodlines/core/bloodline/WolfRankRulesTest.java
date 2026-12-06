package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import org.junit.jupiter.api.Test;

class WolfRankRulesTest {
    private static WolfState wolf(Rank rank) {
        return WolfState.NONE.toBuilder().lineage(Lineage.BITTEN).rank(rank).build();
    }

    @Test
    void aRankLeftBehindOutsideTheWerewolvesIsStale() {
        for (Rank rank : new Rank[] {Rank.OMEGA, Rank.BETA, Rank.ALPHA}) {
            for (Species species : new Species[] {Species.NONE, Species.WITCH, Species.SIPHONER}) {
                assertTrue(WolfRankRules.stale(wolf(rank), species, false), rank + " " + species);
            }
        }
        assertTrue(WolfRankRules.stale(WolfState.NONE.toBuilder().lineage(Lineage.BORN).build(), Species.NONE, false), "a lineage with no rank is left over too");
    }

    @Test
    void aWerewolfKeepsTheirRank() {
        assertFalse(WolfRankRules.stale(wolf(Rank.OMEGA), Species.NONE, true));
        assertFalse(WolfRankRules.stale(wolf(Rank.ALPHA), Species.WITCH, true));
    }

    @Test
    void aTrueAlphaKeepsTheRankDormant() {
        assertFalse(WolfRankRules.stale(wolf(Rank.TRUE_ALPHA), Species.NONE, false));
    }

    @Test
    void aHybridTypeOrAnyOtherSpeciesIsLeftToItsOwnRules() {
        for (Species species : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID, Species.ORIGINAL, Species.HERETIC, Species.AUGUSTINE}) {
            assertFalse(WolfRankRules.stale(wolf(Rank.OMEGA), species, false), species.name());
        }
    }

    @Test
    void aPlayerWithNothingOfTheWolfLayerHasNothingToClear() {
        assertFalse(WolfRankRules.stale(WolfState.NONE, Species.NONE, false));
    }

    @Test
    void theRankShowsOnlyWhileTheWerewolfTypeIsTheirsNow() {
        assertEquals(Rank.OMEGA, WolfRankRules.shown(wolf(Rank.OMEGA), SupernaturalRace.WEREWOLF));
        assertEquals(Rank.ALPHA, WolfRankRules.shown(wolf(Rank.ALPHA), SupernaturalRace.HYBRID));
        assertEquals(Rank.NONE, WolfRankRules.shown(wolf(Rank.OMEGA), SupernaturalRace.VAMPIRE), "an Omega left beside Vampire");
        assertEquals(Rank.NONE, WolfRankRules.shown(wolf(Rank.TRUE_ALPHA), SupernaturalRace.HUMAN), "a dormant True Alpha shows no rank");
        assertEquals(Rank.TRUE_ALPHA, WolfRankRules.shown(wolf(Rank.TRUE_ALPHA), SupernaturalRace.WEREWOLF), "and shows it again on rejoining");
    }
}
