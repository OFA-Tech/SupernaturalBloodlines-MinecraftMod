package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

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
import top.theillusivec4.curios.api.CuriosApi;

/** R623: what is worn in a Curios slot touches a creature like what is carried. Links Curios, so the part registers it only when Curios is loaded. */
@PrefixGameTestTemplate(false)
public final class TouchCuriosGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TouchCuriosGameTests() {
    }

    private static ItemStack wear(GameTestHelper helper, ServerPlayer p, ItemStack stack) {
        var inv = CuriosApi.getCuriosInventory(p);
        helper.assertTrue(inv.isPresent() && inv.get().getStacksHandler("ring").isPresent(), "the player has no ring slot");
        inv.get().getStacksHandler("ring").get().getStacks().setStackInSlot(0, stack);
        return stack;
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInACuriosSlotWeakensAVampireButDoesNotSlowIt(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        ItemStack jar = wear(helper, vampire, new ItemStack(MountainAsh.JAR.get()));
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.has(vampire, MobEffects.WEAKNESS), "a jar in a Curios slot did not weaken a vampire");
        helper.assertTrue(!TouchGameTests.has(vampire, MobEffects.MOVEMENT_SLOWDOWN), "a jar in a Curios slot slowed a vampire: it is not in hand");
        helper.assertTrue(!jar.isEmpty(), "the jar was taken out of the slot: it is not loose ash");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.slots.WornStacks.of(vampire).contains(jar), "the Charter scan's reader does not see the Curios slot");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVervainPouchInACuriosSlotWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        wear(helper, vampire, new ItemStack(ArtifactItems.VERVAIN_POUCH.get()));
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.has(vampire, MobEffects.WEAKNESS) && TouchGameTests.healthy(vampire), "a pouch in a Curios slot did not only weaken a vampire");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void looseAshInACuriosSlotDropsOutAndBurns(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        ItemStack ash = wear(helper, vampire, new ItemStack(MountainAsh.DUST.get(), 2));
        Touch.scan(vampire);
        helper.assertTrue(ash.isEmpty(), "the ash stayed in the slot: " + ash);
        helper.assertTrue(TouchGameTests.dustOnTheGround(helper, vampire) == 1, "the ash did not drop out: " + TouchGameTests.dustOnTheGround(helper, vampire));
        helper.assertTrue(TouchGameTests.lost(vampire, 2.0f), "the ash did not burn: " + vampire.getHealth());
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void looseVervainInACuriosSlotBurnsAVampireAndAHumanFeelsNothing(GameTestHelper helper) {
        ServerPlayer vampire = TouchGameTests.vampire(helper);
        wear(helper, vampire, new ItemStack(ArtifactItems.VERVAIN.get()));
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.has(vampire, MobEffects.WEAKNESS) && TouchGameTests.lost(vampire, 1.0f), "vervain worn in a Curios slot did not burn a vampire: " + vampire.getHealth());

        ServerPlayer human = TouchGameTests.human(helper);
        wear(helper, human, new ItemStack(ArtifactItems.VERVAIN.get()));
        Touch.scan(human);
        helper.assertTrue(TouchGameTests.healthy(human) && !TouchGameTests.has(human, MobEffects.WEAKNESS), "a human felt vervain worn in a Curios slot");
        helper.succeed();
    }
}
