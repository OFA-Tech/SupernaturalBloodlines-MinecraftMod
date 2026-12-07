package net.ofatech.supernaturalbloodlines.compat.backpacks;

import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.backpack;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.human;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.vampire;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/** R610 with a backpack worn in an Accessories back slot. Registered only with Accessories, Backpacks and Vampirism. */
@PrefixGameTestTemplate(false)
public final class BackpacksAccessoriesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BackpacksAccessoriesGameTests() {
    }

    private static void wear(GameTestHelper helper, ServerPlayer p, ItemStack backpack) {
        AccessoriesCapability cap = AccessoriesCapability.get(p);
        helper.assertTrue(cap != null, "the player has no Accessories capability");
        var ref = cap.attemptToEquipAccessory(backpack);
        helper.assertTrue(ref != null, "the backpack could not be put in an Accessories slot");
        int[] found = {0};
        net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider.get().runOnBackpacks(p, (b, h, id, slot) -> {
            found[0]++;
            return false;
        });
        helper.assertTrue(found[0] > 0, "Backpacks' own walk does not find a backpack in the Accessories slot " + ref.slotName() + "#" + ref.slot() + " (containers " + cap.getContainers().keySet() + ")");
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInABackpackInAnAccessoriesSlotWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        wear(helper, vampire, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(vampire);
        helper.assertTrue(vampire.hasEffect(MobEffects.WEAKNESS), "a jar inside a backpack in an Accessories slot did not weaken a vampire");
        ServerPlayer human = human(helper);
        wear(helper, human, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(human);
        helper.assertTrue(!human.hasEffect(MobEffects.WEAKNESS), "a human felt the jar in an Accessories slot");
        helper.succeed();
    }
}
