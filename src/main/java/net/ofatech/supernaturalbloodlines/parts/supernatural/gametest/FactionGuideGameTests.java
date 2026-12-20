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
        // the offhand and armour slots count as held too
        p.getInventory().offhand.set(0, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("werewolves:cracked_bone"))));
        p.getInventory().armor.set(0, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_fang"))));
        helper.assertTrue(FactionGuideTracker.scan(p), "nothing new was written");
        List<String> found = FactionGuideSaved.found(p);
        for (String id : List.of(FactionGuide.faction(FactionGuide.WEREWOLF), FactionGuide.level(FactionGuide.WEREWOLF, 1), FactionGuide.level(FactionGuide.WEREWOLF, 3),
                FactionGuide.item("werewolves:liver"), FactionGuide.item("werewolves:cracked_bone"), FactionGuide.item("vampirism:vampire_fang"))) {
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

    @GameTest(template = "empty", templateNamespace = NS)
    public static void discoveryIsKeptOnDeathAndSynced(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer old = TestPlayers.createDuelist(helper);
        FactionGuideSaved.add(old, List.of(FactionGuide.item("werewolves:liver")));
        ServerPlayer respawned = TestPlayers.createDuelist(helper);
        respawned.copyAttachmentsFrom(old, true);
        helper.assertTrue(FactionGuideSaved.found(respawned).contains(FactionGuide.item("werewolves:liver")), "lost on death: " + FactionGuideSaved.found(respawned));
        java.lang.reflect.Field sync = net.neoforged.neoforge.attachment.AttachmentType.class.getDeclaredField("syncHandler");
        sync.setAccessible(true);
        var handler = (net.neoforged.neoforge.attachment.AttachmentSyncHandler<?>) sync.get(FactionGuideSaved.FOUND.get());
        helper.assertTrue(handler != null, "not synced: the client Guide would show nothing found");
        helper.assertTrue(handler.sendToPlayer(respawned, respawned), "not sent to its owner");
        helper.assertTrue(!handler.sendToPlayer(respawned, old), "sent to another player: they would see what this one has found");
        helper.succeed();
    }

    /** Every key, item and creature the chapters name, and every picture caption, exists in the loaded mods, so an update that renames one fails here, not on a player's page. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyModKeyAndIdTheChaptersNameExists(GameTestHelper helper) {
        net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            helper.assertTrue(lang.has(c.title()), "no key " + c.title());
            for (FactionGuide.Part p : c.parts()) {
                if (p instanceof FactionGuide.Text tx) {
                    helper.assertTrue(lang.has(tx.key()), "no key " + tx.key());
                    String text = lang.getOrDefault(tx.key());
                    int used = text.split("%(\\d+\\$)?s", -1).length - 1;
                    helper.assertTrue(used <= tx.args().size(), tx.key() + " takes " + used + " arguments, we give " + tx.args().size());
                    for (FactionGuide.Arg a : tx.args()) {
                        switch (a) {
                            case FactionGuide.ItemName i -> helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(i.id())), "no item " + i.id());
                            case FactionGuide.EntityName e -> helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(e.id())), "no creature " + e.id());
                            case FactionGuide.KeyName k -> helper.assertTrue(lang.has(k.mapping()), "no key binding name " + k.mapping());
                        }
                    }
                } else if (p instanceof FactionGuide.Image im && im.caption() != null) {
                    helper.assertTrue(lang.has(im.caption()), "no caption " + im.caption());
                }
            }
        }
        for (String id : FactionGuide.WATCHED_ITEMS) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)), "watched item unknown: " + id);
        }
        for (String id : FactionGuide.WATCHED_CREATURES) {
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(id)), "watched creature unknown: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyTotalsTipSumsSomething(GameTestHelper helper) {
        for (FactionGuide.TipArgs a : FactionGuide.TipArgs.values()) {
            if (a.table == null) {
                continue;
            }
            List<FactionLevels.Row> rows = FactionLevels.of(a.table);
            for (String item : FactionLevels.tipItems(a)) {
                helper.assertTrue(FactionLevels.total(rows, item, null) > 0, a + ": no " + item + " in its table");
            }
        }
        helper.assertTrue(FactionLevels.total(FactionLevels.of(FactionGuide.Table.VAMPIRE), null, FactionLevels.BLOOD) > 0, "no blood in the vampire table");
        helper.succeed();
    }
}
