package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/**
 * R623: what is worn in an Accessories slot (Accessorify's slots are Accessories slots) touches a creature like what is carried. Links Accessories, so the
 * part registers it only when Accessories is loaded.
 */
@PrefixGameTestTemplate(false)
public final class TouchAccessoriesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TouchAccessoriesGameTests() {
    }

    private static ItemStack wear(GameTestHelper helper, ServerPlayer p, ItemStack stack) {
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        helper.assertTrue(cap != null && cap.getContainers().get("ring") != null, "the player has no ring slot");
        cap.getContainers().get("ring").getAccessories().setItem(0, stack);
        return stack;
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInAnAccessoriesSlotWeakensAVampireButDoesNotSlowIt(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        ItemStack jar = wear(helper, vampire, new ItemStack(MountainAsh.JAR.get()));
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.has(vampire, MobEffects.WEAKNESS), "a jar in an Accessories slot did not weaken a vampire");
        helper.assertTrue(!TouchGameTests.has(vampire, MobEffects.MOVEMENT_SLOWDOWN), "a jar in an Accessories slot slowed a vampire: it is not in hand");
        helper.assertTrue(!jar.isEmpty(), "the jar was taken out of the slot: it is not loose ash");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void looseAshInAnAccessoriesSlotDropsOutAndBurns(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        ItemStack ash = wear(helper, vampire, new ItemStack(MountainAsh.DUST.get(), 2));
        Touch.scan(vampire);
        helper.assertTrue(ash.isEmpty(), "the ash stayed in the slot: " + ash);
        helper.assertTrue(TouchGameTests.dustOnTheGround(helper, vampire) == 1, "the ash did not drop out: " + TouchGameTests.dustOnTheGround(helper, vampire));
        helper.assertTrue(TouchGameTests.lost(vampire, 2.0f), "the ash did not burn: " + vampire.getHealth());
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void looseVervainInAnAccessoriesSlotBurnsAVampire(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        wear(helper, vampire, new ItemStack(ArtifactItems.VERVAIN.get()));
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.has(vampire, MobEffects.WEAKNESS) && TouchGameTests.lost(vampire, 1.0f), "vervain worn in an Accessories slot did not burn a vampire: " + vampire.getHealth());
        helper.succeed();
    }
}
