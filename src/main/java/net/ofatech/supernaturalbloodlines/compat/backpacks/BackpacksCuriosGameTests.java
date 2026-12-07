package net.ofatech.supernaturalbloodlines.compat.backpacks;

import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.backpack;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.human;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.vampire;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;
import top.theillusivec4.curios.api.CuriosApi;

/** R570 with a backpack worn in Curios' back slot, where Backpacks puts it when Curios is installed. Registered only with Curios, Backpacks and Vampirism. */
@PrefixGameTestTemplate(false)
public final class BackpacksCuriosGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BackpacksCuriosGameTests() {
    }

    private static void wearInBackSlot(GameTestHelper helper, ServerPlayer p, ItemStack backpack) {
        var inv = CuriosApi.getCuriosInventory(p);
        helper.assertTrue(inv.isPresent() && inv.get().getStacksHandler("back").isPresent(), "the player has no Curios back slot");
        inv.get().getStacksHandler("back").get().getStacks().setStackInSlot(0, backpack);
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInABackpackInTheCuriosBackSlotWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        wearInBackSlot(helper, vampire, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(vampire);
        helper.assertTrue(vampire.hasEffect(MobEffects.WEAKNESS), "a jar inside a backpack in the Curios back slot did not weaken a vampire");
        ServerPlayer human = human(helper);
        wearInBackSlot(helper, human, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(human);
        helper.assertTrue(!human.hasEffect(MobEffects.WEAKNESS), "a human felt the jar in the Curios back slot");
        helper.succeed();
    }
}
