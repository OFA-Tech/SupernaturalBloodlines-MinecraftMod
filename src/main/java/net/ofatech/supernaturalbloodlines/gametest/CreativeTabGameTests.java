package net.ofatech.supernaturalbloodlines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.ItemMods;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.SbTabs;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/** Our four creative tabs against the live registries, in every mod set. */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class CreativeTabGameTests {
    /** Old saves only: they turn into Vampire Blood on touch, and no tab lists them. */
    private static final Set<String> LEGACY = Set.of("klaus_blood", "hybrid_blood");

    private CreativeTabGameTests() {
    }

    private static void rebuild(GameTestHelper helper) {
        CreativeModeTabs.tryRebuildTabContents(helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess());
    }

    private static boolean isOurs(CreativeModeTab tab) {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).filter(SbTabs.ALL::contains).isPresent();
    }

    private static boolean lists(CreativeModeTab tab, Item item) {
        return tab.getDisplayItems().stream().anyMatch(s -> s.is(item));
    }

    /** Whether the tabs should list the item here: a mod it exists for is loaded, and the part that lists the Spirit Contracts is on. */
    private static boolean shouldBeListed(String path) {
        boolean modThere = ItemMods.modOf(path).map(m -> ModList.get().isLoaded(m)).orElse(true);
        boolean isContract = SpiritSaved.all().stream().anyMatch(s -> SpiritSaved.contract(s).getId().getPath().equals(path));
        return modThere && (!isContract || EnabledParts.isEnabled(Part.ENCHANTED_TENSURA.configKey()));
    }

    /** Every item of ours but the two legacy ones is in exactly one of our tabs (none when its mod or part is off) and in no other tab (the search tab aside). */
    @GameTest(template = "empty")
    public static void everyItemIsInOneOfOurTabsAndNoOther(GameTestHelper helper) {
        rebuild(helper);
        List<String> wrong = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals(SupernaturalBloodlines.MODID) || LEGACY.contains(id.getPath())) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            List<String> ours = new ArrayList<>();
            List<String> others = new ArrayList<>();
            for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                // the search tab repeats every other tab's items, so it says nothing about where an item was put
                if (tab.getType() == CreativeModeTab.Type.CATEGORY && lists(tab, item)) {
                    (isOurs(tab) ? ours : others).add(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).toString());
                }
            }
            int want = shouldBeListed(id.getPath()) ? 1 : 0;
            if (ours.size() != want || !others.isEmpty()) {
                wrong.add(id.getPath() + " (ours " + ours + ", others " + others + ", want " + want + ")");
            }
        }
        helper.assertTrue(wrong.isEmpty(), "items in the wrong tabs: " + wrong);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theLegacyBloodsAreInNoTab(GameTestHelper helper) {
        rebuild(helper);
        for (String path : LEGACY) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path)).ifPresent(item -> {
                for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                    helper.assertTrue(!lists(tab, item), path + " is listed in " + BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
                }
            });
        }
        helper.succeed();
    }

    /** All four tabs are registered whatever parts are on; one with no item is not offered. */
    @GameTest(template = "empty")
    public static void theFourTabsExistAndAnEmptyOneIsHidden(GameTestHelper helper) {
        rebuild(helper);
        for (var key : SbTabs.ALL) {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(key);
            helper.assertTrue(tab != null, key.location() + " is not registered");
            helper.assertTrue(tab.shouldDisplay() == !tab.getDisplayItems().isEmpty(), key.location() + " is shown or hidden against its items");
            helper.assertTrue(CreativeModeTabs.tabs().contains(tab) == !tab.getDisplayItems().isEmpty(), key.location() + " is offered although it is empty");
        }
        helper.succeed();
    }

    /** The tab takes its own icon item, else the first item it lists, else a safe item. */
    @GameTest(template = "empty")
    public static void aTabsIconFallsBackWhenItsItemIsAbsent(GameTestHelper helper) {
        rebuild(helper);
        for (var key : SbTabs.ALL) {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(key);
            ItemStack absent = SbTabs.icon(key, "no_such_item");
            ItemStack first = tab.getDisplayItems().stream().findFirst().orElse(null);
            if (first == null) {
                helper.assertTrue(!absent.isEmpty(), key.location() + ": an empty tab has no icon");
            } else {
                helper.assertTrue(ItemStack.isSameItemSameComponents(absent, first), key.location() + ": the icon is not the first item of the tab");
            }
        }
        ItemStack stake = SbTabs.icon(SbTabs.WEAPONS, "white_oak_stake");
        boolean stakeThere = BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "white_oak_stake"));
        helper.assertTrue(!stakeThere || stake.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "white_oak_stake"))),
                "the Weapons tab does not take the White Oak Stake as its icon");
        helper.succeed();
    }
}
