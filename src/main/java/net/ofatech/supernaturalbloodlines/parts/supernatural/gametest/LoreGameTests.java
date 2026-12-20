package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreTracker;

/** The Diaries' discovery with whatever mods are loaded: our own book from its real loot table, and the other mods' books ignored while their mod is away. */
@PrefixGameTestTemplate(false)
public final class LoreGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private LoreGameTests() {}

    static ServerPlayer cleanPlayer(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        p.getInventory().clearContent(); // a new player may be handed Guide-API's book
        return p;
    }

    private static ItemStack written(String title, Component firstPage) {
        ItemStack s = new ItemStack(Items.WRITTEN_BOOK);
        s.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), "x", 0, List.of(Filterable.passThrough(firstPage)), true));
        return s;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHaleFireFromItsChestIsFoundWhenHeld(GameTestHelper helper) {
        ServerPlayer p = cleanPlayer(helper);
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(NS, "chests/hale_house")));
        ItemStack book = table.getRandomItems(new LootParams.Builder(helper.getLevel()).create(LootContextParamSets.EMPTY)).stream().filter(s -> s.is(Items.WRITTEN_BOOK)).findFirst().orElseThrow();
        String id = LoreBooks.id(LoreBooks.OURS, "hale_fire");
        helper.assertTrue(id.equals(LoreTracker.idOf(book)), "the chest's book is not the Hale Fire: " + LoreTracker.idOf(book));
        p.getInventory().offhand.set(0, book);
        helper.assertTrue(LoreTracker.scan(p) && FactionGuideSaved.found(p).contains(id), "not written: " + FactionGuideSaved.found(p));
        helper.assertTrue(!LoreTracker.scan(p), "a second scan wrote again");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void readingABookCountsAtOnce(GameTestHelper helper) {
        ServerPlayer p = cleanPlayer(helper);
        ItemStack book = written("The Hale Fire", Component.translatable(LoreBooks.ourKey("hale_fire", "page1")));
        p.setItemInHand(InteractionHand.MAIN_HAND, book);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND));
        helper.assertTrue(FactionGuideSaved.found(p).contains(LoreBooks.id(LoreBooks.OURS, "hale_fire")), "reading did not count: " + FactionGuideSaved.found(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void booksWithoutKnownContentsAreIgnored(GameTestHelper helper) {
        ServerPlayer p = cleanPlayer(helper);
        p.getInventory().add(written("Notes", Component.literal("x")));
        p.getInventory().add(written("Notes", Component.translatable(LoreBooks.ourKey("hale_fire", "page2"))));
        p.getInventory().add(new ItemStack(Items.WRITTEN_BOOK)); // no contents at all
        p.getInventory().add(new ItemStack(Items.WRITABLE_BOOK));
        boolean twilight = net.neoforged.fml.ModList.get().isLoaded(LoreBooks.TWILIGHT);
        p.getInventory().add(written("twilightforest.book.lichtower", Component.literal("x")));
        helper.assertTrue(LoreTracker.scan(p) == twilight, "wrote " + FactionGuideSaved.found(p));
        helper.assertTrue(FactionGuideSaved.found(p).stream().noneMatch(id -> LoreBooks.group(id) != null && !LoreBooks.TWILIGHT.equals(LoreBooks.group(id))), "found " + FactionGuideSaved.found(p));
        helper.succeed();
    }
}
