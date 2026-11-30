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
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminNet;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminRows;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingEntry;

/**
 * Required-mods sweep, Task 4: what the player is offered when a part or a mod is missing, read from the live server lists. Run under the {@code -PkeepOnly} sets
 * (Task 5). The hub pages, launchers, key binds and the Admin page's drawing are client-only, so {@code VisibleGatingTest} reads their source instead.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class PartOffVisibilityGameTests {
    /**
     * Werewolves-only items the creative tabs list although their mod may be missing (today's offenders, frozen; fixing one means deleting its id here and its line in
     * {@code gating/visible-known.txt}, which {@code VisibleGatingTest} keeps equal to this set).
     */
    static final Set<String> KNOWN_TAB_ITEMS = Set.of();

    /** The bosses part's Werewolves items: registered whenever the part is on, listed in a tab only with Werewolves. */
    private static final Set<String> BOSS_WEREWOLF_ITEMS = Set.of("mantle_of_the_beast", "valet_pike");

    /** Items that exist for Werewolves only: the two registered behind {@code isLoaded("werewolves")}, the Wolfsbane family, the bosses' two, and the frozen ones above. */
    private static boolean werewolfOnly(String path) {
        return path.equals("moon_ring") || path.equals("silver_poppet") || path.contains("wolfsbane") || path.contains("wolf_lichen") || BOSS_WEREWOLF_ITEMS.contains(path)
                || KNOWN_TAB_ITEMS.contains(path);
    }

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

    /** No creative tab lists a Werewolves-only item of ours without Werewolves, except the frozen ones, which must still be listed (else delete them from the known set). */
    @GameTest(template = "empty")
    public static void creativeTabsListOnlyLoadedItems(GameTestHelper helper) {
        CreativeModeTabs.tryRebuildTabContents(helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess());
        Set<String> listed = new TreeSet<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            for (ItemStack stack : tab.getDisplayItems()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id.getNamespace().equals(SupernaturalBloodlines.MODID) && werewolfOnly(id.getPath())) {
                    listed.add(id.getPath());
                }
            }
        }
        if (!ModList.get().isLoaded("werewolves")) {
            for (String path : listed) {
                helper.assertTrue(KNOWN_TAB_ITEMS.contains(path), path + " is listed in a creative tab without Werewolves");
            }
            // a frozen item is listed only while its part is on; the ones frozen so far were the bosses part's
            if (EnabledParts.isEnabled("bosses")) {
                for (String path : KNOWN_TAB_ITEMS) {
                    helper.assertTrue(listed.contains(path), path + " is no longer listed without Werewolves: delete it from KNOWN_TAB_ITEMS and gating/visible-known.txt");
                }
            }
        } else if (EnabledParts.isEnabled("bosses")) {
            for (String path : BOSS_WEREWOLF_ITEMS) {
                helper.assertTrue(listed.contains(path), path + " is not listed with Werewolves and the bosses part on");
            }
        }
        helper.succeed();
    }

    /**
     * The mod each wheel provider reads ({@code ""}: ours). {@code WheelCatalogue.build} skips a provider that fails, so the installed list is what is checked.
     * The one table: {@code VisibleGatingTest} reads it too.
     */
    public static final java.util.Map<String, String> PROVIDER_MODS = java.util.Map.of("OursProvider", "", "FactionProvider", "vampirism", "TensuraProvider", "tensura");

    /** Every provider installed on the wheel reads a mod that is loaded (ours always); a provider this test does not know fails it. */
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
            String mod = PROVIDER_MODS.get(name);
            helper.assertTrue(mod != null, "the wheel provider " + name + " is not in PROVIDER_MODS: say which mod it reads");
            helper.assertTrue(mod.isEmpty() || ModList.get().isLoaded(mod), "the wheel provider " + name + " is installed but " + mod + " is not loaded");
        }
        helper.assertTrue(installed.stream().anyMatch(p -> p instanceof net.ofatech.supernaturalbloodlines.parts.hud.wheel.OursProvider), "our own provider is missing");
        helper.succeed();
    }
}
