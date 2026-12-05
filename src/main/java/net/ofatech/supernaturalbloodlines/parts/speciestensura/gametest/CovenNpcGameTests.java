package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.clean;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.join;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.online;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.vampire;
import static net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTestKit.witch;

import io.github.manasmods.tensura.entity.template.subclass.ISubordinate;
import io.github.manasmods.tensura.registry.entity.MonsterEntityTypes;
import io.github.manasmods.tensura.entity.monster.DirewolfEntity;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers.TalkingDuelist;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.npc.CovenNpcs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcIndex;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.NpcSubordinates;

/**
 * Plan 20e, R336: a real Tensura subordinate (a tamed direwolf) of a coven member joins the coven only when it is witch-like, a clan takes none and a
 * switch off releases it. The direwolf is not in the shipped tag, so the tag is stood in for by a test override.
 */
@PrefixGameTestTemplate(false)
public final class CovenNpcGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private CovenNpcGameTests() {
    }

    private static DirewolfEntity direwolfOf(GameTestHelper helper, java.util.UUID owner) {
        DirewolfEntity d = helper.spawn(MonsterEntityTypes.DIREWOLF.get(), new Vec3(5.5, 1, 4.5));
        d.setOwnerUUID(owner);
        d.setTame(true, false);
        return d;
    }

    private static void end(GameTestHelper helper, DirewolfEntity d, TalkingDuelist... players) {
        NpcIndex.get(helper.getLevel()).remove(d.getUUID());
        d.discard();
        CovenNpcs.overrideTag(null);
        clean(helper, players);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchLikeSubordinateOfACovenMemberJoinsAndANonWitchLikeOneDoesNot(GameTestHelper helper) {
        TalkingDuelist leader = witch(helper, 1.5);
        TalkingDuelist member = witch(helper, 2.5);
        online(leader, member);
        DirewolfEntity d = direwolfOf(helper, member.getUUID());
        try {
            helper.assertTrue(join(leader, member), "no coven");
            CovenNpcs.overrideTag(t -> false);
            helper.assertTrue(!NpcSubordinates.evaluate(d), "a subordinate that is not witch-like joined a coven");
            CovenNpcs.overrideTag(t -> t == MonsterEntityTypes.DIREWOLF.get());
            helper.assertTrue(NpcSubordinates.evaluate(d) && NpcSubordinates.isMember(d), "a witch-like subordinate did not join the coven");
            GroupsConfig.override("coven_npcs_enabled", false);
            helper.assertTrue(!NpcSubordinates.evaluate(d) && !NpcSubordinates.isMember(d), "a coven kept a subordinate with coven NPCs off");
        } finally {
            end(helper, d, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aClanTakesNoSubordinateAndReleasesOneItWronglyBound(GameTestHelper helper) {
        TalkingDuelist leader = vampire(helper, 1.5);
        TalkingDuelist member = vampire(helper, 2.5);
        online(leader, member);
        DirewolfEntity d = direwolfOf(helper, member.getUUID());
        try {
            helper.assertTrue(join(leader, member), "no clan");
            CovenNpcs.overrideTag(t -> true);
            helper.assertTrue(!NpcSubordinates.evaluate(d) && !NpcSubordinates.isMember(d), "a clan bound a Tensura subordinate");
            helper.assertTrue(d instanceof ISubordinate, "the test mob is no subordinate");
        } finally {
            end(helper, d, leader, member);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theDenyListBeatsTheTag(GameTestHelper helper) {
        helper.assertTrue(CovenNpcs.denied(net.minecraft.resources.ResourceLocation.withDefaultNamespace("witch")), "the vanilla witch is allowed");
        helper.assertTrue(CovenNpcs.denied(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("enchanted", "anything")), "an Enchanted type is allowed");
        helper.assertTrue(!CovenNpcs.denied(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tensura", "direwolf")), "a Tensura type is denied");
        helper.succeed();
    }
}