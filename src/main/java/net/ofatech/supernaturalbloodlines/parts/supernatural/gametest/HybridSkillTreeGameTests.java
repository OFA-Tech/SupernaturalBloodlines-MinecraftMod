package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillRules;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTreeViews;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTreeViews.View;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.SkillService;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;

/**
 * R500: a hybrid type has a vampire side to its tree (our own S-VAM skills, bought with SP), and Vampirism's screen shows only the Werewolves faction's tree
 * for it. A hybrid can buy and use the vampire skills of its tree; a plain werewolf has none.
 */
@PrefixGameTestTemplate(false)
public final class HybridSkillTreeGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HybridSkillTreeGameTests() {}

    private static ServerPlayer of(GameTestHelper helper, Species species) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).turnedAt(1).build());
        return p;
    }

    private static void give(ServerPlayer p, SupernaturalRace race, int rung, int sp, String... skills) {
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().rung(race, rung).sp(sp).spEarned(sp).skills(Set.of(skills)).build());
    }

    private static List<View> views(ServerPlayer p) {
        boolean faction = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().isPresent();
        return SkillTreeViews.of(SkillTable.current(), PlayerRaces.of(p).get(0), faction);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridBuysAndUsesAVampireSideSkill(GameTestHelper helper) {
        ServerPlayer p = of(helper, Species.HYBRID);
        give(p, SupernaturalRace.HYBRID, 2, 5);
        helper.assertTrue(!LadderQuery.owns(p, "S-VAM-2"), "owned before buying");
        helper.assertTrue(SkillService.buy(p, "S-VAM-2").ok(), "a hybrid could not buy a vampire skill of its own tree");
        helper.assertTrue(LadderQuery.owns(p, "S-VAM-2") && SupernaturalAccess.get(p).sp() == 3, "the vampire skill is not owned and paid for: " + SupernaturalAccess.get(p));
        helper.assertTrue(views(p).contains(View.VAMPIRE_SIDE), "a hybrid is not offered the vampire side: " + views(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridInTheWerewolfFactionIsOfferedBothTrees(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = of(helper, Species.HYBRID);
        Wolves.join(helper, p);
        helper.assertTrue(views(p).equals(List.of(View.FACTION, View.VAMPIRE_SIDE)), "views: " + views(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTribridAndAnOriginalHybridAreOfferedTheVampireSideToo(GameTestHelper helper) {
        ServerPlayer tribrid = of(helper, Species.TRIBRID);
        give(tribrid, SupernaturalRace.TRIBRID, 3, 5);
        SupernaturalAccess.set(tribrid, SupernaturalAccess.get(tribrid).toBuilder().quests(Set.of("Q-VAM-6")).build());
        helper.assertTrue(views(tribrid).contains(View.VAMPIRE_SIDE), "a tribrid: " + views(tribrid));
        helper.assertTrue(SkillService.buy(tribrid, "S-VAM-6").ok(), "a tribrid could not buy Predator's Thirst");
        ServerPlayer original = of(helper, Species.ORIGINAL_HYBRID);
        give(original, SupernaturalRace.ORIGINAL_HYBRID, 1, 5);
        helper.assertTrue(views(original).contains(View.VAMPIRE_SIDE), "an Original hybrid: " + views(original));
        helper.assertTrue(SkillService.buy(original, "S-VAM-1").ok(), "an Original hybrid could not buy Keen Fangs");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfHasNoVampireSkills(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        Wolves.join(helper, p);
        give(p, SupernaturalRace.WEREWOLF, 5, 9);
        helper.assertTrue(views(p).equals(List.of(View.FACTION)), "a plain werewolf is offered: " + views(p));
        for (String id : new String[] {"S-VAM-1", "S-VAM-2", "S-VAM-6", "S-VAM-8"}) {
            SkillRules.BuyResult r = SkillService.buy(p, id);
            helper.assertTrue(r.refusal() == SkillRules.Refusal.NOT_IN_TREE, id + " for a plain werewolf: " + r.refusal());
        }
        helper.succeed();
    }

    /** Keeps the Werewolves classes out of this one's linking when the mod is missing. */
    private static final class Wolves {
        static void join(GameTestHelper helper, ServerPlayer p) {
            IPlayableFaction<?> wolves = de.teamlapen.werewolves.api.WReference.WEREWOLF_FACTION;
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(wolves, 1), "could not join the werewolves");
        }
    }
}
