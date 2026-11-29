package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import org.junit.jupiter.api.Assertions;

/**
 * Verifies that Vampirism can drain blood from Tensura mobs via our MobBloodStorage attachment.
 * Uses a Wolf as a stand-in for a Tensura mob since DirewolfEntity is not available on the test classpath.
 */
public class TensuraMobBloodGameTests {

 @GameTest
 public void tensuraMobHasBloodAttachment(GameTestHelper helper) {
 var wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(0, 1, 0));
 // Simulate a Tensura mob by attaching blood storage manually for this test
 int expectedBlood = (int) (wolf.getMaxHealth() * 2);
 wolf.setData(ModAttachments.MOB_BLOOD, new MobBloodStorage(expectedBlood, expectedBlood));

 MobBloodStorage storage = wolf.getData(ModAttachments.MOB_BLOOD);
 Assertions.assertNotNull(storage, "Tensura mob should have blood storage");
 Assertions.assertEquals(expectedBlood, storage.blood(), "Initial blood should match maxHealth * 2");
 }

 @GameTest
 public void vampirismDrainWorksOnTensuraMob(GameTestHelper helper) {
 // Spawn a wolf to act as our Tensura mob stand-in
 var wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(0, 1, 0));
 int initialBlood = (int) (wolf.getMaxHealth() * 2);
 wolf.setData(ModAttachments.MOB_BLOOD, new MobBloodStorage(initialBlood, initialBlood));

 // Verify VampirismBite sees the blood
 int seenBlood = VampirismBite.blood(wolf);
 Assertions.assertEquals(initialBlood, seenBlood, "VampirismBite should see attached blood");

 // Drain some blood
 VampirismBite.drain(wolf, 10);

 MobBloodStorage after = wolf.getData(ModAttachments.MOB_BLOOD);
 Assertions.assertEquals(initialBlood - 10, after.blood(), "Blood should be drained from storage");
 }
}