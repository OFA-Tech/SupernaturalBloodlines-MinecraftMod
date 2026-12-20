package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import de.teamlapen.vampirism.api.VampirismDataComponents;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreText;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreTracker;

/** The Diaries against the real Vampirism: its book json read from the jar, and its book item found by the id in its component. Needs Vampirism. */
@PrefixGameTestTemplate(false)
public final class VampireLoreGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final List<String> IDS = List.of("hunterdiary1", "thevampire", "poem1", "report1", "report2", "piklach", "report3", "everything", "report4", "report5",
            "s_olace", "martha1", "volqonah", "vampirediary1", "missingperson1", "missingperson2");

    private VampireLoreGameTests() {}

    @SuppressWarnings("unchecked")
    private static ItemStack book(String id) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_book")));
        // the mod's own record, built through its codec from the same three fields, so the stack is what its loot function makes
        var type = VampirismDataComponents.VAMPIRE_BOOK.get();
        var json = new com.google.gson.JsonObject();
        json.addProperty("id", id);
        json.addProperty("author", "a");
        json.addProperty("title", "t");
        Object value = type.codecOrThrow().parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        s.set((net.minecraft.core.component.DataComponentType<Object>) (Object) type, value);
        return s;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSixteenBooksAreReadFromTheJar(GameTestHelper helper) {
        Map<String, LoreBooks.Book> books = LoreText.vampireBooks();
        helper.assertTrue(List.copyOf(books.keySet()).equals(IDS), "books: " + books.keySet());
        books.forEach((id, b) -> helper.assertTrue(!b.title().isBlank() && b.pages().stream().noneMatch(String::isBlank), "empty text in " + id));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHeldVampireBookIsFoundByItsId(GameTestHelper helper) {
        ServerPlayer p = LoreGameTests.cleanPlayer(helper);
        p.getInventory().add(book("report1"));
        p.getInventory().add(book("no_such_book"));
        p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_book")))); // no contents
        helper.assertTrue(LoreTracker.scan(p), "nothing written");
        List<String> lore = FactionGuideSaved.found(p).stream().filter(id -> LoreBooks.group(id) != null).toList();
        helper.assertTrue(lore.equals(List.of(LoreBooks.id(LoreBooks.VAMPIRISM, "report1"))), "found " + lore);
        helper.succeed();
    }
}
