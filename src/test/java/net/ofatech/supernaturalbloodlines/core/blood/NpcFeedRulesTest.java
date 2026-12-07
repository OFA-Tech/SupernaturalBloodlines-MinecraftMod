package net.ofatech.supernaturalbloodlines.core.blood;

import static net.ofatech.supernaturalbloodlines.core.blood.ForceFeedRules.Refusal.NOT_A_PLAYER;
import static net.ofatech.supernaturalbloodlines.core.blood.ForceFeedRules.Refusal.NOT_WILLING;
import static net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Kind.VILLAGER;
import static net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Kind.WEREWOLF;
import static net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Rises.HYBRID;
import static net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Rises.NOTHING;
import static net.ofatech.supernaturalbloodlines.core.blood.NpcFeedRules.Rises.VAMPIRE_VILLAGER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class NpcFeedRulesTest {
    @Test
    void aSwitchedOffOrUnknownCreatureIsNotAPlayerAndFreeToMisclick() {
        assertEquals(Optional.of(NOT_A_PLAYER), NpcFeedRules.check(false, true, 0.1f, 0.3f, false));
        assertEquals(Optional.of(NOT_A_PLAYER), NpcFeedRules.check(true, false, 0.1f, 0.3f, false));
    }

    @Test
    void aHealthyFreeCreatureIsRefusedButAWeakOrRestrainedOneIsNot() {
        assertEquals(Optional.of(NOT_WILLING), NpcFeedRules.check(true, true, 1f, 0.3f, false));
        assertEquals(Optional.of(NOT_WILLING), NpcFeedRules.check(true, true, 0.31f, 0.3f, false));
        assertEquals(Optional.empty(), NpcFeedRules.check(true, true, 0.3f, 0.3f, false), "at the limit is weak enough, as for a player");
        assertEquals(Optional.empty(), NpcFeedRules.check(true, true, 1f, 0.3f, true), "leashed, bonded or snapped cannot resist at any health");
    }

    @Test
    void anyVampireBloodTurnsAVillagerAndNothingElseDoes() {
        for (BloodKind k : BloodKind.values()) {
            assertEquals(VAMPIRE_VILLAGER, NpcFeedRules.rises(VILLAGER, k, false), k.name());
        }
    }

    @Test
    void onlyBloodATransitionAcceptsTurnsAWerewolfIntoAHybrid() {
        assertEquals(HYBRID, NpcFeedRules.rises(WEREWOLF, BloodKind.ORIGINAL_HYBRID, true));
        assertEquals(NOTHING, NpcFeedRules.rises(WEREWOLF, BloodKind.COMMON_VAMPIRE, false), "plain vampire blood does nothing");
        assertEquals(NOTHING, NpcFeedRules.rises(WEREWOLF, BloodKind.ORIGINAL, false));
    }

    @Test
    void theBloodIsCarriedUntilItsTimeIsUp() {
        assertTrue(NpcFeedRules.carrying(100, 99));
        assertFalse(NpcFeedRules.carrying(100, 100));
        assertFalse(NpcFeedRules.carrying(0, 0));
    }
}
