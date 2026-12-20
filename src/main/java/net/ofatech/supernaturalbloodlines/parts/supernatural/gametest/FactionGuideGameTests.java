package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideTracker;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionLevels;

/** The faction guides against the real Vampirism and Werewolves: the levelling tables read by reflection and the discovery the tracker writes. Needs both mods. */
@PrefixGameTestTemplate(false)
public final class FactionGuideGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FactionGuideGameTests() {}

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theWerewolfTableIsTheStoneAltars(GameTestHelper helper) {
        List<FactionLevels.Row> rows = FactionLevels.of(FactionGuide.Table.WEREWOLF);
        helper.assertTrue(rows.size() == 13, "werewolf rows: " + rows.size());
        FactionLevels.Row two = rows.get(0);
        FactionLevels.Row last = rows.get(rows.size() - 1);
        helper.assertTrue(two.level() == 2 && last.level() == 14, "levels " + two.level() + ".." + last.level());
        helper.assertTrue(two.cells().equals(List.of(new FactionLevels.Cell("werewolves:liver", 3, null), new FactionLevels.Cell("werewolves:cracked_bone", 2, null),
                new FactionLevels.Cell(null, 50, FactionLevels.CREATURES))), "level 2: " + two.cells());
        helper.assertTrue(last.cells().get(0).count() == 15 && last.cells().get(1).count() == 14 && last.cells().get(2).count() == 350, "level 14: " + last.cells());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theVampireAndHunterTablesAreRead(GameTestHelper helper) {
        List<FactionLevels.Row> v = FactionLevels.of(FactionGuide.Table.VAMPIRE);
        helper.assertTrue(!v.isEmpty() && v.get(0).level() == 2, "vampire rows: " + v);
        helper.assertTrue(v.stream().anyMatch(r -> r.level() == 4) && v.stream().anyMatch(r -> r.level() == 14), "vampire levels missing: " + v);
        for (FactionLevels.Row r : v) {
            for (FactionLevels.Cell c : r.cells()) {
                helper.assertTrue(c.item() == null || BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(c.item())), "unknown item " + c.item());
            }
        }
        List<FactionLevels.Row> h = FactionLevels.of(FactionGuide.Table.HUNTER);
        helper.assertTrue(!h.isEmpty() && h.get(0).level() == 2, "hunter rows: " + h);
        helper.assertTrue(h.stream().anyMatch(r -> r.level() >= 5 && r.cells().stream().anyMatch(c -> "minecraft:iron_ingot".equals(c.item()))), "no trainer row: " + h);
        for (FactionLevels.Row r : h) {
            for (FactionLevels.Cell c : r.cells()) {
                helper.assertTrue(c.item() == null || BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(c.item())), "unknown item " + c.item());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTrackerWritesFactionLevelsAndItems(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        helper.assertTrue(FactionGuideSaved.found(p).isEmpty(), "a new player has found something");
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 3), "could not make a werewolf");
        p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:liver"))));
        helper.assertTrue(FactionGuideTracker.scan(p), "nothing new was written");
        List<String> found = FactionGuideSaved.found(p);
        for (String id : List.of(FactionGuide.faction(FactionGuide.WEREWOLF), FactionGuide.level(FactionGuide.WEREWOLF, 1), FactionGuide.level(FactionGuide.WEREWOLF, 3),
                FactionGuide.item("werewolves:liver"))) {
            helper.assertTrue(found.contains(id), "missing " + id + " in " + found);
        }
        helper.assertTrue(!FactionGuideTracker.scan(p), "a second scan wrote again");
        // a cure keeps what was read
        VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(null, 0);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1), "could not make a hunter");
        FactionGuideTracker.scan(p);
        helper.assertTrue(FactionGuideSaved.found(p).containsAll(found) && FactionGuideSaved.found(p).contains(FactionGuide.faction(FactionGuide.HUNTER)), "lost ids: " + FactionGuideSaved.found(p));
        helper.succeed();
    }
}
