package net.ofatech.supernaturalbloodlines.core.group;

import static net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import net.ofatech.supernaturalbloodlines.core.group.ReleaseRules.Member;
import org.junit.jupiter.api.Test;

class JoinAndReleaseRulesTest {
    private static Leader l(Species s, boolean vampire, boolean werewolf, boolean hunter) {
        return new Leader(s, vampire, werewolf, hunter, true);
    }

    private static final Leader HUMAN = l(Species.NONE, false, false, false);
    private static final Leader HUNTER = l(Species.NONE, false, false, true);
    private static final Leader VAMPIRE = l(Species.NONE, true, false, false);
    private static final Leader WITCH = l(Species.WITCH, false, false, false);
    private static final Leader HYBRID = l(Species.HYBRID, false, false, false);
    private static final Leader WEREWOLF = l(Species.NONE, false, true, false);
    private static final Leader NO_KIND = new Leader(Species.NONE, false, false, false, false);
    private static final Leader WITCH_HUNTER = l(Species.WITCH, false, false, true);

    private static GroupTypeSet one(GroupType t) {
        return GroupTypeSet.single(t);
    }

    @Test
    void aPackTakesEveryKind() {
        for (Leader k : List.of(HUMAN, HUNTER, VAMPIRE, WITCH, HYBRID, WEREWOLF, NO_KIND, WITCH_HUNTER)) {
            assertTrue(JoinRules.accepts(one(PACK), k), k.toString());
        }
    }

    @Test
    void aClanTakesVampireLikeKinds() {
        assertTrue(JoinRules.accepts(one(CLAN), VAMPIRE));
        assertTrue(JoinRules.accepts(one(CLAN), HYBRID));
        assertTrue(JoinRules.accepts(one(CLAN), l(Species.HERETIC, false, false, false)));
        assertFalse(JoinRules.accepts(one(CLAN), WITCH));
        assertFalse(JoinRules.accepts(one(CLAN), HUMAN));
        assertFalse(JoinRules.accepts(one(CLAN), WEREWOLF));
    }

    @Test
    void aCovenTakesWitchLikeKinds() {
        assertTrue(JoinRules.accepts(one(COVEN), WITCH));
        assertTrue(JoinRules.accepts(one(COVEN), l(Species.TRIBRID, false, false, false)));
        assertTrue(JoinRules.accepts(one(COVEN), l(Species.SIPHONER, false, false, false)));
        assertFalse(JoinRules.accepts(one(COVEN), HUMAN));
        assertFalse(JoinRules.accepts(one(COVEN), VAMPIRE));
    }

    @Test
    void aBrotherhoodTakesHumansAndHunters() {
        assertTrue(JoinRules.accepts(one(BROTHERHOOD), HUMAN));
        assertTrue(JoinRules.accepts(one(BROTHERHOOD), HUNTER));
        assertTrue(JoinRules.accepts(one(BROTHERHOOD), WITCH_HUNTER));
        assertFalse(JoinRules.accepts(one(BROTHERHOOD), WITCH));
        assertFalse(JoinRules.accepts(one(BROTHERHOOD), VAMPIRE));
        assertFalse(JoinRules.accepts(one(BROTHERHOOD), l(Species.SIPHONER, false, false, false)));
    }

    @Test
    void aMixedGroupTakesAnyOfItsTypes() {
        GroupTypeSet clanCoven = GroupTypeSet.of(CLAN, COVEN);
        assertTrue(JoinRules.accepts(clanCoven, VAMPIRE));
        assertTrue(JoinRules.accepts(clanCoven, WITCH));
        assertTrue(JoinRules.accepts(clanCoven, HYBRID));
        assertFalse(JoinRules.accepts(clanCoven, HUMAN));
        assertFalse(JoinRules.accepts(clanCoven, WEREWOLF));
        assertTrue(JoinRules.accepts(GroupTypeSet.of(PACK, CLAN), HUMAN));
    }

    @Test
    void aRaceWithNoKindFitsOnlyAPack() {
        assertTrue(JoinRules.accepts(one(PACK), NO_KIND));
        assertFalse(JoinRules.accepts(one(CLAN), NO_KIND));
        assertFalse(JoinRules.accepts(one(COVEN), NO_KIND));
        assertFalse(JoinRules.accepts(one(BROTHERHOOD), NO_KIND));
    }

