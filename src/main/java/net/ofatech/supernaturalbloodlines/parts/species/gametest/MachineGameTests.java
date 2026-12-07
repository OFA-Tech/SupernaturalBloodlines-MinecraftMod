package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;

/** Compat wave 3, I20 (R724): a machine's fake player (a Create deployer, a mob crusher) cannot hurt the Hybrid mob; a person can. */
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MachineGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aMachineCannotHurtTheHybridMobAndAPersonCan(GameTestHelper helper) {
        HybridMob hybrid = HybridMobs.HYBRID_MOB.get().create(helper.getLevel());
        hybrid.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        helper.getLevel().addFreshEntity(hybrid);
        hybrid.setNoAi(true);
        try {
            ServerPlayer machine = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "[Mob Crusher]"));
            float before = hybrid.getHealth();
            hybrid.hurt(machine.damageSources().playerAttack(machine), 4f);
            helper.assertTrue(hybrid.getHealth() == before, "a machine hurt the Hybrid mob: " + before + " -> " + hybrid.getHealth());
            hybrid.invulnerableTime = 0;
            ServerPlayer person = TestPlayers.create(helper);
            hybrid.hurt(person.damageSources().playerAttack(person), 4f);
            helper.assertTrue(hybrid.getHealth() < before, "control: a person could not hurt it either (" + hybrid.getHealth() + ")");
        } finally {
            hybrid.discard();
        }
        helper.succeed();
    }
}
