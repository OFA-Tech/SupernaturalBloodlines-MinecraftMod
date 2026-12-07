package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AshBarrierGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;

/** Mountain ash holds the Hybrid mob, from inside and from outside, and a zombie passes (R549). Needs the artifacts part (the ash) and the 16x10x16 template {@code tall}. */
@PrefixGameTestTemplate(false)
public final class HybridMobAshGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Vec3 CENTRE = new Vec3(8.5, 1, 8.5);

    private HybridMobAshGameTests() {
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHybridMobStopsAtAClosedRingFromInsideAndAZombieDoesNot(GameTestHelper helper) {
        ring(helper, false);
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHybridMobStopsAtAClosedRingFromOutside(GameTestHelper helper) {
        ring(helper, true);
    }

    private static void ring(GameTestHelper helper, boolean inbound) {
        AshBarrierGameTests.ring(helper);
        HybridMob hybrid = HybridMobs.HYBRID_MOB.get().create(helper.getLevel());
        Mob zombie = EntityType.ZOMBIE.create(helper.getLevel());
        try {
            helper.assertTrue(Supernatural.isAshBound(hybrid), "the Hybrid mob is not ash bound");
            for (Mob m : new Mob[] {hybrid, zombie}) {
                helper.getLevel().addFreshEntity(m);
                m.setNoAi(true);
            }
            Vec3 from = inbound ? new Vec3(11.8, 1, 8.5) : CENTRE;
            Vec3 jump = inbound ? new Vec3(-0.25, 0.9, 0) : AshBarrierGameTests.HIGH_JUMP_EAST;
            AshBarrierGameTests.fly(helper, zombie, from, jump, 30);
            double zx = AshBarrierGameTests.x(helper, zombie);
            helper.assertTrue(inbound ? zx < 7 : zx > 11, "setup: the jump does not clear the ring, so it proves nothing: a zombie ended at x " + zx);
            AshBarrierGameTests.fly(helper, hybrid, from, jump, 30);
            double x = AshBarrierGameTests.x(helper, hybrid);
            helper.assertTrue(inbound ? x >= 10.0 : x < 10.0, "mountain ash did not hold the Hybrid mob " + (inbound ? "(got in)" : "(got out)") + ": x " + x);
        } finally {
            hybrid.discard();
            zombie.discard();
        }
        helper.succeed();
    }
}
