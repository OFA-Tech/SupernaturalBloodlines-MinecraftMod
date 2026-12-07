package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.SkillMapService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * R526: the skill map's Unlock goes through each mod's own skill handler, and a region the player is not in is refused. Needs Vampirism and Werewolves (a hybrid is in
 * the Werewolves faction).
 */
@PrefixGameTestTemplate(false)
public final class SkillMapUnlockGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SkillMapUnlockGameTests() {}

    private static ServerPlayer member(GameTestHelper helper, IPlayableFaction<?> faction, int level) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(faction, level), "could not join " + faction.getID());
        return p;
    }

    private static ServerPlayer hybrid(GameTestHelper helper, int level) {
        ServerPlayer p = member(helper, de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, level);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).turnedAt(1).build());
        VampireSide.sync(p);
        return p;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkill skill(String id) {
        return (ISkill) VampirismRegistries.SKILL.get().get(ResourceLocation.parse(id));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ResourceLocation skillWith(ServerPlayer p, IPlayableFaction<?> faction, ISkillHandler.Result wanted) {
        StringBuilder seen = new StringBuilder();
        for (var entry : VampirismRegistries.SKILL.get().entrySet()) {
            ISkill skill = entry.getValue();
            if (skill.getFaction().filter(f -> f == faction).isEmpty()) {
                continue;
            }
            ISkillHandler.Result r = handler(p).canSkillBeEnabled(skill);
            if (r == wanted) {
                return entry.getKey().location();
            }
            seen.append(r).append(' ');
        }
        throw new AssertionError("no " + faction.getID() + " skill answers " + wanted + "; it answers: " + seen);
    }

    private static String node(ResourceLocation skill, Region region) {
        return NodeIds.foreign(skill.toString(), region);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireUnlocksAVampireNodeAndPaysItsCostThroughVampirismsOwnHandler(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        ResourceLocation id = skillWith(p, VReference.VAMPIRE_FACTION, ISkillHandler.Result.OK);
        int points = handler(p).getLeftSkillPoints();
        helper.assertTrue(SkillMapService.unlock(p, node(id, Region.VAMPIRE)) == null, "the unlock was refused");
        helper.assertTrue(handler(p).isSkillEnabled(skill(id.toString())), "the skill is not enabled");
        helper.assertTrue(handler(p).getLeftSkillPoints() == points - skill(id.toString()).getSkillPointCost(), "points " + points + " -> " + handler(p).getLeftSkillPoints());
        helper.assertTrue("already_enabled".equals(SkillMapService.unlock(p, node(id, Region.VAMPIRE))), "enabled twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNodeWhoseParentIsNotOwnedIsRefusedWithVampirismsReasonAndSpendsNothing(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        ResourceLocation id = skillWith(p, VReference.VAMPIRE_FACTION, ISkillHandler.Result.PARENT_NOT_ENABLED);
        int points = handler(p).getLeftSkillPoints();
        helper.assertTrue("parent_not_enabled".equals(SkillMapService.unlock(p, node(id, Region.VAMPIRE))), "reason");
        helper.assertTrue(handler(p).getLeftSkillPoints() == points, "points were spent");
        helper.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOtherSkillOfAnEitherOrNodeIsRefused(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        for (int guard = 0; guard < 80; guard++) {
            ResourceLocation next = null;
            for (var entry : VampirismRegistries.SKILL.get().entrySet()) {
                ISkill s = entry.getValue();
                if (s.getFaction().filter(f -> f == VReference.VAMPIRE_FACTION).isPresent() && handler(p).canSkillBeEnabled(s) == ISkillHandler.Result.OK) {
                    next = entry.getKey().location();
                    break;
                }
            }
            if (next == null || handler(p).canSkillBeEnabled(skill(next.toString())) != ISkillHandler.Result.OK) {
                break;
            }
            // stop at the first node that still has a sibling in the same node: take it, then the sibling must be refused
            helper.assertTrue(SkillMapService.unlock(p, node(next, Region.VAMPIRE)) == null, "could not take " + next);
            for (var entry : VampirismRegistries.SKILL.get().entrySet()) {
                if (entry.getValue().getFaction().filter(f -> f == VReference.VAMPIRE_FACTION).isPresent()
                        && handler(p).canSkillBeEnabled(entry.getValue()) == ISkillHandler.Result.OTHER_NODE_SKILL) {
                    int points = handler(p).getLeftSkillPoints();
                    helper.assertTrue("other_node_skill".equals(SkillMapService.unlock(p, node(entry.getKey().location(), Region.VAMPIRE))), "the sibling was not refused");
                    helper.assertTrue(handler(p).getLeftSkillPoints() == points, "points were spent on a refused sibling");
                    helper.succeed();
                    return;
                }
            }
        }
        throw new AssertionError("the walk through the vampire tree never met an either-or node");
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireCannotUnlockAHunterOrWerewolfNode(GameTestHelper helper) {
        ServerPlayer p = member(helper, VReference.VAMPIRE_FACTION, 14);
        ResourceLocation any = ResourceLocation.parse("vampirism:vampire_regeneration");
        helper.assertTrue("not_your_region".equals(SkillMapService.unlock(p, node(any, Region.HUNTER))), "a hunter node");
        helper.assertTrue("not_your_region".equals(SkillMapService.unlock(p, node(ResourceLocation.parse("werewolves:rage"), Region.WEREWOLF))), "a werewolf node");
        helper.assertTrue(SkillMapService.liveRegions(p).equals(Set.of(Region.VAMPIRE, Region.SUPERNATURAL)), "live regions " + SkillMapService.liveRegions(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfUnlocksItsOwnNodeAndNotAVampireOne(GameTestHelper helper) {
        ServerPlayer p = member(helper, de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, 14);
        ResourceLocation id = skillWith(p, de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION, ISkillHandler.Result.OK);
        helper.assertTrue(SkillMapService.unlock(p, node(id, Region.WEREWOLF)) == null, "the werewolf node was refused");
        helper.assertTrue("not_your_region".equals(SkillMapService.unlock(p, node(ResourceLocation.parse("vampirism:vampire_regeneration"), Region.VAMPIRE))), "a vampire node");
        helper.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridUnlocksAVampireNodeOnItsVampirePlayerAndTheWerewolfTreeIsNotCharged(GameTestHelper helper) {
        ServerPlayer p = hybrid(helper, 14);
        ISkillHandler vampire = VampirismAPI.vampirePlayer(p).getSkillHandler();
        int wolfPoints = handler(p).getLeftSkillPoints();
        int points = vampire.getLeftSkillPoints();
        helper.assertTrue(points > 0, "the vampire side has no points");
        helper.assertTrue(SkillMapService.liveRegions(p).containsAll(Set.of(Region.VAMPIRE, Region.WEREWOLF, Region.SUPERNATURAL)), "live " + SkillMapService.liveRegions(p));
        ResourceLocation id = ResourceLocation.parse("vampirism:night_vision");
        helper.assertTrue(SkillMapService.unlock(p, node(id, Region.VAMPIRE)) == null, "the hybrid's vampire node was refused");
        helper.assertTrue(vampire.isSkillEnabled(skill(id.toString())), "not enabled on the VampirePlayer handler");
        helper.assertTrue(vampire.getLeftSkillPoints() == points - skill(id.toString()).getSkillPointCost(), "vampire points");
        helper.assertTrue(handler(p).getLeftSkillPoints() == wolfPoints, "the werewolf tree was charged");
        helper.assertTrue("not_your_region".equals(SkillMapService.unlock(p, node(ResourceLocation.parse("vampirism:hunter_disguise"), Region.HUNTER))), "a hunter node");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ourOwnSkillIsBoughtWithOurRulesAndGarbageIsRefused(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue("not_in_tree".equals(SkillMapService.unlock(p, "S-VAM-1")), "a skill of no tree of a human");
        helper.assertTrue(SupernaturalAccess.get(p).skills().isEmpty(), "something was bought");
        helper.assertTrue("unknown_node".equals(SkillMapService.unlock(p, "vampirism:regen")), "an id without a region");
        helper.assertTrue("unknown_node".equals(SkillMapService.unlock(p, "")), "blank");
        helper.assertTrue("unknown_node".equals(SkillMapService.unlock(p, "x".repeat(300))), "long");
        helper.succeed();
    }
}