    @Test
    void aSwitchedOffTypeDoesNotAdmitAndTheMainStaysWhenAllAreOff() {
        GroupTypeSet clanCoven = GroupTypeSet.of(CLAN, COVEN);
        GroupTypeSet noClan = JoinRules.effective(clanCoven, t -> t != CLAN, true);
        assertFalse(JoinRules.accepts(noClan, VAMPIRE));
        assertTrue(JoinRules.accepts(noClan, WITCH));
        assertEquals(COVEN, noClan.main());
        assertEquals(one(CLAN), JoinRules.effective(clanCoven, t -> false, true));
    }

    @Test
    void aGroupWhoseEveryTypeIsOffIsOffAndOneHoldingAPackNever() {
        GroupTypeSet clanCoven = GroupTypeSet.of(CLAN, COVEN);
        assertTrue(JoinRules.allOff(JoinRules.effective(clanCoven, t -> false, true), t -> false));
        assertFalse(JoinRules.allOff(JoinRules.effective(clanCoven, t -> t != CLAN, true), t -> t != CLAN));
        assertFalse(JoinRules.allOff(JoinRules.effective(GroupTypeSet.of(PACK, CLAN), t -> t == PACK, true), t -> t == PACK));
        assertTrue(JoinRules.allOff(JoinRules.effective(one(CLAN), t -> false, false), t -> false));
    }

    @Test
    void multiOffUsesOnlyTheMain() {
        GroupTypeSet effective = JoinRules.effective(GroupTypeSet.of(PACK, CLAN), t -> true, false);
        assertEquals(one(PACK), effective);
        assertEquals(one(CLAN), JoinRules.effective(GroupTypeSet.of(CLAN, PACK), t -> true, false));
    }

    @Test
    void theJoinerAndEveryMemberTheyBringMustFit() {
        GroupTypeSet coven = one(COVEN);
        assertTrue(JoinRules.allFit(coven, List.of(WITCH)));
        assertTrue(JoinRules.allFit(coven, List.of(WITCH, WITCH)));
        assertFalse(JoinRules.allFit(coven, List.of(WITCH, HUMAN, WITCH)));
        assertTrue(JoinRules.allFit(coven, List.of()));
    }

    private static Member m(UUID id, Leader k) {
        return new Member(id, true, false, k);
    }

    @Test
    void aMemberWhoFitsNothingIsReleasedAfterTheGrace() {
        UUID a = UUID.randomUUID();
        GroupTypeSet coven = one(COVEN);
        ReleaseRules.Result first = ReleaseRules.plan(coven, List.of(m(a, HUMAN)), 1000, Map.of(), 30_000);
        assertTrue(first.release().isEmpty());
        assertEquals(1000L, first.unfitSince().get(a));
        assertTrue(ReleaseRules.plan(coven, List.of(m(a, HUMAN)), 30_999, first.unfitSince(), 30_000).release().isEmpty());
        assertEquals(List.of(a), ReleaseRules.plan(coven, List.of(m(a, HUMAN)), 31_000, first.unfitSince(), 30_000).release());
    }

    @Test
    void graceZeroReleasesAtOnce() {
        UUID a = UUID.randomUUID();
        assertEquals(List.of(a), ReleaseRules.plan(one(COVEN), List.of(m(a, HUMAN)), 5, Map.of(), 0).release());
    }

    @Test
    void aMemberWhoFitsAgainLosesTheirClock() {
        UUID a = UUID.randomUUID();
        Map<UUID, Long> clocks = new HashMap<>(Map.of(a, 0L));
        assertTrue(ReleaseRules.plan(one(COVEN), List.of(m(a, WITCH)), 50_000, clocks, 30_000).unfitSince().isEmpty());
    }

    @Test
    void theLeaderAnUnreadableMemberAndAPackAreNeverReleased() {
        UUID a = UUID.randomUUID();
        assertTrue(ReleaseRules.plan(one(COVEN), List.of(new Member(a, true, true, HUMAN)), 99, Map.of(a, 0L), 0).release().isEmpty());
        assertTrue(ReleaseRules.plan(one(COVEN), List.of(new Member(a, false, false, HUMAN)), 99, Map.of(a, 0L), 0).release().isEmpty());
        assertTrue(ReleaseRules.plan(GroupTypeSet.of(PACK, CLAN), List.of(m(a, HUMAN)), 99, Map.of(a, 0L), 0).release().isEmpty());
    }

    @Test
    void aClockInTheFutureReleasesNobodyAndAClockOfSomeoneUnlistedIsDropped() {
        UUID a = UUID.randomUUID();
        UUID gone = UUID.randomUUID();
        ReleaseRules.Result r = ReleaseRules.plan(one(COVEN), List.of(m(a, HUMAN)), 100, Map.of(a, 500L, gone, 1L), 0);
        assertTrue(r.release().isEmpty());
        assertFalse(r.unfitSince().containsKey(gone));
    }

