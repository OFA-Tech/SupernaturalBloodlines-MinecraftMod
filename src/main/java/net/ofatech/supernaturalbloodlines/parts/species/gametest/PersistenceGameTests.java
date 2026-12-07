package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcBond;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcMembers;

/**
 * A mod that stops mobs that picked up gear from staying (LetMeDespawn, compat wave 1, R621) puts a mob back to what it was before the gear. So what is ours
 * must already stay when it is made: a member of a pack of any source, and a Hybrid. Needs no other mod.
 */
@PrefixGameTestTemplate(false)
public final class PersistenceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PersistenceGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBoundMemberOfAnySourceStaysPut(GameTestHelper helper) {
        ServerPlayer owner = TestPlayers.create(helper);
        for (NpcBond bond : new NpcBond[] {NpcBond.tensura(owner.getUUID(), 0), NpcBond.brother(owner.getUUID(), 0, 0)}) {
            Zombie member = EntityType.ZOMBIE.create(helper.getLevel());
            member.setNoAi(true);
            member.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
            helper.getLevel().addFreshEntity(member);
            helper.assertTrue(!member.isPersistenceRequired(), "control: a fresh zombie is persistent");
            NpcMembers.bind(member, owner, bond);
            helper.assertTrue(member.isPersistenceRequired(), "a " + bond.source() + " member can still despawn");
            member.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridMobIsPersistent(GameTestHelper helper) {
        HybridMob hybrid = HybridMobs.HYBRID_MOB.get().create(helper.getLevel());
        helper.assertTrue(hybrid != null && hybrid.isPersistenceRequired(), "a Hybrid made any way but the feed can despawn");
        helper.succeed();
    }
}
