package net.ofatech.supernaturalbloodlines.parts.bosses.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.KillCredit;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.ofatech.supernaturalbloodlines.core.boss.BossState;
import net.ofatech.supernaturalbloodlines.parts.bosses.BestiaryBackfill;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BeastDirector;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BossDirector;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.BeastEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.DeucalionEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.MikaelEntity;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineTestPlayer;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;

/** The Bestiary's boss defeat credit (spec 7.4) and the seen-boss backfill (D1). */
@PrefixGameTestTemplate(false)
public final class BestiaryBossGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String MIKAEL = NS + ":mikael";

    private BestiaryBossGameTests() {
    }

    private static LineTestPlayer at(GameTestHelper helper, double x) {
        LineTestPlayer p = LineTestPlayer.create(helper);
        p.setPos(helper.absoluteVec(new Vec3(2.5 + x, 1, 2.5)));
        return p;
    }

    private static boolean slain(ServerPlayer p, String id) {
        return FactionGuideSaved.found(p).contains(Bestiary.slain(id));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void originalDesiccateCreditsOnlyNear(GameTestHelper helper) {
        LineTestPlayer near = at(helper, 10);
        LineTestPlayer far = at(helper, 40);
        KillCredit.overridePlayers(List.of(near, far));
        try (BossTestRig rig = new BossTestRig(helper)) {
            MikaelEntity m = rig.spawn();
            helper.assertTrue(m.hurt(rig.plainBlow(), 10000F) && m.isDesiccated(), "control: the blow did not desiccate him");
            helper.assertTrue(slain(near, MIKAEL) && FactionGuideSaved.found(near).contains(FactionGuide.met(MIKAEL)), "the player 10 blocks off got nothing: " + FactionGuideSaved.found(near));
            helper.assertTrue(!slain(far, MIKAEL), "the player 40 blocks off was credited");
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void desiccateCommandCreditsNobody(GameTestHelper helper) {
        LineTestPlayer op = at(helper, 0);
        KillCredit.overridePlayers(List.of(op));
        try (BossTestRig rig = new BossTestRig(helper)) {
            MikaelEntity m = rig.spawn();
            rig.server.getCommands().performPrefixedCommand(op.createCommandSourceStack().withPermission(2), "supernaturalbloodlines admin boss mikael desiccate");
            helper.assertTrue(m.isDesiccated(), "control: the desiccate command did nothing");
            helper.assertTrue(!slain(op, MIKAEL), "the desiccate command credited the player beside him");
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void originalVoidDeathCreditsNobody(GameTestHelper helper) {
        LineTestPlayer near = at(helper, 2);
        KillCredit.overridePlayers(List.of(near));
        try (BossTestRig rig = new BossTestRig(helper)) {
            MikaelEntity m = rig.spawn();
            m.desiccate();
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(m, helper.getLevel().damageSources().fellOutOfWorld()));
            helper.assertTrue(!slain(near, MIKAEL), "a void death credited the player beside him");
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(m, rig.whiteOakBlow()));
            helper.assertTrue(slain(near, MIKAEL), "control: a white oak death credited nobody near");
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void deucalionDeathCreditsTally(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        String id = NS + ":deucalion";
        LineTestPlayer fighter = at(helper, 200); // far off, but in the tally
        LineTestPlayer bystander = at(helper, 200);
        LineTestPlayer killer = at(helper, 1);
        KillCredit.overridePlayers(List.of(fighter, bystander, killer));
        try (BossTestRig rig = new BossTestRig(helper)) {
            BossDirector.useMods(b -> true);
            DeucalionEntity d = BossDirector.spawnDeucalion(helper.getLevel(), null, helper.absolutePos(new BlockPos(2, 1, 2))).orElseThrow();
            d.tally().add(fighter.getUUID(), 30F);
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(d, killer.damageSources().playerAttack(killer)));
            helper.assertTrue(slain(fighter, id) && slain(killer, id), "the tally or the killer got nothing: " + FactionGuideSaved.found(fighter) + " / " + FactionGuideSaved.found(killer));
            helper.assertTrue(!slain(bystander, id), "a far player outside the tally was credited");
            d.dismissPack();
            d.discard();
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void beastCollapseCreditsTallyAndNear(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        String id = NS + ":beast_of_gevaudan";
        LineTestPlayer fighter = at(helper, 200);
        LineTestPlayer near = at(helper, 5);
        LineTestPlayer far = at(helper, 60);
        KillCredit.overridePlayers(List.of(fighter, near, far));
        try (BossTestRig rig = new BossTestRig(helper)) {
            BossTestRig.fixedGround();
            BossDirector.useMods(b -> true);
            BossDirector.useMoon(l -> false);
            BeastDirector.spawnHost(helper.getLevel(), null, helper.absolutePos(new BlockPos(4, 1, 4))).orElseThrow();
            helper.assertTrue(BeastDirector.change(helper.getLevel()), "the Host did not change");
            BeastEntity beast = (BeastEntity) BossDirector.anyBossBody(rig.server, BossId.BEAST_OF_GEVAUDAN);
            beast.completeMorph();
            rig.index.of(BossId.BEAST_OF_GEVAUDAN).tally.add(fighter.getUUID(), 40F);
            beast.setHealth(beast.getMaxHealth() * 0.25F);
            BeastDirector.watch(helper.getLevel(), beast);
            helper.assertTrue(beast.collapsing(), "control: the Beast did not collapse");
            helper.assertTrue(slain(fighter, id) && slain(near, id), "the tally or the player near got nothing");
            helper.assertTrue(!slain(far, id), "the player 60 blocks off was credited");
            helper.assertTrue(!slain(near, NS + ":gevaudan_spirit"), "the collapse ended the Spirit's entry too");
            BeastDirector.clear(rig.server);
            beast.discard();
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void beastKillCommandCreditsNobody(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        String id = NS + ":beast_of_gevaudan";
        LineTestPlayer fighter = at(helper, 200);
        LineTestPlayer near = at(helper, 5);
        KillCredit.overridePlayers(List.of(fighter, near));
        try (BossTestRig rig = new BossTestRig(helper)) {
            BossTestRig.fixedGround();
            BossDirector.useMods(b -> true);
            BossDirector.useMoon(l -> false);
            BeastDirector.spawnHost(helper.getLevel(), null, helper.absolutePos(new BlockPos(4, 1, 4))).orElseThrow();
            helper.assertTrue(BeastDirector.change(helper.getLevel()), "the Host did not change");
            BeastEntity beast = (BeastEntity) BossDirector.anyBossBody(rig.server, BossId.BEAST_OF_GEVAUDAN);
            beast.completeMorph();
            rig.index.of(BossId.BEAST_OF_GEVAUDAN).tally.add(fighter.getUUID(), 40F);
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(beast, helper.getLevel().damageSources().genericKill()));
            helper.assertTrue(beast.collapsing(), "control: /kill did not collapse the Beast");
            helper.assertTrue(!slain(fighter, id) && !slain(near, id), "/kill credited the Beast's defeat");
            BeastDirector.clear(rig.server);
            beast.discard();
        } finally {
            KillCredit.overridePlayers(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loginBackfillsSeenBosses(GameTestHelper helper) {
        LineTestPlayer p = at(helper, 0);
        try (BossTestRig rig = new BossTestRig(helper)) {
            rig.index.of(BossId.MIKAEL).state = BossState.DEAD;
            rig.index.of(BossId.KLAUS).state = BossState.ACTIVE;
            helper.assertTrue(BestiaryBackfill.backfill(p), "nothing was written");
            List<String> found = FactionGuideSaved.found(p);
            helper.assertTrue(found.contains(FactionGuide.met(MIKAEL)), "a seen Mikael was not backfilled: " + found);
            helper.assertTrue(found.contains(FactionGuide.met(NS + ":klaus")) == ModList.get().isLoaded("werewolves"), "Klaus followed the wrong rule: " + found);
            helper.assertTrue(!found.contains(FactionGuide.met(NS + ":elijah")), "an unseen boss was backfilled");
            helper.assertTrue(found.stream().noneMatch(s -> s.startsWith("slain:")), "the backfill gave slain");
        }
        helper.succeed();
    }
}
