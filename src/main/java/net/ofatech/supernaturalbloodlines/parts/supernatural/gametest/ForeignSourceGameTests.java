package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.skillmap.ForeignData;
import net.ofatech.supernaturalbloodlines.core.skillmap.LockReason;
import net.ofatech.supernaturalbloodlines.core.skillmap.MapNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeState;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeStatus;
import net.ofatech.supernaturalbloodlines.core.skillmap.PointKind;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.vampirism.ForeignSource;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * The skill map's Vampirism/Werewolves reads on real data: the shape adapter finds every tree, every node is listed once, the states come from the mod's own handler,
 * and a Vampirism whose shape cannot be read leaves a flat list and one problem line. Server side (the same reads run on the client). Needs Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class ForeignSourceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ForeignSourceGameTests() {}

    private static ServerPlayer member(GameTestHelper helper, de.teamlapen.vampirism.api.entity.factions.IPlayableFaction<?> faction, int level) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(faction, level), "could not join " + faction.getID());
        return p;
    }

    private static void skills(ShapeNode n, List<String> into) {
        into.addAll(n.skills());
        n.children().forEach(c -> skills(c, into));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theAdapterFindsAllSixTreesAndEveryNodeOnce(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        ForeignData d = ForeignSource.read(p);
        helper.assertTrue(d.problem() == null, "problem: " + d.problem());
        for (Region r : List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF)) {
            helper.assertTrue(d.level().get(r) != null, "no level tree for " + r);
            helper.assertTrue(d.lord().get(r) != null, "no lord tree for " + r);
        }
        List<String> all = new java.util.ArrayList<>();
        d.level().values().forEach(s -> skills(s, all));
        d.lord().values().forEach(s -> skills(s, all));
        helper.assertTrue(all.size() == new HashSet<>(all).size(), "a node id appears twice");
        Set<String> nodeIds = new HashSet<>();
        d.nodes().forEach(n -> nodeIds.add(n.id()));
        helper.assertTrue(nodeIds.equals(new HashSet<>(all)), "the nodes and the shapes disagree: " + nodeIds.size() + " nodes, " + all.size() + " shape skills");
        helper.assertTrue(all.size() >= 88, "fewer skills than the 88 nodes of the three factions: " + all.size());
        helper.assertTrue(d.level().get(Region.VAMPIRE).skills().contains("vampirism:vampire#vampire"), "the vampire trunk does not start at the root skill");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireOwnsItsRootAndSeesTheOthersAsPreviewsOnlyForTheMap(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        ForeignData d = ForeignSource.read(p);
        helper.assertTrue(d.live().equals(Set.of(Region.VAMPIRE, Region.SUPERNATURAL)), "live " + d.live());
        helper.assertTrue(d.credits().keySet().equals(Set.of(PointKind.VAMPIRE)), "credits " + d.credits());
        helper.assertTrue(d.credits().get(PointKind.VAMPIRE) > 0, "a level 14 vampire has no points");
        helper.assertTrue(NodeStatus.OWNED.equals(d.status().get("vampirism:vampire#vampire")), "the root skill is not owned: " + d.status().get("vampirism:vampire#vampire"));
        helper.assertTrue(d.status().values().stream().anyMatch(s -> s.equals(NodeStatus.AVAILABLE)), "nothing is available");
        helper.assertTrue(d.status().keySet().stream().noneMatch(id -> id.endsWith("#hunter") || id.endsWith("#werewolf")), "a state for a region the player is not in");
        helper.assertTrue("vampirism:vampire".equals(d.resetFactionId()), "reset faction " + d.resetFactionId());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsVampireRegionIsLiveWithItsOwnPoolAndWerewolvesToo(GameTestHelper helper) {
        ServerPlayer p = member(helper, de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, 14);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).turnedAt(1).build());
        VampireSide.sync(p);
        ForeignData d = ForeignSource.read(p);
        helper.assertTrue(d.live().equals(Set.of(Region.VAMPIRE, Region.WEREWOLF, Region.SUPERNATURAL)), "live " + d.live());
        helper.assertTrue(d.credits().get(PointKind.VAMPIRE) > 0 && d.credits().get(PointKind.WEREWOLF) > 0, "credits " + d.credits());
        helper.assertTrue(d.status().get("vampirism:vampire#vampire") != null && d.status().get("vampirism:vampire#vampire").state() == NodeState.OWNED,
                "the hybrid's vampire root is not owned on its VampirePlayer handler");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanHasNoLiveForeignRegionAndNoCredits(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ForeignData d = ForeignSource.read(p);
        helper.assertTrue(d.live().equals(Set.of(Region.SUPERNATURAL)), "live " + d.live());
        helper.assertTrue(d.credits().isEmpty() && d.status().isEmpty(), "a human has foreign state: " + d.credits() + " " + d.status().size());
        helper.assertTrue(!d.nodes().isEmpty(), "the previews have no nodes to show");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aShapeThatCannotBeReadLeavesAFlatListAndOneProblemLine(GameTestHelper helper) {
        try {
            ForeignSource.failShapesForTest(true);
            ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
            ForeignData d = ForeignSource.read(p);
            helper.assertTrue(d.problem() != null && !d.problem().contains("\n"), "problem " + d.problem());
            List<MapNode> vampire = d.nodes().stream().filter(n -> n.region() == Region.VAMPIRE).toList();
            helper.assertTrue(!vampire.isEmpty(), "no vampire nodes in the flat list");
            helper.assertTrue(vampire.stream().allMatch(n -> n.parents().isEmpty()), "a flat list has parents");
        } finally {
            ForeignSource.failShapesForTest(false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyHandlerResultHasAStateTheMapKnows(GameTestHelper helper) {
        for (ISkillHandler.Result r : ISkillHandler.Result.values()) {
            NodeStatus s = NodeStatus.ofResult(r.name());
            boolean defaulted = s.state() == NodeState.LOCKED && s.reason() == LockReason.PARENT && r != ISkillHandler.Result.PARENT_NOT_ENABLED;
            helper.assertTrue(!defaulted, "Vampirism's " + r + " has no mapping in NodeStatus.ofResult");
        }
        helper.succeed();
    }
}
