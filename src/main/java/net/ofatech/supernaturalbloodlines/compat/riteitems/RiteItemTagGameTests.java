package net.ofatech.supernaturalbloodlines.compat.riteitems;

import java.util.ArrayList;
import java.util.List;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.init.EData;
import net.favouriteless.enchanted.common.recipes.SpinningRecipe;
import net.favouriteless.enchanted.common.recipes.recipe_inputs.ListInput;
import net.favouriteless.enchanted.common.util.ItemUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.werewolves.SilverPoppetEffect;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

/**
 * Owner rule (2026-12-07): a rite, spinning wheel or kettle slot that names one exact item takes any item of that item's shared tag ({@code rite_item_tags}). The
 * stand-in is a name tag that no tag names, so each check passes on the tag and not on the item. Registered by
 * {@link net.ofatech.supernaturalbloodlines.compat.CompatGameTests} when Enchanted is loaded; a rite of a part that is off in this set is simply not in the registry.
 */
@PrefixGameTestTemplate(false)
public final class RiteItemTagGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RiteItemTagGameTests() {
    }

    private static boolean takes(ItemStack have, ItemStack need) {
        return ItemUtils.isSameItemPartial(have, need);
    }

    private static TagKey<Item> tag(ResourceLocation id) {
        return TagKey.create(Registries.ITEM, id);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTableIsLoadedFromTheDataFiles(GameTestHelper helper) {
        RiteItemTable table = RiteItemTable.current();
        helper.assertTrue(table.size() >= 30, "the table holds " + table.size() + " items");
        helper.assertTrue(table.problems().isEmpty(), "the table has problems: " + table.problems());
        helper.assertTrue(!table.tagsOf(ResourceLocation.parse("minecraft:amethyst_shard")).isEmpty(), "amethyst has no entry");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyRiteSlotOfOursTakesAStandInOnlyThroughItsTag(GameTestHelper helper) {
        RiteItemTable table = RiteItemTable.current();
        ItemStack standIn = new ItemStack(Items.NAME_TAG);
        int checked = 0;
        List<String> exact = new ArrayList<>();
        for (var entry : helper.getLevel().registryAccess().registryOrThrow(EData.RITE_TYPES_REGISTRY).entrySet()) {
            if (!entry.getKey().location().getNamespace().equals(NS)) {
                continue;
            }
            RiteType type = entry.getValue();
            for (ItemStack need : type.getItems()) {
                List<ResourceLocation> tags = table.tagsOf(BuiltInRegistries.ITEM.getKey(need.getItem()));
                String where = entry.getKey().location().getPath() + " slot " + BuiltInRegistries.ITEM.getKey(need.getItem());
                if (tags.isEmpty()) {
                    exact.add(where);
                    helper.assertTrue(!takes(standIn, need), where + " has no tag but takes a stand-in");
                    continue;
                }
                helper.assertTrue(!takes(standIn, need), where + " takes an item no tag names");
                for (ResourceLocation tag : tags) {
                    try (SilverTestTag in = SilverTestTag.add(tag(tag), Items.NAME_TAG)) {
                        helper.assertTrue(takes(standIn, need), where + " does not take an item of " + tag);
                        helper.assertTrue(takes(new ItemStack(need.getItem()), need), where + " no longer takes its own item");
                    }
                }
                checked++;
            }
        }
        if (checked == 0 && !ModList.get().isLoaded("vampirism")) {
            // Enchanted alone loads only the curse rites, whose slots no tag names: nothing to check in this set
            helper.succeed();
            return;
        }
        helper.assertTrue(checked > 0, "no rite slot of ours has a tag in this set (exact only: " + exact + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSlotThatAsksForAComponentStaysExactAndTheTableIsOneWay(GameTestHelper helper) {
        ItemStack named = new ItemStack(Items.AMETHYST_SHARD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Heart of the Rite"));
        try (SilverTestTag in = SilverTestTag.add(tag(ResourceLocation.parse("c:gems/amethyst")), Items.NAME_TAG)) {
            helper.assertTrue(takes(new ItemStack(Items.NAME_TAG), new ItemStack(Items.AMETHYST_SHARD)), "control: a tag member does not take the plain shard's place");
            helper.assertTrue(!takes(new ItemStack(Items.NAME_TAG), named), "a requirement with a component took a tag member");
            helper.assertTrue(!takes(new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.NAME_TAG)), "the named item took the place of a tag member (the table is one way)");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSunPoppetTakesAGlowstoneDustOfTheTagOnTheSpinningWheel(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(NS, "spinning/sun_poppet"));
        if (recipe.isEmpty()) {
            helper.succeed(); // the curses part or Vampirism is off in this set
            return;
        }
        SpinningRecipe wheel = (SpinningRecipe) recipe.get().value();
        List<ItemStack> inputs = new ArrayList<>(wheel.getInputs());
        ItemStack main = inputs.get(0).copy();
        ItemStack paste = inputs.get(1).copy();
        helper.assertTrue(!wheel.matches(ListInput.of(main, paste, new ItemStack(Items.NAME_TAG)), helper.getLevel()), "an item no tag names spun a sun poppet");
        try (SilverTestTag in = SilverTestTag.add(tag(ResourceLocation.parse("c:dusts/glowstone")), Items.NAME_TAG)) {
            helper.assertTrue(wheel.matches(ListInput.of(main, paste, new ItemStack(Items.NAME_TAG)), helper.getLevel()), "a dust of the glowstone tag does not spin a sun poppet");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBloodAddonsBloodFillsTheTagsTheBottlesFill(GameTestHelper helper) {
        if (!net.neoforged.fml.loading.FMLEnvironment.production) {
            // a data pack of the mod itself: it is not read in the test harness, which reloads only the data of the run
            helper.succeed();
            return;
        }
        ItemStack curse = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create_vampirism:curse_of_vampire")));
        ItemStack blessing = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create_vampirism:holy_blessing")));
        // the Rite of Purification's slot (it names Vampirism's normal holy water bottle) through the rite_item_tags table
        RiteItemTable table = RiteItemTable.current();
        ResourceLocation normal = ResourceLocation.parse("vampirism:holy_water_bottle_normal");
        helper.assertTrue(table.accepts(normal, false, id -> curse.is(TagKey.create(Registries.ITEM, id))), "the Curse of Vampires is not holy water");
        helper.assertTrue(table.accepts(normal, false, id -> blessing.is(TagKey.create(Registries.ITEM, id))), "the Holy Blessing is not holy water");
        // drinking: Create Vampirism's curse is vampire blood, Vampirism's pure blood bottles stay so, a plain glass bottle stays out
        helper.assertTrue(curse.is(OurTags.VAMPIRE_BLOOD), "the Curse of Vampires is not in vampire_blood");
        helper.assertTrue(blessing.is(OurTags.HOLY_WATER), "the Holy Blessing is not in holy_water");
        helper.assertTrue(!new ItemStack(Items.GLASS_BOTTLE).is(OurTags.VAMPIRE_BLOOD), "an empty glass bottle is vampire blood");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSilverPoppetGuardsAgainstAnyAmmoOfTheSilverAmmoTag(GameTestHelper helper) {
        ServerPlayer attacker = TestPlayers.createDuelist(helper);
        ServerPlayer victim = TestPlayers.createDuelist(helper);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
        DamageSource blow = victim.damageSources().playerAttack(attacker);
        SilverPoppetEffect effect = new SilverPoppetEffect();
        helper.assertTrue(!effect.protectsAgainst(blow), "an item no tag names was taken for silver");
        try (SilverTestTag in = SilverTestTag.add(OurTags.SILVER_AMMO, Items.NAME_TAG)) {
            helper.assertTrue(effect.protectsAgainst(blow), "an item of the silver_ammo tag does not set the poppet off");
        }
        helper.succeed();
    }
}
