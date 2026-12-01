package net.ofatech.supernaturalbloodlines.gametest;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.ItemMods;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.wheel.ProviderMods;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.OursProvider;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminNet;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminRows;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingEntry;

/**
 * What the player is offered when a part or a mod is missing, read from the live server lists. Run under the {@code -PkeepOnly} sets.
 * The hub pages, launchers, key binds and the Admin page's drawing are client-only, so {@code VisibleGatingTest} reads their source instead.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class PartOffVisibilityGameTests {
    private PartOffVisibilityGameTests() {
    }

    /** A part that is off has no Admin row: {@code AdminRows.of} drops the rows whose config is not loaded. Pins what the Admin page already does. */
    @GameTest(template = "empty")
    public static void adminHidesSectionsOfOffParts(GameTestHelper helper) {
        var rows = AdminNet.snapshot(Optional.empty()).rows();
        for (Part part : Part.values()) {
            if (EnabledParts.isEnabled(part.configKey())) {
                continue;
            }
            for (AdminRows.Row row : rows) {
                String section = AdminEntries.find(row.id()).map(SettingEntry::section).orElse("");
                boolean ofPart = section.equals(part.configKey()) || part == Part.SPECIES && section.equals("groups");
                helper.assertTrue(!ofPart, "the part " + part.configKey() + " is off but the Admin page is offered " + row.id());
            }
        }
        helper.succeed();
    }

    /**
     * For every mod of {@code ItemMods}: no creative tab lists an item of ours that exists for it without it, and with it every named one
     * ({@code ItemMods.BY_PATH}) that is registered is listed.
     */
    @GameTest(template = "empty")
    public static void creativeTabsListOnlyLoadedItems(GameTestHelper helper) {
        CreativeModeTabs.tryRebuildTabContents(helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess());
        Set<String> listed = new TreeSet<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            for (ItemStack stack : tab.getDisplayItems()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id.getNamespace().equals(SupernaturalBloodlines.MODID)) {
                    ItemMods.modOf(id.getPath()).filter(m -> !ModList.get().isLoaded(m))
                            .ifPresent(m -> helper.assertTrue(false, id.getPath() + " is listed in a creative tab without " + m));
                    listed.add(id.getPath());
                }
            }
        }
        for (var e : ItemMods.BY_PATH.entrySet()) {
            boolean registered = BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, e.getKey()));
            helper.assertTrue(!registered || !ModList.get().isLoaded(e.getValue()) || listed.contains(e.getKey()), e.getKey() + " is registered but not listed with " + e.getValue());
        }
        helper.succeed();
    }

    /** Every provider installed on the wheel reads a mod that is loaded (ours always; {@code ProviderMods}); a provider this test does not know fails it. {@code WheelCatalogue.build} skips a provider that fails, so the installed list is what is checked. */
    @GameTest(template = "empty")
    public static void wheelOffersNoActionOfAMissingMod(GameTestHelper helper) {
        var installed = WheelCatalogue.installed();
        if (!EnabledParts.isEnabled("hud")) {
            helper.assertTrue(installed.isEmpty(), "the hud part is off but a wheel provider is installed");
            helper.succeed();
            return;
        }
        helper.assertTrue(!installed.isEmpty(), "the hud part is on but no wheel provider is installed: the test reads the wrong list");
        for (var provider : installed) {
            String name = provider.getClass().getSimpleName();
            String mod = ProviderMods.BY_PROVIDER.get(name);
            helper.assertTrue(mod != null, "the wheel provider " + name + " is not in ProviderMods: say which mod it reads");
            helper.assertTrue(mod.isEmpty() || ModList.get().isLoaded(mod), "the wheel provider " + name + " is installed but " + mod + " is not loaded");
        }
        helper.assertTrue(installed.stream().anyMatch(p -> p instanceof OursProvider), "our own provider is missing");
        helper.succeed();
    }
}
