package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.clean;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.human;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.hunter;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.join;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.key;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.online;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.vampire;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.witch;

import com.mojang.brigadier.CommandDispatcher;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.core.group.NoGroup;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers.TalkingDuelist;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupCommand;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupGate;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupViews;
import net.ofatech.supernaturalbloodlines.parts.species.group.Groups;
import net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenGovernance;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;

/** Plan 20a, R240 to R243, R249: founding, joining, leaving, kicking and allying in groups of every type. Runs with or without Werewolves. */
@PrefixGameTestTemplate(false)
public final class GroupInviteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private GroupInviteGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchInvitesAndAHumanJoinsACoven(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist h = human(helper, 2.5);
        online(w, h);
        try {
            helper.assertTrue(join(w, h), "the human could not join the coven");
            helper.assertTrue(Groups.typeOf(h) == GroupType.COVEN, "the member's group is " + Groups.typeOf(h));
            helper.assertTrue(Groups.typeOf(w) == GroupType.COVEN, "the leader's group is " + Groups.typeOf(w));
            helper.assertTrue(w.received("supernaturalbloodlines.group.invited.coven") && h.received("supernaturalbloodlines.group.joined.coven"), "the coven was not named: " + w.received());
        } finally {
            clean(helper, w, h);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireFoundsAClan(GameTestHelper helper) {
        TalkingDuelist v = vampire(helper, 1.5);
        TalkingDuelist h = human(helper, 2.5);
        online(v, h);
        try {
            helper.assertTrue(join(v, h) && Groups.typeOf(h) == GroupType.CLAN, "no clan: " + Groups.typeOf(v));
            helper.assertTrue(GroupIndex.get(helper.getLevel()).existingGroupOf(v.getUUID()).map(g -> GroupIndex.get(helper.getLevel()).typeOf(g)).orElse(null) == GroupType.CLAN, "the stored type is not CLAN");
        } finally {
            clean(helper, v, h);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterFoundsABrotherhoodAndAHumanJoins(GameTestHelper helper) {
        TalkingDuelist hu = hunter(helper, 1.5);
        TalkingDuelist h = human(helper, 2.5);
        online(hu, h);
        try {
            helper.assertTrue(join(hu, h) && Groups.typeOf(h) == GroupType.BROTHERHOOD, "no brotherhood: " + Groups.typeOf(hu));
        } finally {
            clean(helper, hu, h);
        }
        helper.succeed();
    }

    /** R476: the tab, icon and page of a player in no group are those of the kind they would lead, and the server says so without naming anybody. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWithNoGroupIsShownTheKindTheyWouldLead(GameTestHelper helper) {
        TalkingDuelist v = vampire(helper, 1.5);
        TalkingDuelist w = witch(helper, 2.5);
        TalkingDuelist hu = hunter(helper, 3.5);
        TalkingDuelist h = human(helper, 4.5);
        online(v, w, hu, h);
        try {
            GroupView clan = GroupViews.of(v);
            helper.assertTrue(!clan.hasGroup() && clan.types().equals(GroupTypeSet.single(GroupType.CLAN)) && clan.viewerRank() == GroupView.LEADER && clan.fits(GroupType.CLAN),
                    "a vampire with no group is not shown a clan they may found: " + clan);
            GroupView coven = GroupViews.of(w);
            helper.assertTrue(coven.types().equals(GroupTypeSet.single(GroupType.COVEN)) && coven.viewerRank() == GroupView.LEADER, "a witch is not shown a coven: " + coven);
            GroupView brotherhood = GroupViews.of(hu);
            helper.assertTrue(brotherhood.types().equals(GroupTypeSet.single(GroupType.BROTHERHOOD)) && brotherhood.viewerRank() == GroupView.LEADER, "a hunter is not shown a brotherhood: " + brotherhood);
            GroupView human = GroupViews.of(h);
            helper.assertTrue(human.types().equals(GroupTypeSet.single(GroupType.BROTHERHOOD)) && human.viewerRank() == GroupView.NOT_IN && !NoGroup.general(human),
                    "a plain human leads a brotherhood in name only: " + human);
            for (GroupView v0 : new GroupView[] {clan, coven, brotherhood, human}) {
                helper.assertTrue(v0.members().isEmpty() && v0.leaderName().isEmpty() && v0.viewerRanks() == 0, "the view names somebody: " + v0);
            }
            GroupsConfig.override("brotherhood_enabled", false);
            helper.assertTrue(NoGroup.general(GroupViews.of(h)), "a kind the server has off is still shown to a human");
            helper.assertTrue(!NoGroup.general(GroupViews.of(v)), "the clan went with the brotherhood switch");
            GroupsConfig.override("clans_enabled", false);
            helper.assertTrue(NoGroup.general(GroupViews.of(v)), "a vampire with clans off is shown a clan");
        } finally {
            clean(helper, v, w, hu, h);
        }
        helper.succeed();
    }

    /** R476: a vampire inviting a vampire founds a clan, a witch a coven, a hunter a brotherhood; the member's own view says so too. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void foundingByInviteMakesTheGroupOfTheLeadersKind(GameTestHelper helper) {
        TalkingDuelist v1 = vampire(helper, 1.5);
        TalkingDuelist v2 = vampire(helper, 2.5);
        TalkingDuelist w1 = witch(helper, 3.5);
        TalkingDuelist w2 = witch(helper, 4.5);
        TalkingDuelist h1 = hunter(helper, 5.5);
        TalkingDuelist h2 = hunter(helper, 6.5);
        online(v1, v2, w1, w2, h1, h2);
        try {
            GroupType[] kinds = {GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD};
            TalkingDuelist[][] pairs = {{v1, v2}, {w1, w2}, {h1, h2}};
            for (int i = 0; i < pairs.length; i++) {
                TalkingDuelist leader = pairs[i][0];
                TalkingDuelist member = pairs[i][1];
                helper.assertTrue(join(leader, member), kinds[i] + ": the invite was refused");
                GroupIndex groups = GroupIndex.get(helper.getLevel());
                UUID group = groups.existingGroupOf(leader.getUUID()).orElseThrow();
                helper.assertTrue(groups.typeOf(group) == kinds[i] && groups.typeSet(group).equals(GroupTypeSet.single(kinds[i])), kinds[i] + ": the stored group is " + groups.typeSet(group));
                GroupView theirs = GroupViews.of(member);
                helper.assertTrue(theirs.hasGroup() && theirs.type() == kinds[i] && theirs.viewerRank() == GroupView.MEMBER && theirs.fits(kinds[i]), kinds[i] + ": the member's view is " + theirs);
                GroupView mine = GroupViews.of(leader);
                helper.assertTrue(mine.hasGroup() && mine.type() == kinds[i] && mine.viewerRank() == GroupView.LEADER, kinds[i] + ": the leader's view is " + mine);
            }
        } finally {
            clean(helper, v1, v2, w1, w2, h1, h2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireCannotFoundABrotherhood(GameTestHelper helper) {
        TalkingDuelist v = vampire(helper, 1.5);
        TalkingDuelist h = human(helper, 2.5);
        online(v, h);
        try {
            helper.assertTrue(!GroupGate.fit(v).hunter(), "a vampire fits the hunters");
            helper.assertTrue(join(v, h) && Groups.typeOf(v) != GroupType.BROTHERHOOD && Groups.typeOf(v) == GroupType.CLAN, "a vampire's group is " + Groups.typeOf(v));
        } finally {
            clean(helper, v, h);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanCannotFoundAGroup(GameTestHelper helper) {
        TalkingDuelist a = human(helper, 1.5);
        TalkingDuelist b = human(helper, 2.5);
        online(a, b);
        try {
            var refused = PackCommand.invite(a, b);
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.not_fit.brotherhood"), "the refusal was " + key(refused));
            helper.assertTrue(PackIndex.get(helper.getLevel()).betasOf(a.getUUID()).isEmpty(), "a group was made");
        } finally {
            clean(helper, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void openFoundingLetsAHumanLeadAGroup(GameTestHelper helper) {
        TalkingDuelist a = human(helper, 1.5);
        TalkingDuelist b = human(helper, 2.5);
        online(a, b);
        GroupsConfig.override("open_founding", true);
        try {
            helper.assertTrue(join(a, b) && Groups.typeOf(b) == GroupType.BROTHERHOOD, "open founding did not lift the gate");
        } finally {
            clean(helper, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aClanCannotBeFoundedWhenClansAreOff(GameTestHelper helper) {
        TalkingDuelist v = vampire(helper, 1.5);
        TalkingDuelist w = witch(helper, 2.5);
        TalkingDuelist h = human(helper, 3.5);
        TalkingDuelist h2 = human(helper, 4.5);
        online(v, w, h, h2);
        GroupsConfig.override("clans_enabled", false);
        try {
            var refused = PackCommand.invite(v, h);
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.group_off.clan"), "the refusal was " + key(refused));
            helper.assertTrue(join(w, h2), "switching clans off stopped a coven");
        } finally {
            clean(helper, v, w, h, h2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGroupWhoseEveryTypeIsOffAdmitsNobodyNewNorAPendingInvite(GameTestHelper helper) {
        TalkingDuelist v = vampire(helper, 1.5);
        TalkingDuelist a = human(helper, 2.5);
        TalkingDuelist b = human(helper, 3.5);
        TalkingDuelist c = human(helper, 4.5);
        online(v, a, b, c);
        try {
            helper.assertTrue(join(v, a), "the first member could not join the clan");
            helper.assertTrue(PackCommand.invite(v, b) == null, "setup: the invite to the second member was refused");
            GroupsConfig.override("clans_enabled", false);
            var late = PackCommand.acceptLatest(b);
            helper.assertTrue(late != null && key(late).equals("supernaturalbloodlines.group.group_off.clan"), "a clan with clans off took a member on a pending invite: " + (late == null ? "joined" : key(late)));
            var refused = PackCommand.invite(v, c);
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.group_off.clan"), "a clan with clans off invited: " + (refused == null ? "invited" : key(refused)));
            helper.assertTrue(PackIndex.get(helper.getLevel()).betasOf(v.getUUID()).size() == 1, "the group grew while it was off");
        } finally {
            clean(helper, v, a, b, c);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aShunnedWitchIsRefusedFromAPackMainGroupThatHoldsACoven(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist h = human(helper, 2.5);
        TalkingDuelist shunned = witch(helper, 3.5);
        online(w, h, shunned);
        long[] clock = {40_000_000L};
        PackIndex.overrideClock(() -> clock[0]);
        try {
            helper.assertTrue(join(w, h), "setup: the human could not join the coven");
            GroupIndex groups = GroupIndex.get(helper.getLevel());
            UUID group = groups.existingGroupOf(w.getUUID()).orElseThrow();
            groups.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.COVEN), clock[0]);
            helper.assertTrue(groups.typeOf(group) == GroupType.PACK && groups.typeSet(group).has(GroupType.COVEN), "setup: the group is not a pack that holds a coven");
            groups.ban(CovenGovernance.SHUN_SCOPE, shunned.getUUID(), clock[0] + 20);
            helper.assertTrue(PackCommand.invite(w, shunned) == null, "setup: the invite was refused");
            var refused = PackCommand.acceptLatest(shunned);
            helper.assertTrue(refused != null && !key(refused).contains("shun"), "a shunned witch joined a pack that holds a coven, or the refusal named the ban: " + (refused == null ? "joined" : key(refused)));
            helper.assertTrue(PackIndex.get(helper.getLevel()).alphaOf(shunned.getUUID()).isEmpty(), "the shunned witch is in the group");
        } finally {
            PackIndex.overrideClock(null);
            clean(helper, w, h, shunned);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theViewOfAPlainHumanLeavesOutASwitchedOffClan(GameTestHelper helper) {
        TalkingDuelist h = human(helper, 1.5);
        online(h);
        GroupsConfig.override("join_rules_enabled", true);
        try {
            var on = GroupViews.of(h);
            helper.assertTrue(on.enabled(GroupType.PACK) && on.enabled(GroupType.CLAN) && on.enabled(GroupType.COVEN) && on.enabled(GroupType.BROTHERHOOD), "a kind is off by default: " + on.enabledMask());
            helper.assertTrue(on.multi() == GroupsConfig.multiOn(), "the view says multi " + on.multi());
            GroupsConfig.override("clans_enabled", false);
            var off = GroupViews.of(h);
            helper.assertTrue(!off.enabled(GroupType.CLAN), "the switched-off clan is still in the view");
            helper.assertTrue(off.enabled(GroupType.PACK) && off.enabled(GroupType.COVEN) && off.enabled(GroupType.BROTHERHOOD), "another kind went off with the clan: " + off.enabledMask());
            GroupsConfig.override("multi_type_groups", false);
            helper.assertTrue(!GroupViews.of(h).multi(), "multi-type is off but the view says on");
            GroupsConfig.override("multi_type_groups", true);
            GroupsConfig.override("groups_enabled", false);
            var none = GroupViews.of(h);
            helper.assertTrue(!none.enabled(GroupType.CLAN) && !none.enabled(GroupType.COVEN) && !none.enabled(GroupType.BROTHERHOOD) && none.enabled(GroupType.PACK) && !none.multi(),
                    "groups off leaves only the pack: " + none.enabledMask() + " " + none.multi());
        } finally {
            clean(helper, h);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void maxMembersRefusesTheInviteAtTheCap(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist a = human(helper, 2.5);
        TalkingDuelist b = human(helper, 3.5);
        online(w, a, b);
        GroupsConfig.override("max_members", 1);
        try {
            helper.assertTrue(join(w, a), "the first member could not join");
            var refused = PackCommand.invite(w, b);
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.full.coven"), "the refusal was " + key(refused));
            helper.assertTrue(PackCommand.kick(w, a.getUUID(), "a") == null, "a full group could not kick");
        } finally {
            clean(helper, w, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kickAndLeaveWorkInACoven(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist a = human(helper, 2.5);
        TalkingDuelist b = human(helper, 3.5);
        online(w, a, b);
        PackIndex index = PackIndex.get(helper.getLevel());
        GroupIndex groups = GroupIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(w, a) && join(w, b), "the members could not join");
            groups.setRank(a.getUUID(), GroupRank.ELDER);
            helper.assertTrue(PackCommand.leave(a) == null && index.alphaOf(a.getUUID()).isEmpty(), "leaving did not work");
            helper.assertTrue(groups.rankOf(a.getUUID(), GroupType.COVEN) == GroupRank.NONE, "a rank stayed after leaving");
            helper.assertTrue(a.received("supernaturalbloodlines.group.left.coven"), "the leaver was not told in coven words");
            helper.assertTrue(PackCommand.kickNamed(w, b.getUUID().toString()) == null && index.alphaOf(b.getUUID()).isEmpty(), "the kick did not work");
            helper.assertTrue(PackCommand.leave(w) != null, "a leader left their own coven");
        } finally {
            clean(helper, w, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void allyAcrossTypes(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist v = vampire(helper, 2.5);
        TalkingDuelist wm = human(helper, 3.5);
        TalkingDuelist vm = human(helper, 4.5);
        online(w, v, wm, vm);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(w, wm) && join(v, vm), "the groups were not made");
            helper.assertTrue(PackCommand.allyInvite(w, v) == null, "the alliance request was refused");
            String token = PackCommand.allyRequests().tokenOf(w.getUUID(), v.getUUID()).orElseThrow();
            helper.assertTrue(PackCommand.allyAccept(v, token) == null, "the alliance was refused");
            helper.assertTrue(index.alliedPlayers(wm.getUUID(), vm.getUUID()) && index.alliedPlayers(vm.getUUID(), wm.getUUID()), "the members are not allied");
            helper.assertTrue(Groups.typeOf(wm) == GroupType.COVEN && Groups.typeOf(vm) == GroupType.CLAN, "the types changed");
        } finally {
            clean(helper, w, v, wm, vm);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void alliedMembersCannotHurtEachOtherAcrossTypes(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist v = vampire(helper, 2.5);
        TalkingDuelist wm = human(helper, 3.5);
        TalkingDuelist vm = human(helper, 4.5);
        online(w, v, wm, vm);
        try {
            helper.assertTrue(join(w, wm) && join(v, vm), "the groups were not made");
            helper.assertTrue(PackCommand.allyInvite(w, v) == null, "the alliance request was refused");
            helper.assertTrue(PackCommand.allyAccept(v, PackCommand.allyRequests().tokenOf(w.getUUID(), v.getUUID()).orElseThrow()) == null, "the alliance was refused");
            helper.assertTrue(hurt(wm, vm).isCanceled() && hurt(vm, wm).isCanceled(), "an ally was hurt");
            TalkingDuelist stranger = human(helper, 5.5);
            helper.assertTrue(!hurt(stranger, vm).isCanceled(), "a stranger was protected from");
            clean(helper, stranger);
        } finally {
            clean(helper, w, v, wm, vm);
        }
        helper.succeed();
    }

    private static LivingIncomingDamageEvent hurt(ServerPlayer attacker, ServerPlayer victim) {
        return NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(victim, new net.neoforged.neoforge.common.damagesource.DamageContainer(attacker.damageSources().playerAttack(attacker), 1f)));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWolfOnlyLiteralAnswersWrongTypeInACoven(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist a = human(helper, 2.5);
        online(w, a);
        try {
            helper.assertTrue(join(w, a), "the coven was not made");
            CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>();
            GroupCommand.register(d);
            var groupNode = d.getRoot().getChild(SupernaturalBloodlines.MODID).getChild("group");
            helper.assertTrue(groupNode.getChild("anchor") == null && groupNode.getChild("heal") == null, "the group tree has a wolf literal");
            helper.assertTrue(d.execute("supernaturalbloodlines group challenge accept", w.createCommandSourceStack()) == 0 && w.received("supernaturalbloodlines.group.wrong_type.coven"),
                    "a challenge in a coven did not answer wrong_type");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            helper.fail("the command did not parse: " + e.getMessage());
        } finally {
            clean(helper, w, a);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void onlyTheViewersOwnGroupIsCarried(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist v = vampire(helper, 2.5);
        TalkingDuelist wm = human(helper, 3.5);
        TalkingDuelist vm = human(helper, 4.5);
        TalkingDuelist alone = human(helper, 5.5);
        online(w, v, wm, vm, alone);
        try {
            helper.assertTrue(join(w, wm) && join(v, vm), "the groups were not made");
            var view = net.ofatech.supernaturalbloodlines.parts.species.group.GroupViews.of(wm);
            var ids = view.members().stream().map(r -> r.id().orElseThrow()).toList();
            helper.assertTrue(view.hasGroup() && view.type() == GroupType.COVEN && ids.equals(java.util.List.of(w.getUUID(), wm.getUUID())), "the view lists " + ids);
            helper.assertTrue(view.viewerRank() == net.ofatech.supernaturalbloodlines.core.group.GroupView.MEMBER && net.ofatech.supernaturalbloodlines.parts.species.group.GroupViews.of(w).viewerRank() == net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER, "the viewer's rank is wrong");
            var none = net.ofatech.supernaturalbloodlines.parts.species.group.GroupViews.of(alone);
            helper.assertTrue(!none.hasGroup() && none.members().isEmpty(), "a player with no group sees people");
        } finally {
            clean(helper, w, v, wm, vm, alone);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theAliasesAreTheSameTree(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>();
        GroupCommand.register(d);
        var mod = d.getRoot().getChild(SupernaturalBloodlines.MODID);
        var group = mod.getChild("group");
        for (String alias : new String[] {"clan", "coven", "brotherhood"}) {
            helper.assertTrue(mod.getChild(alias) != null && mod.getChild(alias).getRedirect() == group, "/" + alias + " is not the same tree as group");
        }
        helper.succeed();
    }

    /** Two invitations sent while one seat was left: the cap is checked when joining too, so the second acceptance is refused. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void twoInvitesForOneSeatSeatOnlyOne(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist first = human(helper, 2.5);
        TalkingDuelist a = human(helper, 3.5);
        TalkingDuelist b = human(helper, 4.5);
        online(w, first, a, b);
        GroupsConfig.override("max_members", 2);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(w, first), "the first member could not join");
            helper.assertTrue(PackCommand.invite(w, a) == null && PackCommand.invite(w, b) == null, "both invitations are allowed with one seat left");
            String ta = PackCommand.requests().tokenOf(w.getUUID(), a.getUUID()).orElseThrow();
            String tb = PackCommand.requests().tokenOf(w.getUUID(), b.getUUID()).orElseThrow();
            helper.assertTrue(PackCommand.accept(a, ta) == null, "the first acceptance was refused");
            var refused = PackCommand.accept(b, tb);
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.full.coven"), "the second acceptance was " + key(refused));
            helper.assertTrue(index.betasOf(w.getUUID()).size() == 2 && index.alphaOf(b.getUUID()).isEmpty(), "the coven holds " + index.betasOf(w.getUUID()).size());
        } finally {
            clean(helper, w, first, a, b);
        }
        helper.succeed();
    }

    /** A leader who joins brings the members: they count against the cap too. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLeaderWhoWouldBringTooManyIsRefused(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist wm = human(helper, 2.5);
        TalkingDuelist v = witch(helper, 3.5);
        TalkingDuelist m1 = human(helper, 4.5);
        TalkingDuelist m2 = human(helper, 5.5);
        online(w, wm, v, m1, m2);
        PackIndex index = PackIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(w, wm) && join(v, m1) && join(v, m2), "the groups were not made");
            GroupsConfig.override("max_members", 2);
            helper.assertTrue(PackCommand.invite(w, v) == null, "the invitation to a leader is allowed");
            var refused = PackCommand.accept(v, PackCommand.requests().tokenOf(w.getUUID(), v.getUUID()).orElseThrow());
            helper.assertTrue(refused != null && key(refused).equals("supernaturalbloodlines.group.full.coven"), "the merge was " + key(refused));
            helper.assertTrue(index.betasOf(v.getUUID()).size() == 2 && index.betasOf(w.getUUID()).size() == 1, "somebody moved");
        } finally {
            clean(helper, w, wm, v, m1, m2);
        }
        helper.succeed();
    }

    /** Groups that merge: the members who came along hold no rank of the group they left. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aMergeClearsTheRanksOfTheMembersWhoCameAlong(GameTestHelper helper) {
        TalkingDuelist w = witch(helper, 1.5);
        TalkingDuelist v = witch(helper, 2.5);
        TalkingDuelist elder = human(helper, 3.5);
        online(w, v, elder);
        PackIndex index = PackIndex.get(helper.getLevel());
        GroupIndex groups = GroupIndex.get(helper.getLevel());
        try {
            helper.assertTrue(join(v, elder), "the first coven was not made");
            groups.setRank(elder.getUUID(), GroupRank.ELDER);
            helper.assertTrue(join(w, v), "the leader could not join the other coven");
            helper.assertTrue(index.alphaOf(elder.getUUID()).map(w.getUUID()::equals).orElse(false), "the Elder did not come along");
            helper.assertTrue(groups.rankOf(elder.getUUID(), GroupType.COVEN) == GroupRank.NONE, "the Elder kept a rank of a coven that is gone");
        } finally {
            clean(helper, w, v, elder);
        }
        helper.succeed();
    }}
