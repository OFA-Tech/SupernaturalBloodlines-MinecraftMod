package net.ofatech.supernaturalbloodlines.parts.bosses.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AshBarrierGameTests;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossesConfig;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BeastDirector;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BossDirector;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.BeastEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.BossFactions;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.BossNpc;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.DeucalionEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.KlausEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.MikaelEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.PeterHaleEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.RebekahEntity;

/**
 * Mountain ash holds every boss of ours but the Host and the Spirit, and the wolf bosses and vampire bosses fight each other (R530, R531). The ash tests use the
 * 16x10x16 template {@code tall} and the ring of {@link AshBarrierGameTests}; the bosses stand still (no AI) and are moved the way the barrier test moves a player.
 */
@PrefixGameTestTemplate(false)
public final class BossFactionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Vec3 CENTRE = new Vec3(8.5, 1, 8.5);

    private BossFactionGameTests() {
    }

    private static void world() {
        BossTestRig.fixedGround();
        BossDirector.useMoon(l -> false);
        BossDirector.useMods(b -> true);
        BossDirector.useRoll(() -> 0.0);
        BossDirector.useWorld(l -> List.of(), null);
        BossesConfig.override("deucalion_pack_alphas", 0);
    }

    private static BlockPos spot(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(2, 1, 2));
    }

    private static BeastEntity beast(GameTestHelper helper, BossTestRig rig) {
        BeastDirector.spawnHost(helper.getLevel(), null, spot(helper)).orElseThrow();
        helper.assertTrue(BeastDirector.change(helper.getLevel()), "the Host did not change");
        BeastEntity b = (BeastEntity) BossDirector.anyBossBody(rig.server, BossId.BEAST_OF_GEVAUDAN);
        b.completeMorph();
        return b;
    }

    private static void run(Mob e, int ticks) {
        for (int i = 0; i < ticks && !e.isRemoved(); i++) {
            e.tickCount++;
            e.tick();
        }
    }

    private static void sweep(GameTestHelper helper, BossTestRig rig) {
        BeastDirector.clear(rig.server);
        helper.getLevel().getEntitiesOfClass(BossNpc.class, new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.getLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    // ---- mountain ash ----

    /** The line block is the artifacts part's: with that part off there is no ring to test, and the test passes without running. */
    private static boolean noAsh(GameTestHelper helper) {
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NS, "mountain_ash_line"))) {
            return false;
        }
        helper.succeed();
        return true;
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void everyBossStopsAtAClosedRingOfMountainAshFromInsideAndAZombieDoesNot(GameTestHelper helper) {
        ringTest(helper, false);
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void everyBossStopsAtAClosedRingOfMountainAshFromOutside(GameTestHelper helper) {
        ringTest(helper, true);
    }

    /** Nine bosses and a zombie jump at the ring (each test gets fresh bodies: a body put somewhere else is put back to where the barrier last saw it). */
    private static void ringTest(GameTestHelper helper, boolean inbound) {
        if (noAsh(helper)) {
            return;
        }
        AshBarrierGameTests.ring(helper);
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            BossesConfig.override("boss_faction_fights", false);
            Map<String, Mob> bosses = new LinkedHashMap<>();
            bosses.put("mikael", rig.spawn());
            bosses.put("klaus", rig.spawnKlaus());
            bosses.put("elijah", rig.spawnElijah());
            bosses.put("rebekah", rig.spawnRebekah());
            bosses.put("kol", rig.spawnKol());
            bosses.put("finn", rig.spawnFinn());
            bosses.put("deucalion", BossDirector.spawnDeucalion(helper.getLevel(), null, spot(helper)).orElseThrow());
            bosses.put("peter_hale", BossDirector.spawnPeterAt(helper.getLevel(), spot(helper)).orElseThrow());
            bosses.put("beast", beast(helper, rig));
            Mob zombie = EntityType.ZOMBIE.create(helper.getLevel());
            helper.getLevel().addFreshEntity(zombie);
            zombie.setNoAi(true);
            Vec3 from = inbound ? new Vec3(11.8, 1, 8.5) : CENTRE;
            Vec3 jump = inbound ? new Vec3(-0.25, 0.9, 0) : AshBarrierGameTests.HIGH_JUMP_EAST;
            AshBarrierGameTests.fly(helper, zombie, from, jump, 30);
            double zx = AshBarrierGameTests.x(helper, zombie);
            helper.assertTrue(inbound ? zx < 7 : zx > 11, "setup: the jump does not clear the ring, so it proves nothing: a zombie ended at x " + zx);
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, Mob> e : bosses.entrySet()) {
                e.getValue().setNoAi(true);
                AshBarrierGameTests.fly(helper, e.getValue(), from, jump, 30);
                double x = AshBarrierGameTests.x(helper, e.getValue());
                if (inbound ? x < 10.0 : x >= 10.0) {
                    out.add(e.getKey() + " at x " + x);
                }
            }
            helper.assertTrue(out.isEmpty(), "mountain ash did not hold " + (inbound ? "(got in): " : "(got out): ") + out);
            zombie.discard();
            sweep(helper, rig);
        } finally {
            BossesConfig.override("boss_faction_fights", null);
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void theHostAndTheBeastWithAshSwitchedOffPassAClosedRing(GameTestHelper helper) {
        if (noAsh(helper)) {
            return;
        }
        AshBarrierGameTests.ring(helper);
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            BossesConfig.override("boss_faction_fights", false);
            var host = BeastDirector.spawnHost(helper.getLevel(), null, spot(helper)).orElseThrow();
            helper.assertTrue(!Supernatural.isAshBound(host), "the Host is held by ash: he is no beast yet");
            host.setNoAi(true);
            AshBarrierGameTests.fly(helper, host, CENTRE, AshBarrierGameTests.HIGH_JUMP_EAST, 30);
            helper.assertTrue(AshBarrierGameTests.x(helper, host) > 11, "the Host was held by the ring: x " + AshBarrierGameTests.x(helper, host));
            helper.assertTrue(BeastDirector.change(helper.getLevel()), "the Host did not change");
            BeastEntity b = (BeastEntity) BossDirector.anyBossBody(rig.server, BossId.BEAST_OF_GEVAUDAN);
            b.completeMorph();
            b.setNoAi(true);
            BossesConfig.override("beast_respects_ash", false);
            AshBarrierGameTests.fly(helper, b, CENTRE, AshBarrierGameTests.HIGH_JUMP_EAST, 30);
            helper.assertTrue(AshBarrierGameTests.x(helper, b) > 11, "the Beast was held with beast_respects_ash off: x " + AshBarrierGameTests.x(helper, b));
            sweep(helper, rig);
        } finally {
            BossesConfig.override("boss_faction_fights", null);
        }
        helper.succeed();
    }

    // ---- fights ----

    private static boolean fights(Mob a, Mob b, int ticks) {
        for (int i = 0; i < ticks; i++) {
            run(a, 1);
            run(b, 1);
            if (a.getTarget() == b || b.getTarget() == a) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void aVampireBossAndAWolfBossGoForEachOtherAndTheSameSideDoNot(GameTestHelper helper) {
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            MikaelEntity mikael = rig.spawn();
            RebekahEntity rebekah = rig.spawnRebekah();
            KlausEntity klaus = rig.spawnKlaus();
            DeucalionEntity deucalion = BossDirector.spawnDeucalion(helper.getLevel(), null, helper.absolutePos(new BlockPos(8, 1, 2))).orElseThrow();
            PeterHaleEntity peter = BossDirector.spawnPeterAt(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 3))).orElseThrow();
            mikael.setPos(helper.absoluteVec(new Vec3(2.5, 1, 6)));
            rebekah.setPos(helper.absoluteVec(new Vec3(3.5, 1, 6)));
            klaus.setPos(helper.absoluteVec(new Vec3(4.5, 1, 6)));
            deucalion.setPos(helper.absoluteVec(new Vec3(8.5, 1, 6)));
            peter.setPos(helper.absoluteVec(new Vec3(9.5, 1, 6)));
            // same side: no target for 200 ticks
            for (int i = 0; i < 200; i++) {
                for (Mob m : new Mob[] {mikael, rebekah, klaus, deucalion, peter}) {
                    run(m, 1);
                }
                helper.assertTrue(mikael.getTarget() != rebekah && rebekah.getTarget() != mikael, "two Originals went for each other");
                helper.assertTrue(mikael.getTarget() != klaus && rebekah.getTarget() != klaus && klaus.getTarget() != mikael && klaus.getTarget() != rebekah, "Klaus and an Original went for each other");
                helper.assertTrue(deucalion.getTarget() != peter && peter.getTarget() != deucalion, "two wolves went for each other");
            }
            helper.assertTrue(isFoe(mikael, deucalion) && isFoe(deucalion, mikael) && isFoe(klaus, peter) && isFoe(peter, klaus) && isFoe(rebekah, peter),
                    "a vampire side and a wolf side are not foes");
            sweep(helper, rig);
        }
        helper.succeed();
    }

    private static boolean isFoe(Mob a, LivingEntity b) {
        return net.ofatech.supernaturalbloodlines.core.boss.FactionRules.foes(BossFactions.side(a), BossFactions.side(b));
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 600)
    public static void aVampireBossTargetsAWolfBossAndTheWolfBossTargetsTheVampire(GameTestHelper helper) {
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            MikaelEntity mikael = rig.spawn();
            DeucalionEntity deucalion = BossDirector.spawnDeucalion(helper.getLevel(), null, helper.absolutePos(new BlockPos(8, 1, 2))).orElseThrow();
            mikael.setPos(helper.absoluteVec(new Vec3(3.5, 1, 6)));
            deucalion.setPos(helper.absoluteVec(new Vec3(9.5, 1, 6)));
            boolean mikaelFirst = false;
            boolean deucalionFirst = false;
            for (int i = 0; i < 400 && !(mikaelFirst && deucalionFirst); i++) {
                run(mikael, 1);
                run(deucalion, 1);
                mikaelFirst |= mikael.getTarget() == deucalion;
                deucalionFirst |= deucalion.getTarget() == mikael;
            }
            helper.assertTrue(mikaelFirst, "the vampire boss never targeted the wolf boss");
            helper.assertTrue(deucalionFirst, "the wolf boss never targeted the vampire boss");
            sweep(helper, rig);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 600)
    public static void klausFightsAWolfBossAndNothingWithTheSwitchOff(GameTestHelper helper) {
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            KlausEntity klaus = rig.spawnKlaus();
            PeterHaleEntity peter = BossDirector.spawnPeterAt(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 2))).orElseThrow();
            klaus.setPos(helper.absoluteVec(new Vec3(3.5, 1, 6)));
            peter.setPos(helper.absoluteVec(new Vec3(9.5, 1, 6)));
            BossesConfig.override("boss_faction_fights", false);
            helper.assertTrue(!fights(klaus, peter, 250), "bosses fought with boss_faction_fights off");
            BossesConfig.override("boss_faction_fights", true);
            helper.assertTrue(fights(klaus, peter, 350), "Klaus and Peter never went for each other");
            sweep(helper, rig);
        } finally {
            BossesConfig.override("boss_faction_fights", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBossIsNeverTakenBelowHalfByAnotherSidesBlowsAndAnOriginalIsNotDesiccated(GameTestHelper helper) {
        try (BossTestRig rig = new BossTestRig(helper)) {
            world();
            MikaelEntity mikael = rig.spawn();
            DeucalionEntity deucalion = BossDirector.spawnDeucalion(helper.getLevel(), null, helper.absolutePos(new BlockPos(8, 1, 2))).orElseThrow();
            for (int i = 0; i < 6; i++) {
                mikael.invulnerableTime = 0;
                mikael.hurt(helper.getLevel().damageSources().mobAttack(deucalion), 1000.0F);
            }
            helper.assertTrue(mikael.isAlive() && !mikael.isDesiccated(), "a wolf boss brought an Original down");
            helper.assertTrue(mikael.getHealth() >= mikael.getMaxHealth() * 0.5F - 0.01F, "a wolf boss took him below half: " + mikael.getHealth() + " of " + mikael.getMaxHealth());
            helper.assertTrue(mikael.getHealth() < mikael.getMaxHealth() * 0.5F + 0.01F, "the blows did nothing at all: " + mikael.getHealth());
            sweep(helper, rig);
        }
        helper.succeed();
    }

}
