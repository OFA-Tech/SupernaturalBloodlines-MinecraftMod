package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.TheCureItem;

/** The artifacts part's Enchanted side (registered only where the part initialised; the always-on item check is BloodlineGameTests.artifactsItemsFollowThePart). */
@PrefixGameTestTemplate(false)
public final class ArtifactsPresentGameTests {
    private ArtifactsPresentGameTests() {
    }

    /** For a test of the part's Enchanted side (rites, the Cure, the kettle): passes it without Enchanted, where that side is not added. */
    static boolean withoutEnchanted(GameTestHelper helper) {
        if (ModList.get().isLoaded("enchanted")) {
            return false;
        }
        helper.succeed();
        return true;
    }

    @GameTest(template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void theCureIsRefusedOnlyWithoutEnchanted(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ArtifactItems.THE_CURE.get()));
        boolean refused = !ArtifactItems.THE_CURE.get().use(helper.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction();
        helper.assertTrue(refused == !ModList.get().isLoaded("enchanted"), "the Cure is refused " + refused + " with Enchanted " + ModList.get().isLoaded("enchanted"));
        helper.assertTrue(TheCureItem.usable() == ModList.get().isLoaded("enchanted"), "usable() does not follow Enchanted");
        helper.succeed();
    }
}
