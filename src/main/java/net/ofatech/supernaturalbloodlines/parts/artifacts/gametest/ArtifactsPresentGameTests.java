package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.TheCureItem;

/** The artifacts part needs only Vampirism: its items exist with or without Enchanted (registered only where the part initialised). */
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
    public static void artifactItemsAreRegistered(GameTestHelper helper) {
        for (String id : new String[] {"sun_ring", "vervain", "white_oak_ash_dagger"}) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, id)), id + " is not registered");
        }
        // the worldgen JSONs name these blocks (boot matrix B2)
        for (String id : new String[] {"mountain_ash_log", "mountain_ash_sapling"}) {
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, id)), id + " is not registered");
        }
        helper.assertTrue(ArtifactItems.SUN_RING.isBound() && ArtifactItems.VERVAIN.isBound() && ArtifactItems.ASH_DAGGER.isBound(), "an artifacts holder is unbound");
        helper.succeed();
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
