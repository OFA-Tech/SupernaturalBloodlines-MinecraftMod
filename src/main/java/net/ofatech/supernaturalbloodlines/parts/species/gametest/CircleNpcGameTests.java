package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import static net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests.begin;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests.circleAt;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests.tidy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcBond;
import net.ofatech.supernaturalbloodlines.core.group.circle.Potency;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests.Circle;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.group.circle.CircleStage;
import net.ofatech.supernaturalbloodlines.parts.species.group.circle.CovenPotency;
import net.ofatech.supernaturalbloodlines.parts.species.npc.CovenNpcs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcIndex;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcMembers;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.coven.CovenViews;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.witch.RiteCost;

/**
 * Plan 20e, R336: a coven's subordinate standing beside its linked owner adds to the circle's effective size (potency and tier) and pays nothing. A vanilla
 * mob with a Tensura-source bond stands in for the subordinate, so no Tensura is needed; the data tag is stood in for by a test override.
 */
@PrefixGameTestTemplate(false)
public final class CircleNpcGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private CircleNpcGameTests() {
    }

    private static Mob subordinate(GameTestHelper helper, Circle c, UUID owner, double dx, double dy, double dz) {
        Mob m = EntityType.PIG.create(helper.getLevel());
        m.setPos(c.chalk().getX() + 0.5 + dx, c.chalk().getY() + dy, c.chalk().getZ() + 0.5 + dz);
        helper.getLevel().addFreshEntity(m);
        NpcMembers.bind(m, c.anchor(), NpcBond.tensura(owner, helper.getLevel().getGameTime()));
        return m;
    }

    private static void end(GameTestHelper helper, Circle c, List<Mob> mobs) {
        for (Mob m : mobs) {
            NpcIndex.get(helper.getLevel()).remove(m.getUUID());
            m.discard();
        }
        CovenNpcs.overrideTag(null);
        tidy(helper, c.array());
    }

    private static void allWitchLike() {
        CovenNpcs.overrideTag(t -> true);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSubordinateBesideItsLinkedOwnerCountsAndPaysNothing(GameTestHelper helper) {
        Circle c = circleAt(helper, new BlockPos(2, 1, 1), 2);
        allWitchLike();
        List<Mob> mobs = new ArrayList<>();
        try {
            int without = begin(helper, c, c.anchor().getUUID(), 6000, true);
            var plain = CircleStage.current();
            helper.assertTrue(plain.size() == 2 && plain.npcs() == 0, "the control counted a subordinate: " + plain.size());
            int pool = plain.result().shares().values().stream().mapToInt(s -> s.power()).sum();
            RiteCost.discard();
            mobs.add(subordinate(helper, c, c.others().get(0).getUUID(), 1.5, 0, 0));
            int with = begin(helper, c, c.anchor().getUUID(), 6000, true);
            CircleStage.Staged staged = CircleStage.current();
            helper.assertTrue(staged.size() == 3 && staged.payers() == 2 && staged.npcs() == 1, "size " + staged.size() + " payers " + staged.payers());
            helper.assertTrue(CovenPotency.factor() == Potency.of(3, GroupsConfig.potencyMaxBonus(), GroupsConfig.potencyFalloff()), "the potency does not read the effective size");
            helper.assertTrue(staged.result().shares().size() == 2 && !staged.result().shares().containsKey(mobs.get(0).getUUID()), "the subordinate got a share");
            helper.assertTrue(staged.result().shares().values().stream().mapToInt(s -> s.power()).sum() == pool && with == without, "the subordinate changed the bill");
            helper.assertTrue(CovenViews.of(c.anchor()).npcs() == 1, "the card does not say one stands");
        } finally {
            end(helper, c, mobs);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSubordinateOutsideTheRadiusOrTheHeightOrOfNobodyInTheCircleDoesNot(GameTestHelper helper) {
        Circle c = circleAt(helper, new BlockPos(2, 1, 1), 2);
        allWitchLike();
        List<Mob> mobs = new ArrayList<>();
        try {
            UUID owner = c.others().get(0).getUUID();
            mobs.add(subordinate(helper, c, owner, 5.0, 0, 0));
            begin(helper, c, c.anchor().getUUID(), 6000, true);
            helper.assertTrue(CircleStage.current().npcs() == 1, "a subordinate at 5 blocks was not counted");
            RiteCost.discard();
            mobs.add(subordinate(helper, c, owner, 6.0, 0, 0));
            mobs.add(subordinate(helper, c, owner, 0, 3.0, 0));
            mobs.add(subordinate(helper, c, UUID.randomUUID(), 1.0, 0, 0));
            GroupsConfig.override("circle_npcs_per_member", 4);
            begin(helper, c, c.anchor().getUUID(), 6000, true);
            helper.assertTrue(CircleStage.current().npcs() == 1, "counted " + CircleStage.current().npcs() + ": one too far, one too high and one of a stranger must not count");
        } finally {
            end(helper, c, mobs);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCapPerOwnerHoldsAndZeroOrASwitchCountsNone(GameTestHelper helper) {
        Circle c = circleAt(helper, new BlockPos(2, 1, 1), 2);
        allWitchLike();
        List<Mob> mobs = new ArrayList<>();
        try {
            UUID owner = c.others().get(0).getUUID();
            for (int i = 0; i < 3; i++) {
                mobs.add(subordinate(helper, c, owner, 1.0 + i * 0.5, 0, 0));
            }
            int[][] caps = {{1, 1}, {2, 2}, {4, 3}, {0, 0}};
            for (int[] row : caps) {
                GroupsConfig.override("circle_npcs_per_member", row[0]);
                begin(helper, c, c.anchor().getUUID(), 6000, true);
                helper.assertTrue(CircleStage.current().npcs() == row[1], "cap " + row[0] + " counted " + CircleStage.current().npcs());
                RiteCost.discard();
            }
            GroupsConfig.override("circle_npcs_per_member", 4);
            GroupsConfig.override("coven_npcs_enabled", false);
            begin(helper, c, c.anchor().getUUID(), 6000, true);
            helper.assertTrue(CircleStage.current().npcs() == 0, "coven NPCs off still counted");
            RiteCost.discard();
            GroupsConfig.override("coven_npcs_enabled", null);
            CovenNpcs.overrideTag(t -> false);
            begin(helper, c, c.anchor().getUUID(), 6000, true);
            helper.assertTrue(CircleStage.current().npcs() == 0, "a subordinate outside the witch-like tag counted");
        } finally {
            end(helper, c, mobs);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSoloCasterWithASubordinateIsStillSolo(GameTestHelper helper) {
        Circle c = circleAt(helper, new BlockPos(2, 1, 1), 2);
        allWitchLike();
        List<Mob> mobs = new ArrayList<>();
        try {
            c.others().get(0).setPos(c.chalk().getX() + 40, c.chalk().getY(), c.chalk().getZ());
            mobs.add(subordinate(helper, c, c.anchor().getUUID(), 1.0, 0, 0));
            begin(helper, c, c.anchor().getUUID(), 6000, true);
            helper.assertTrue(CircleStage.current() == null || (CircleStage.current().npcs() == 0 && CircleStage.current().size() == 1), "a lone witch with a subordinate made a circle");
            helper.assertTrue(CovenPotency.factor() == 1.0, "a lone witch got a potency bonus");
        } finally {
            end(helper, c, mobs);
        }
        helper.succeed();
    }
}
