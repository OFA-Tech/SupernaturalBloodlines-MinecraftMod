package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PingRuleTest {
    @Test
    void aPingOfAShownAuthorOnTheGroundIsKept() {
        assertEquals(PingRule.Action.KEEP, PingRule.decide(Optional.of(SeenAs.SHOWN), Optional.empty()));
    }

    @Test
    void aPingOfAnAuthorWeDoNotKnowIsKept() {
        assertEquals(PingRule.Action.KEEP, PingRule.decide(Optional.empty(), Optional.empty()), "someone out of sight or another mod's entity: nothing of ours to hide");
    }

    @Test
    void aCreatureAnInvisibleOrACloakedAuthorLosesTheirNameAndHead() {
        assertEquals(PingRule.Action.ANONYMISE, PingRule.decide(Optional.of(SeenAs.CREATURE), Optional.empty()));
        assertEquals(PingRule.Action.ANONYMISE, PingRule.decide(Optional.of(SeenAs.INVISIBLE), Optional.empty()));
        assertEquals(PingRule.Action.ANONYMISE, PingRule.decide(Optional.of(SeenAs.CLOAKED), Optional.empty()));
    }

    @Test
    void aPingThatFollowsAnInvisiblePlayerIsRemoved() {
        assertEquals(PingRule.Action.REMOVE, PingRule.decide(Optional.of(SeenAs.SHOWN), Optional.of(SeenAs.INVISIBLE)));
    }

    @Test
    void aPingThatFollowsACreatureOrAShownPlayerStays() {
        assertEquals(PingRule.Action.KEEP, PingRule.decide(Optional.of(SeenAs.SHOWN), Optional.of(SeenAs.CREATURE)));
        assertEquals(PingRule.Action.KEEP, PingRule.decide(Optional.of(SeenAs.SHOWN), Optional.of(SeenAs.SHOWN)));
    }

    @Test
    void removingBeatsAnonymising() {
        assertEquals(PingRule.Action.REMOVE, PingRule.decide(Optional.of(SeenAs.CREATURE), Optional.of(SeenAs.INVISIBLE)));
    }
}
