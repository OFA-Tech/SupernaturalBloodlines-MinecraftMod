package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SiresBlood;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

/**
 * Owner rule (2026-12-07): an input that is not one of our unique items takes its shared tag. The stand-in is a name tag that no tag names; it works only while a
 * test puts it in the tag ({@link SilverTestTag}), so each test passes on the tag and not on the item.
 */
@PrefixGameTestTemplate(false)
public final class TagInputsGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TagInputsGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTaserIsRepairedWithAnyDustOfTheRedstoneTag(GameTestHelper helper) {
        Item taser = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "taser"));
        ItemStack tool = new ItemStack(taser);
        ItemStack standIn = new ItemStack(Items.NAME_TAG);
        helper.assertTrue(!taser.isValidRepairItem(tool, standIn), "an item no tag names repaired the taser");
        try (SilverTestTag tag = SilverTestTag.add(Tags.Items.DUSTS_REDSTONE, Items.NAME_TAG)) {
            helper.assertTrue(taser.isValidRepairItem(tool, standIn), "a dust of the redstone tag does not repair the taser");
            helper.assertTrue(taser.isValidRepairItem(tool, new ItemStack(Items.REDSTONE)), "redstone no longer repairs the taser");
            helper.assertTrue(!taser.isValidRepairItem(tool, new ItemStack(Items.IRON_INGOT)), "iron repairs the taser");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBottleOfAnotherModTakesSiresBloodOnlyThroughTheTag(GameTestHelper helper) {
        ServerPlayer victim = TestPlayers.createDuelist(helper);
        ServerPlayer taker = TestPlayers.createDuelist(helper);
        taker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpeciesRegistries.SILVER_DAGGER.get()));
        taker.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.NAME_TAG, 2));
        helper.assertTrue(!SiresBlood.take(taker, victim), "an item no tag names was taken for an empty bottle");
        try (SilverTestTag tag = SilverTestTag.add(OurTags.EMPTY_BOTTLES, Items.NAME_TAG)) {
            helper.assertTrue(SiresBlood.take(taker, victim), "a bottle of the empty_bottles tag took no blood");
            helper.assertTrue(taker.getOffhandItem().getCount() == 1, "the bottle was not spent: " + taker.getOffhandItem());
        }
        taker.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(SiresBlood.take(taker, victim), "a glass bottle no longer takes blood");
        helper.succeed();
    }
}
