package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.clean;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.human;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.join;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.online;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.vampire;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.witch;

import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers.TalkingDuelist;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupLead;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupRelease;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupSwitcher;
import net.ofatech.supernaturalbloodlines.parts.species.group.Groups;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.group.clan.ClanScope;
import net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenScope;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;

/** Plan 20e: one group holds several types; who may join, perks by member, release, the lead. */
@PrefixGameTestTemplate(false)
public final class MultiTypeGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MultiTypeGameTests() {
    }

    private static TalkingDuelist of(GameTestHelper helper, double x, Species species) {
        TalkingDuelist p = human(helper, x);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        return p;
    }

    private static GroupTypeSet set(GameTestHelper helper, UUID leader) {
        return Groups.typeSetOfGroup(helper.getLevel(), leader);
    }

    private static boolean has(GameTestHelper helper, ServerPlayer leader, GroupType... types) {
        GroupTypeSet s = set(helper, leader.getUUID());
        for (GroupType t : types) {
            if (!s.has(t)) {
                return false;
            }
        }
        return s.ordered().size() == types.length;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridLeadsAPackAndClanAndTheMainIsThePack(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.HYBRID);
        TalkingDuelist member = human(helper, 2.5);
        online(leader, member);
        GroupsConfig.override("join_rules_enabled", true);
        GroupsConfig.override("open_founding", true);
        try {
            helper.assertTrue(join(leader, member), "a pack takes a human");
            helper.assertTrue(has(helper, leader, GroupType.PACK, GroupType.CLAN), "the set is " + set(helper, leader.getUUID()).ids());
            helper.assertTrue(Groups.typeOf(member) == GroupType.PACK, "the main type is " + Groups.typeOf(member));
            helper.assertTrue(ClanScope.isClan(helper.getLevel(), leader.getUUID()), "the group has the clan type");
            helper.assertTrue(!ClanScope.fits(member) && ClanScope.fits(leader), "a human fits no clan, a hybrid does");
        } finally {
            clean(helper, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHereticsGroupTakesWitchesAndVampiresAndRefusesHumans(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.HERETIC);
        TalkingDuelist wicca = witch(helper, 2.5);
        TalkingDuelist vamp = vampire(helper, 3.5);
        TalkingDuelist plain = human(helper, 4.5);
        online(leader, wicca, vamp, plain);
        GroupsConfig.override("join_rules_enabled", true);
        try {
            helper.assertTrue(join(leader, wicca), "a coven side takes a witch");
            helper.assertTrue(join(leader, vamp), "a clan side takes a vampire");
            helper.assertTrue(has(helper, leader, GroupType.COVEN, GroupType.CLAN), "the set is " + set(helper, leader.getUUID()).ids());
            helper.assertTrue(!join(leader, plain), "a human is refused");
            helper.assertTrue(!PackIndex.get(helper.getLevel()).inPack(plain.getUUID()), "the refused human is in the group");
        } finally {
            clean(helper, leader, wicca, vamp, plain);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRefusalIsTheGenericOneAndTheInviteLooksAtNothing(GameTestHelper helper) {
        TalkingDuelist leader = witch(helper, 1.5);
        TalkingDuelist plain = human(helper, 2.5);
        online(leader, plain);
        GroupsConfig.override("join_rules_enabled", true);
        try {
            helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand.invite(leader, plain) == null, "the invite refused a human");
            int told = leader.received();
            String token = net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand.requests().tokenOf(leader.getUUID(), plain.getUUID()).orElseThrow();
            String refusal = GroupTestKit.key(net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand.accept(plain, token));
            helper.assertTrue(refusal.endsWith(".refused.coven"), "the refusal is " + refusal);
            helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand.requests().tokenOf(leader.getUUID(), plain.getUUID()).isEmpty(), "the token survived the refusal");
            helper.assertTrue(leader.received() == told, "the leader was told something by the refusal");
        } finally {
            clean(helper, leader, plain);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void joinRulesOffAdmitsEveryone(GameTestHelper helper) {
        TalkingDuelist leader = witch(helper, 1.5);
        TalkingDuelist plain = human(helper, 2.5);
        online(leader, plain);
        GroupsConfig.override("join_rules_enabled", false);
        try {
            helper.assertTrue(join(leader, plain), "a human was refused with the join rules off");
        } finally {
            clean(helper, leader, plain);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireCuredIsReleasedFromAClanAfterTheGraceAndOnlyTheyHearIt(GameTestHelper helper) {
        TalkingDuelist leader = vampire(helper, 1.5);
        TalkingDuelist member = vampire(helper, 2.5);
        TalkingDuelist other = vampire(helper, 3.5);
        online(leader, member, other);
        GroupsConfig.override("join_rules_enabled", true);
        long[] clock = {1_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(leader, member) && join(leader, other), "no clan");
            VampirismAPI.factionPlayerHandler(member).leaveFaction(false);
            GroupRelease.group(helper.getLevel().getServer(), leader.getUUID());
            helper.assertTrue(index.inPack(member.getUUID()), "released at once, before the grace");
            clock[0] += 29_000;
            GroupRelease.group(helper.getLevel().getServer(), leader.getUUID());
            helper.assertTrue(index.inPack(member.getUUID()), "released before the grace");
            clock[0] += 2_000;
            GroupRelease.group(helper.getLevel().getServer(), leader.getUUID());
            helper.assertTrue(!index.inPack(member.getUUID()), "not released after the grace");
            helper.assertTrue(member.received("supernaturalbloodlines.group.released.clan"), "the released was not told");
            helper.assertTrue(!leader.received("supernaturalbloodlines.group.released.clan") && !other.received("supernaturalbloodlines.group.released.clan"), "somebody else was told");
            helper.assertTrue(GroupIndex.get(helper.getLevel()).banUntil("type:clan", member.getUUID()) == 0, "a ban was written");
        } finally {
            clean(helper, leader, member, other);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPackAndTheLeaderAreNeverReleased(GameTestHelper helper) {
        TalkingDuelist hybrid = of(helper, 1.5, Species.HYBRID);
        TalkingDuelist plain = human(helper, 2.5);
        TalkingDuelist wicca = witch(helper, 3.5);
        TalkingDuelist human2 = human(helper, 4.5);
        online(hybrid, plain, wicca, human2);
        GroupsConfig.override("join_rules_enabled", true);
        long[] clock = {1_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        GroupsConfig.override("open_founding", true);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(hybrid, plain), "no pack");
            clock[0] += 10_000_000;
            GroupRelease.group(helper.getLevel().getServer(), hybrid.getUUID());
            helper.assertTrue(index.inPack(plain.getUUID()), "a pack released a human");
            helper.assertTrue(!join(wicca, human2) && !index.inPack(human2.getUUID()), "a coven took a human");
            clock[0] += 10_000_000;
            GroupRelease.group(helper.getLevel().getServer(), hybrid.getUUID());
            helper.assertTrue(index.isLeader(hybrid.getUUID()), "the leader was released");
        } finally {
            clean(helper, hybrid, plain, wicca, human2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void releaseOffKeepsAMisfitAsAPerklessMember(GameTestHelper helper) {
        TalkingDuelist leader = vampire(helper, 1.5);
        TalkingDuelist member = vampire(helper, 2.5);
        online(leader, member);
        GroupsConfig.override("join_rules_enabled", true);
        long[] clock = {1_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        try {
            helper.assertTrue(join(leader, member), "no clan");
            GroupsConfig.override("release_unfit_members", false);
            VampirismAPI.factionPlayerHandler(member).leaveFaction(false);
            clock[0] += 10_000_000;
            GroupRelease.group(helper.getLevel().getServer(), leader.getUUID());
            helper.assertTrue(PackIndex.get(helper.getLevel()).inPack(member.getUUID()), "released with release off");
            helper.assertTrue(!ClanScope.appliesTo(helper.getLevel(), leader.getUUID(), member), "a misfit kept the clan perks");
        } finally {
            clean(helper, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchMemberOfAHereticsGroupFitsNoClanAndAHybridFitsOne(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.HERETIC);
        TalkingDuelist wicca = witch(helper, 2.5);
        TalkingDuelist vamp = vampire(helper, 3.5);
        online(leader, wicca, vamp);
        try {
            helper.assertTrue(join(leader, wicca) && join(leader, vamp), "no group");
            helper.assertTrue(!ClanScope.appliesTo(helper.getLevel(), leader.getUUID(), wicca), "a witch got a clan perk");
            helper.assertTrue(ClanScope.appliesTo(helper.getLevel(), leader.getUUID(), vamp), "a vampire got no clan perk");
            helper.assertTrue(CovenScope.appliesTo(helper.getLevel(), leader.getUUID(), wicca) && !CovenScope.appliesTo(helper.getLevel(), leader.getUUID(), vamp), "coven perks went to the wrong member");
            TalkingDuelist hybrid = of(helper, 4.5, Species.HYBRID);
            helper.assertTrue(ClanScope.fits(hybrid), "a hybrid does not fit a clan");
        } finally {
            clean(helper, leader, wicca, vamp);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void multiOffReadsTheMainOnlyAndTheRowsComeBack(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.HYBRID);
        TalkingDuelist member = human(helper, 2.5);
        online(leader, member);
        GroupsConfig.override("open_founding", true);
        try {
            helper.assertTrue(join(leader, member), "no group");
            GroupsConfig.override("multi_type_groups", false);
            helper.assertTrue(has(helper, leader, GroupType.PACK), "multi off holds " + set(helper, leader.getUUID()).ids());
            GroupsConfig.override("multi_type_groups", null);
            helper.assertTrue(has(helper, leader, GroupType.PACK, GroupType.CLAN), "the rows did not come back: " + set(helper, leader.getUUID()).ids());
        } finally {
            clean(helper, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLegacyGroupAdoptsItsSetSilentlyAndAGrowingSetIsToldOnce(GameTestHelper helper) {
        TalkingDuelist leader = witch(helper, 1.5);
        TalkingDuelist member = witch(helper, 2.5);
        online(leader, member);
        try {
            helper.assertTrue(join(leader, member), "no coven");
            GroupIndex groups = GroupIndex.get(helper.getLevel());
            UUID group = groups.existingGroupOf(leader.getUUID()).orElseThrow();
            int before = member.received();
            helper.assertTrue(GroupSwitcher.refresh(leader).isEmpty() && member.received() == before, "a refresh with nothing new switched or told");
            BloodlineAccess.set(leader, BloodlineState.NONE.toBuilder().species(Species.TRIBRID).witchLayer(true).build());
            helper.assertTrue(groups.rawTypeSet(group).orElseThrow().has(GroupType.PACK) && groups.rawTypeSet(group).orElseThrow().has(GroupType.CLAN) && groups.rawTypeSet(group).orElseThrow().has(GroupType.COVEN),
                    "the set is " + groups.rawTypeSet(group));
            helper.assertTrue(member.count("supernaturalbloodlines.group.types_changed.pack_clan_coven") == 1, "the notice was told " + member.count("supernaturalbloodlines.group.types_changed.pack_clan_coven") + " times");
            helper.assertTrue(GroupSwitcher.refresh(leader).isEmpty(), "the same set switched twice");
        } finally {
            clean(helper, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOldLeaderTakesTheNextRankOfEveryTypeAndTheNewLeaderHoldsNone(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.HERETIC);
        TalkingDuelist next = witch(helper, 2.5);
        online(leader, next);
        try {
            helper.assertTrue(join(leader, next), "no group");
            GroupIndex groups = GroupIndex.get(helper.getLevel());
            groups.setRank(next.getUUID(), GroupRank.ELDER);
            GroupLead.handOver(helper.getLevel().getServer(), PackIndex.get(helper.getLevel()), leader.getUUID(), next.getUUID(), Groups.typeSetOfGroup(helper.getLevel(), leader.getUUID()));
            helper.assertTrue(groups.rankOf(leader.getUUID(), GroupType.CLAN) == GroupRank.DAY_WALKER, "the old leader is no Day Walker");
            helper.assertTrue(groups.rankOf(leader.getUUID(), GroupType.COVEN) == GroupRank.ELDER, "the old leader is no Elder");
            helper.assertTrue(groups.rankOf(next.getUUID(), GroupType.COVEN) == GroupRank.NONE && groups.rankOf(next.getUUID(), GroupType.CLAN) == GroupRank.NONE, "the new leader holds a row");
        } finally {
            clean(helper, leader, next);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theJoinTableByKind(GameTestHelper helper) {
        TalkingDuelist wicca = witch(helper, 1.5);
        TalkingDuelist vamp = vampire(helper, 2.5);
        TalkingDuelist plain = human(helper, 3.5);
        TalkingDuelist hunt = GroupTestKit.hunter(helper, 4.5);
        TalkingDuelist boss = human(helper, 5.5);
        TalkingDuelist coven2 = witch(helper, 6.5);
        online(wicca, vamp, plain, hunt, boss, coven2);
        GroupsConfig.override("join_rules_enabled", true);
        GroupsConfig.override("open_founding", true);
        try {
            helper.assertTrue(!join(wicca, vamp), "a vampire joined a coven");
            helper.assertTrue(!join(wicca, plain), "a human joined a coven");
            helper.assertTrue(join(wicca, coven2), "a witch could not join a coven");
            helper.assertTrue(join(boss, hunt) && Groups.typeOf(hunt) == GroupType.BROTHERHOOD, "a hunter could not join a brotherhood");
            helper.assertTrue(!join(boss, vamp), "a vampire joined a brotherhood");
            helper.assertTrue(!join(boss, GroupTestKit.witch(helper, 7.5)), "a witch joined a brotherhood");
            online(wicca, vamp, plain, hunt, boss, coven2);
        } finally {
            clean(helper, wicca, vamp, plain, hunt, boss, coven2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theUpgradeSweepReleasesAMixedLegacyCovenWithOneNoticeEach(GameTestHelper helper) {
        TalkingDuelist leader = witch(helper, 1.5);
        TalkingDuelist sister = witch(helper, 2.5);
        TalkingDuelist plain = human(helper, 3.5);
        online(leader, sister, plain);
        long[] clock = {1_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(leader, sister) && join(leader, plain), "the legacy coven was not built (join rules off, as before the upgrade)");
            GroupsConfig.override("join_rules_enabled", true);
            GroupRelease.group(helper.getLevel().getServer(), leader.getUUID());
            helper.assertTrue(index.inPack(plain.getUUID()), "released before the grace");
            clock[0] += 31_000;
            GroupRelease.sweep(helper.getLevel().getServer());
            helper.assertTrue(!index.inPack(plain.getUUID()) && index.inPack(sister.getUUID()), "the sweep released the wrong member");
            GroupRelease.sweep(helper.getLevel().getServer());
            helper.assertTrue(plain.count("supernaturalbloodlines.group.released.coven") == 1, "the human heard " + plain.count("supernaturalbloodlines.group.released.coven") + " notices");
            helper.assertTrue(!sister.received("supernaturalbloodlines.group.released.coven") && !leader.received("supernaturalbloodlines.group.released.coven"), "somebody else was told");
        } finally {
            clean(helper, leader, sister, plain);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void typesAreRecomputedFromTheNewLeaderAndWhoFitsNothingIsReleased(GameTestHelper helper) {
        TalkingDuelist heretic = of(helper, 1.5, Species.HERETIC);
        TalkingDuelist vamp = vampire(helper, 2.5);
        TalkingDuelist wicca = witch(helper, 3.5);
        online(heretic, vamp, wicca);
        long[] clock = {1_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        GroupsConfig.override("join_rules_enabled", true);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(heretic, vamp) && join(heretic, wicca), "no group");
            helper.assertTrue(has(helper, heretic, GroupType.CLAN, GroupType.COVEN), "the set is " + set(helper, heretic.getUUID()).ids());
            GroupLead.handOver(helper.getLevel().getServer(), index, heretic.getUUID(), vamp.getUUID(), Groups.typeSetOfGroup(helper.getLevel(), heretic.getUUID()));
            GroupSwitcher.refresh(vamp);
            helper.assertTrue(has(helper, vamp, GroupType.CLAN), "the new leader's set is " + set(helper, vamp.getUUID()).ids());
            GroupRelease.group(helper.getLevel().getServer(), vamp.getUUID());
            clock[0] += 31_000;
            GroupRelease.group(helper.getLevel().getServer(), vamp.getUUID());
            helper.assertTrue(!index.inPack(wicca.getUUID()), "the witch stayed in a clan");
            helper.assertTrue(index.inPack(heretic.getUUID()), "the old leader, a heretic, was released from a clan she fits");
        } finally {
            clean(helper, heretic, vamp, wicca);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLostTypeGoesDormantAndItsRankComesBackWithIt(GameTestHelper helper) {
        TalkingDuelist leader = of(helper, 1.5, Species.TRIBRID);
        TalkingDuelist vamp = vampire(helper, 2.5);
        online(leader, vamp);
        GroupsConfig.override("join_rules_enabled", true);
        GroupsConfig.override("open_founding", true);
        GroupsConfig.override("release_unfit_members", false);
        try {
            helper.assertTrue(join(leader, vamp), "no group");
            GroupIndex.get(helper.getLevel()).setRank(vamp.getUUID(), GroupRank.DAY_WALKER);
            helper.assertTrue(ClanScope.dayWalker(helper.getLevel(), vamp.getUUID()), "no Day Walker in a tribrid's group");
            BloodlineAccess.set(leader, BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).build());
            GroupSwitcher.refresh(leader);
            helper.assertTrue(!set(helper, leader.getUUID()).has(GroupType.CLAN) && !ClanScope.dayWalker(helper.getLevel(), vamp.getUUID()), "the clan did not go dormant");
            BloodlineAccess.set(leader, BloodlineState.NONE.toBuilder().species(Species.TRIBRID).witchLayer(true).build());
            GroupSwitcher.refresh(leader);
            helper.assertTrue(ClanScope.dayWalker(helper.getLevel(), vamp.getUUID()), "the Day Walker rank did not come back with the clan");
        } finally {
            clean(helper, leader, vamp);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRegentCallEndsWhenTheLeadMovesByAnotherRoute(GameTestHelper helper) {
        TalkingDuelist regent = witch(helper, 1.5);
        TalkingDuelist a = witch(helper, 2.5);
        TalkingDuelist b = witch(helper, 3.5);
        online(regent, a, b);
        try {
            helper.assertTrue(join(regent, a) && join(regent, b), "no coven");
            GroupIndex groups = GroupIndex.get(helper.getLevel());
            UUID group = groups.existingGroupOf(regent.getUUID()).orElseThrow();
            groups.openVote(group, net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind.REGENT, a.getUUID(), b.getUUID(), PackIndex.now(), 0);
            helper.assertTrue(groups.openVotes(group).size() == 1, "the call did not open");
            GroupLead.handOver(helper.getLevel().getServer(), PackIndex.get(helper.getLevel()), regent.getUUID(), b.getUUID(), GroupTypeSet.single(GroupType.COVEN));
            helper.assertTrue(groups.openVotes(group).stream().noneMatch(v -> v.kind == net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind.REGENT), "the Regent call survived another route");
        } finally {
            clean(helper, regent, a, b);
        }
        helper.succeed();
    }
}