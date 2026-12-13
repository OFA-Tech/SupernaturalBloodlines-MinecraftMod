package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverIngredients;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingMigration;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.MetalTable;

/** Task 1 foundation: metal component, new pieces, tags, slots and the one-time metal migration. */
@PrefixGameTestTemplate(false)
public final class JewelleryFoundationGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private JewelleryFoundationGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void metalTableReadsIngotTags(GameTestHelper helper) {
        helper.assertTrue(MetalTable.of(new ItemStack(Items.IRON_INGOT)).orElse(null) == Metal.IRON, "iron ingot not IRON");
        helper.assertTrue(MetalTable.of(new ItemStack(Items.GOLD_INGOT)).orElse(null) == Metal.GOLD, "gold ingot not GOLD");
        helper.assertTrue(MetalTable.of(new ItemStack(Items.NETHERITE_INGOT)).orElse(null) == Metal.NETHERITE, "netherite ingot not NETHERITE");
        helper.assertTrue(MetalTable.of(new ItemStack(Items.COPPER_INGOT)).isEmpty(), "copper ingot should be empty");
        try (SilverTestTag tag = SilverTestTag.add(SilverIngredients.INGOTS, Items.COPPER_INGOT)) {
            helper.assertTrue(MetalTable.of(new ItemStack(Items.COPPER_INGOT)).orElse(null) == Metal.SILVER, "copper under silver tag not SILVER");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void legacyRingWithoutMetalReadsDefault(GameTestHelper helper) {
        ItemStack sun = new ItemStack(ArtifactItems.SUN_RING.get());
        helper.assertTrue(ArtifactItems.metal(sun) == Metal.SILVER, "sun_ring without metal should default to SILVER");
        ItemStack res = new ItemStack(ArtifactItems.RESURRECTION_RING.get());
        helper.assertTrue(ArtifactItems.metal(res) == Metal.NETHERITE, "resurrection_ring without metal should default to NETHERITE");

        ServerPlayer p = TestPlayers.createMortal(helper);
        sun.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        p.getInventory().items.set(5, sun);
        helper.assertTrue(ArtifactItems.isBoundWorn(p, JewelleryTags.SUNLIGHT), "bound sun_ring in inventory should satisfy isBoundWorn(SUNLIGHT)");
        helper.succeed();
    }

    /** A saved stack whose metal this build does not know loads (it is not lost) and reads as its item's default metal. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnknownSavedMetalLoadsAsTheItemsDefault(GameTestHelper helper) {
        var ops = helper.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for (var item : java.util.List.of(ArtifactItems.SUN_RING.get(), ArtifactItems.RESURRECTION_RING.get())) {
            var json = ItemStack.CODEC.encodeStart(ops, new ItemStack(item)).getOrThrow().getAsJsonObject();
            var components = new com.google.gson.JsonObject();
            components.addProperty(SupernaturalBloodlines.MODID + ":metal", "copper");
            json.add("components", components);
            ItemStack loaded = ItemStack.CODEC.parse(ops, json).result().orElse(ItemStack.EMPTY);
            helper.assertTrue(loaded.is(item), "a stack with an unknown metal was lost: " + json);
            helper.assertTrue(ArtifactItems.metal(loaded) == Metal.defaultFor(item), item + " with an unknown metal reads " + ArtifactItems.metal(loaded));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void boundWornByTagFollowsTheBoundRule(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        UUID other = UUID.randomUUID();

        if (ArtifactItems.SUN_NECKLACE != null) {
            ItemStack unbound = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
            p.getInventory().items.set(5, unbound);
            helper.assertTrue(!ArtifactItems.isBoundWorn(p, JewelleryTags.SUNLIGHT), "unbound sun_necklace should not count");

            ItemStack foreign = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
            foreign.set(ArtifactItems.BOUND_TO.get(), other);
            p.getInventory().items.set(5, foreign);
            helper.assertTrue(!ArtifactItems.isBoundWorn(p, JewelleryTags.SUNLIGHT), "sun_necklace bound to other should not count");

            ItemStack own = new ItemStack(ArtifactItems.SUN_NECKLACE.get());
            own.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
            p.getInventory().items.set(5, own);
            helper.assertTrue(ArtifactItems.isBoundWorn(p, JewelleryTags.SUNLIGHT), "own sun_necklace should count");

            // a foreign necklace must not hide the player's own ring
            ItemStack ownRing = new ItemStack(ArtifactItems.SUN_RING.get());
            ownRing.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
            p.getInventory().items.set(6, ownRing);
            p.getInventory().items.set(5, foreign);
            helper.assertTrue(ArtifactItems.isBoundWorn(p, JewelleryTags.SUNLIGHT), "foreign necklace hid own ring");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void tagsHoldEveryForm(GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "sun_ring")).builtInRegistryHolder().is(JewelleryTags.SUNLIGHT), "sun_ring missing from SUNLIGHT");
        if (ArtifactItems.SUN_NECKLACE != null) {
            helper.assertTrue(ArtifactItems.SUN_NECKLACE.get().builtInRegistryHolder().is(JewelleryTags.SUNLIGHT), "sun_necklace missing from SUNLIGHT");
            helper.assertTrue(ArtifactItems.SUN_NECKLACE.get().builtInRegistryHolder().is(JewelleryTags.NECKLACES), "sun_necklace missing from NECKLACES");
        }
        if (ArtifactItems.SUN_BRACELET != null) {
            helper.assertTrue(ArtifactItems.SUN_BRACELET.get().builtInRegistryHolder().is(JewelleryTags.SUNLIGHT), "sun_bracelet missing from SUNLIGHT");
            helper.assertTrue(ArtifactItems.SUN_BRACELET.get().builtInRegistryHolder().is(JewelleryTags.BRACELETS), "sun_bracelet missing from BRACELETS");
        }
        if (ArtifactItems.VERVAIN_RING != null) {
            helper.assertTrue(ArtifactItems.VERVAIN_RING.get().builtInRegistryHolder().is(JewelleryTags.VERVAIN), "vervain_ring missing from VERVAIN");
            helper.assertTrue(ArtifactItems.VERVAIN_RING.get().builtInRegistryHolder().is(JewelleryTags.RINGS), "vervain_ring missing from RINGS");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void metalMigrationRunsOnce(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        ItemStack sun = new ItemStack(ArtifactItems.SUN_RING.get());
        sun.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        ItemStack res = new ItemStack(ArtifactItems.RESURRECTION_RING.get());
        res.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
        res.set(ArtifactItems.CHARGES.get(), 2);
        p.getInventory().items.set(5, sun);
        p.getInventory().items.set(6, res);

        int migrated = RingMigration.runMetal(p);
        helper.assertTrue(migrated == 2, "expected 2 rings migrated, got " + migrated);
        helper.assertTrue(ArtifactItems.metal(sun) == Metal.SILVER, "sun_ring should be SILVER after migration");
        helper.assertTrue(ArtifactItems.metal(res) == Metal.NETHERITE, "resurrection_ring should be NETHERITE after migration");
        helper.assertTrue(ArtifactItems.isBoundTo(sun, p.getUUID()), "migration must keep BOUND_TO");
        helper.assertTrue(res.getOrDefault(ArtifactItems.CHARGES.get(), 0) == 2, "migration must keep CHARGES");

        helper.assertTrue(RingMigration.runMetal(p) == 0, "metal migration ran twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void moonPiecesFollowWerewolves(GameTestHelper helper) {
        boolean loaded = ModList.get().isLoaded("werewolves");
        boolean hasNecklace = ArtifactItems.MOON_NECKLACE != null;
        boolean hasBracelet = ArtifactItems.MOON_BRACELET != null;
        helper.assertTrue(hasNecklace == loaded, "MOON_NECKLACE presence does not match werewolves loaded state");
        helper.assertTrue(hasBracelet == loaded, "MOON_BRACELET presence does not match werewolves loaded state");
        if (loaded) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "moon_necklace")), "moon_necklace not registered with werewolves");
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "moon_bracelet")), "moon_bracelet not registered with werewolves");
        } else {
            helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "moon_necklace")), "moon_necklace registered without werewolves");
            helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(NS, "moon_bracelet")), "moon_bracelet registered without werewolves");
        }
        helper.succeed();
    }
}