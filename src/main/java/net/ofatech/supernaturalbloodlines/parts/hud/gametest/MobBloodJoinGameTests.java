package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.MobBloodInitializer;

/**
 * A mob the initializer fills (no Vampirism creature data, so not a PathfinderMob: a slime) keeps its drained blood when it joins the level again
 * (a chunk reload). Needs Vampirism and Tensura, as the initializer.
 */
@PrefixGameTestTemplate(false)
public final class MobBloodJoinGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MobBloodJoinGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDrainedMobStaysDrainedWhenItJoinsAgain(GameTestHelper helper) {
        Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, new BlockPos(1, 1, 1));
        MobBloodInitializer.onEntityJoin(new EntityJoinLevelEvent(slime, helper.getLevel()));
        MobBloodStorage first = slime.getData(ModAttachments.MOB_BLOOD);
        helper.assertTrue(first.maxBlood() > 0 && first.blood() == first.maxBlood(), "setup: the initializer did not fill the slime: " + first);
        slime.setData(ModAttachments.MOB_BLOOD, first.drain(first.maxBlood()));
        MobBloodInitializer.onEntityJoin(new EntityJoinLevelEvent(slime, helper.getLevel()));
        MobBloodStorage after = slime.getData(ModAttachments.MOB_BLOOD);
        helper.assertTrue(after.blood() == 0 && after.maxBlood() == first.maxBlood(), "a drained mob was refilled on join: " + after);
        slime.discard();
        helper.succeed();
    }
}
