package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.werewolves.api.WReference;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.skillmap.NodeIds;
import net.ofatech.supernaturalbloodlines.core.skillmap.Region;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShapeNode;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSkills;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSync;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.ModSkillService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skillmap.SkillMapService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * R560-R563 with Werewolves: a werewolf's Howling is refused ON and bought OFF, a child of it is bought ON, the whole werewolf lord tree is refused; a hybrid type's vampire side
 * (R520) obeys the same locks, suspends and restores its owned locked skills on the {@code VampirePlayer} handler, and buys the child of a locked parent. Needs Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class ShowAccurateWolvesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String HOWLING = "werewolves:howling";
    private static final String NV = "vampirism:night_vision";
    private static final String REGEN = "vampirism:vampire_regeneration";
    private static final String FLEDGLING = "vampirism:fledgling";
    private static final String SUNSCREEN = "vampirism:sunscreen";
    private static final String SPEED = "vampirism:vampire_speed";

    private ShowAccurateWolvesGameTests() {}

    private static ServerPlayer member(GameTestHelper helper, IPlayableFaction<?> faction, int level) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(faction, level), "could not join " + faction.getID());
        return p;
    }

    private static ServerPlayer hybrid(GameTestHelper helper) {
        ServerPlayer p = member(helper, WReference.WEREWOLF_FACTION, 14);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HYBRID).turnedAt(1).build());
        VampireSide.sync(p);
        return p;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler current(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkillHandler vampireSide(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getSkillHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ISkill skill(String id) {
        return (ISkill) VampirismRegistries.SKILL.get().get(ResourceLocation.parse(id));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean has(ISkillHandler h, String id) {
        return h.isSkillEnabled(skill(id));
    }

    private static String buy(ServerPlayer p, String id) {
        return ModSkillService.unlockAny(p, id).reason();
    }

    /** Buys, with the setting off, every node between the root and the skill's own node (the first skill of each), as a player would. */
    private static List<ShapeNode> buyAncestors(GameTestHelper helper, ServerPlayer p, ISkillHandler handler, String skillId) {
        ShowLocks.overrideForTest(false);
        List<ShapeNode> path = ShowAccurateSkills.pathOf(p.level(), handler, skillId);
        helper.assertTrue(!path.isEmpty(), "setup: no node of an unlocked tree holds " + skillId);
        for (int i = 1; i < path.size() - 1; i++) {
            String id = path.get(i).skills().get(0);
            String reason = has(handler, id) ? null : buy(p, id);
            helper.assertTrue(reason == null, "setup: " + id + " was refused: " + reason);
        }
        return path;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfsHowlingIsRefusedWhenOnAndBoughtWhenOffAndItsChildIsBought(GameTestHelper helper) {
        try {
            ServerPlayer p = member(helper, WReference.WEREWOLF_FACTION, 14);
            List<ShapeNode> path = buyAncestors(helper, p, current(p), HOWLING);
            ShowLocks.overrideForTest(true);
            int points = current(p).getLeftSkillPoints();
            helper.assertTrue("show_locked".equals(buy(p, HOWLING)), "ON: howling was not refused with show_locked");
            helper.assertTrue("show_locked".equals(SkillMapService.unlock(p, NodeIds.foreign(HOWLING, Region.WEREWOLF))), "ON: the map's route did not refuse howling");
            helper.assertTrue(!has(current(p), HOWLING) && current(p).getLeftSkillPoints() == points, "ON: a refused skill was bought or paid for");

            // a child that is not locked is bought without howling
            String child = null;
            for (ShapeNode c : path.get(path.size() - 1).children()) {
                child = c.skills().stream().filter(s -> !ShowLocks.current().skill(s)).findFirst().orElse(null);
                if (child != null) {
                    break;
                }
            }
            helper.assertTrue(child != null, "setup: howling has no child that is not locked");
            String reason = buy(p, child);
            helper.assertTrue(reason == null, "ON: the child " + child + " of a locked parent was refused: " + reason);
            helper.assertTrue(has(current(p), child) && !has(current(p), HOWLING), "ON: the child is not owned, or howling was bought");

            ShowLocks.overrideForTest(false);
            helper.assertTrue(buy(p, HOWLING) == null && has(current(p), HOWLING), "OFF: howling could not be bought");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theWholeWerewolfLordTreeIsRefusedWhenOn(GameTestHelper helper) {
        try {
            ServerPlayer p = member(helper, WReference.WEREWOLF_FACTION, 14);
            ShowLocks.overrideForTest(true);
            for (String id : List.of("werewolves:werewolf_lord", "werewolves:werewolf_minion_stats_increase", "werewolves:werewolf_minion_collect", "vampirism:lord_speed",
                    "vampirism:lord_attack_speed", "vampirism:minion_recovery")) {
                helper.assertTrue("show_locked".equals(buy(p, id)), id + " was not refused with show_locked");
            }
            ShowLocks.overrideForTest(false);
            helper.assertTrue(!"show_locked".equals(buy(p, "werewolves:werewolf_lord")), "OFF: the lord skill is still refused as locked");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsVampireSideObeysTheLocksAndBuysTheChildOfALockedParent(GameTestHelper helper) {
        try {
            ServerPlayer p = hybrid(helper);
            ShowLocks.overrideForTest(false);
            for (String id : List.of(NV, REGEN, FLEDGLING)) {
                helper.assertTrue(buy(p, id) == null, "setup: the hybrid's vampire side could not buy " + id);
            }
            helper.assertTrue("parent_not_enabled".equals(buy(p, SPEED)), "OFF: the child of an unowned parent was bought");
            ShowLocks.overrideForTest(true);
            helper.assertTrue("show_locked".equals(buy(p, SUNSCREEN)), "ON: the hybrid bought a locked vampire skill");
            helper.assertTrue("show_locked".equals(SkillMapService.unlock(p, NodeIds.foreign("vampirism:teleport", Region.VAMPIRE))), "ON: the map's route let the hybrid buy a locked skill");
            helper.assertTrue(buy(p, SPEED) == null && has(vampireSide(p), SPEED), "ON: the hybrid could not buy the child of a locked parent");
            helper.assertTrue(current(p).getLeftSkillPoints() > 0 && !has(current(p), SPEED), "the werewolf tree was charged or got the skill");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsOwnedLockedVampireSkillIsSuspendedAndRestored(GameTestHelper helper) {
        try {
            ServerPlayer p = hybrid(helper);
            ShowLocks.overrideForTest(false);
            for (String id : List.of(NV, REGEN, FLEDGLING, SUNSCREEN)) {
                helper.assertTrue(buy(p, id) == null, "setup: the hybrid's vampire side could not buy " + id);
            }
            int before = vampireSide(p).getLeftSkillPoints();
            ShowLocks.overrideForTest(true);
            ShowAccurateSync.sync(p);
            helper.assertTrue(!has(vampireSide(p), SUNSCREEN) && has(vampireSide(p), FLEDGLING), "the hybrid's locked skill was not suspended alone");
            helper.assertTrue(vampireSide(p).getLeftSkillPoints() == before + skill(SUNSCREEN).getSkillPointCost(), "the points did not come back");
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).equals(List.of("vampirism:vampire|" + SUNSCREEN)), "the list: " + p.getData(ModAttachments.SHOW_SUSPENDED));
            ShowLocks.overrideForTest(false);
            ShowAccurateSync.sync(p);
            helper.assertTrue(has(vampireSide(p), SUNSCREEN) && vampireSide(p).getLeftSkillPoints() == before, "the hybrid's skill was not given back free");
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).isEmpty(), "the list was not cleared");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfsOwnedLockedSkillIsSuspendedAndRestored(GameTestHelper helper) {
        try {
            ServerPlayer p = member(helper, WReference.WEREWOLF_FACTION, 14);
            buyAncestors(helper, p, current(p), HOWLING);
            helper.assertTrue(buy(p, HOWLING) == null, "setup: howling");
            int before = current(p).getLeftSkillPoints();
            ShowLocks.overrideForTest(true);
            ShowAccurateSync.sync(p);
            helper.assertTrue(!has(current(p), HOWLING), "howling was not suspended");
            helper.assertTrue(current(p).getLeftSkillPoints() == before + skill(HOWLING).getSkillPointCost(), "the points did not come back");
            helper.assertTrue(p.getData(ModAttachments.SHOW_SUSPENDED).equals(List.of("werewolves:werewolf|" + HOWLING)), "the list: " + p.getData(ModAttachments.SHOW_SUSPENDED));
            ShowLocks.overrideForTest(false);
            ShowAccurateSync.sync(p);
            helper.assertTrue(has(current(p), HOWLING) && current(p).getLeftSkillPoints() == before, "howling was not given back free");
            helper.succeed();
        } finally {
            ShowLocks.overrideForTest(null);
        }
    }
}
