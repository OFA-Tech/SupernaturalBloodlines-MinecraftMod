package net.ofatech.supernaturalbloodlines.gametest;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.parts.hud.net.WheelEntry;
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
    static final Set<String> KNOWN_TAB_ITEMS = Set.of("mantle_of_the_beast", "valet_pike");

    /** Items that exist for Werewolves only: the two registered behind {@code isLoaded("werewolves")}, the Wolfsbane family, and the two frozen ones above. */
    private static boolean werewolfOnly(String path) {
        return path.equals("moon_ring") || path.equals("silver_poppet") || path.contains("wolfsbane") || path.contains("wolf_lichen") || KNOWN_TAB_ITEMS.contains(path);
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
            for (String path : KNOWN_TAB_ITEMS) {
                helper.assertTrue(listed.contains(path), path + " is no longer listed without Werewolves: delete it from KNOWN_TAB_ITEMS and gating/visible-known.txt");
            }
        }
        helper.succeed();
    }

    /** The wheel offers a power only of a mod that is loaded (ours always). */
    @GameTest(template = "empty")
    public static void wheelOffersNoActionOfAMissingMod(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.create(helper);
        for (WheelEntry entry : WheelCatalogue.build(player)) {
            var source = entry.ref().source();
            boolean ours = source == net.ofatech.supernaturalbloodlines.core.wheel.PowerSource.BLOODLINE;
            helper.assertTrue(ours || ModList.get().isLoaded(source.modId()), "the wheel offers " + entry.ref() + " of " + source.modId() + ", which is not loaded");
        }
        helper.succeed();
    }
}