    @Test
    void aMemberWhoFitsOnlyTheMainTypeStays() {
        UUID a = UUID.randomUUID();
        assertTrue(ReleaseRules.plan(GroupTypeSet.of(CLAN, COVEN), List.of(m(a, VAMPIRE)), 99, Map.of(a, 0L), 0).release().isEmpty());
    }

    @Test
    void routes() {
        assertEquals(ChallengeRoute.Route.GAME_OF_KINGS, ChallengeRoute.unnamed(GroupTypeSet.of(PACK, CLAN)));
        assertEquals(ChallengeRoute.Route.WRONG_TYPE, ChallengeRoute.unnamed(one(PACK)));
        assertEquals(ChallengeRoute.Route.WRONG_TYPE, ChallengeRoute.unnamed(one(COVEN)));
        assertEquals(ChallengeRoute.Route.PACK_DUEL, ChallengeRoute.named(GroupTypeSet.of(PACK, COVEN), true, false));
        assertEquals(ChallengeRoute.Route.REGENT_CALL, ChallengeRoute.named(GroupTypeSet.of(PACK, COVEN), false, true));
        assertEquals(ChallengeRoute.Route.PACK_DUEL, ChallengeRoute.named(GroupTypeSet.of(PACK, COVEN), false, false));
        assertEquals(ChallengeRoute.Route.REGENT_CALL, ChallengeRoute.named(one(COVEN), false, false));
        assertEquals(ChallengeRoute.Route.WRONG_TYPE, ChallengeRoute.named(one(CLAN), false, false));
        assertEquals(Optional.of(ChallengeRoute.Route.PACK_DUEL), ChallengeRoute.acceptOrder(Optional.of(1L), Optional.of(2L)));
        assertEquals(Optional.of(ChallengeRoute.Route.GAME_OF_KINGS), ChallengeRoute.acceptOrder(Optional.of(3L), Optional.of(2L)));
        assertEquals(Optional.of(ChallengeRoute.Route.GAME_OF_KINGS), ChallengeRoute.acceptOrder(Optional.empty(), Optional.of(2L)));
        assertEquals(Optional.empty(), ChallengeRoute.acceptOrder(Optional.empty(), Optional.empty()));
    }

    @Test
    void setSwitchSaysWhatWasLostAndGained() {
        var s = GroupSwitch.plan(GroupTypeSet.of(PACK, CLAN), GroupTypeSet.of(PACK, COVEN)).orElseThrow();
        assertEquals(List.of(CLAN), s.lost());
        assertEquals(List.of(COVEN), s.gained());
        assertFalse(s.mainChanged());
        assertTrue(GroupSwitch.plan(GroupTypeSet.of(PACK, CLAN), GroupTypeSet.of(PACK, CLAN)).isEmpty());
        var main = GroupSwitch.plan(GroupTypeSet.of(PACK, CLAN), GroupTypeSet.of(CLAN, PACK)).orElseThrow();
        assertTrue(main.lost().isEmpty() && main.gained().isEmpty() && main.mainChanged());
        assertTrue(GroupSwitch.dormant(one(PACK), CLAN));
        assertFalse(GroupSwitch.dormant(GroupTypeSet.of(PACK, CLAN), CLAN));
        assertFalse(GroupSwitch.dormant(one(PACK), null));
    }

    @Test
    void firstHeirAsksInOrder() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertEquals(Optional.of(b), GroupSuccession.firstHeir(List.of(PACK, CLAN, COVEN), t -> t == CLAN || t == COVEN ? Optional.of(t == CLAN ? b : a) : Optional.empty()));
        assertEquals(Optional.empty(), GroupSuccession.firstHeir(List.of(PACK), t -> Optional.empty()));
    }

    @Test
    void theIconCyclesEveryFortyTicksMainFirstAndReduceMotionHoldsTheMain() {
        GroupTypeSet s = GroupTypeSet.of(CLAN, PACK, COVEN);
        assertEquals("clan", GroupIcons.frame(s, true, 0, false));
        assertEquals("clan", GroupIcons.frame(s, true, 39, false));
        assertEquals("pack", GroupIcons.frame(s, true, 40, false));
        assertEquals("coven", GroupIcons.frame(s, true, 80, false));
        assertEquals("clan", GroupIcons.frame(s, true, 120, false));
        assertEquals("clan", GroupIcons.frame(s, true, 80, true));
        assertEquals("pack", GroupIcons.frame(s, false, 80, false));
        assertEquals("coven", GroupIcons.frame(one(COVEN), true, 400, false));
    }
}
