package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Diaries' half of the guide tracker: every 40 ticks (between the faction scans), and whenever a player uses an item, writes the lore books they hold
 * into {@link FactionGuideSaved}. Runs whatever mods are loaded; each mod's book is only read while that mod is.
 */
public final class LoreTracker {
    private LoreTracker() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 20) {
                scan(p);
            }
        });
        // reading a book counts at once, even one its mod uses up when read
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                String id = idOf(e.getItemStack());
                if (id != null) {
                    FactionGuideSaved.add(p, List.of(id));
                }
            }
        });
    }

    public static boolean scan(ServerPlayer p) {
        List<String> ids = new ArrayList<>();
        for (List<ItemStack> list : List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand)) {
            for (ItemStack s : list) {
                String id = idOf(s);
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return !ids.isEmpty() && FactionGuideSaved.add(p, ids);
    }

    /** The lore id of {@code s}; null for any other item, and for a lore item with no or unknown contents. */
    public static String idOf(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        if (s.is(Items.WRITTEN_BOOK)) {
            return writtenBook(s.get(DataComponents.WRITTEN_BOOK_CONTENT));
        }
        String item = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        if (item.equals("vampirism:vampire_book") && ModList.get().isLoaded("vampirism")) {
            return VampireBookStack.idOf(s);
        }
        if (item.equals("graveyard:diary_page")) {
            CustomData data = s.get(DataComponents.CUSTOM_DATA);
            String page = data == null ? "" : data.copyTag().getString("page");
            return LoreText.graveyardPages().contains(page) ? LoreBooks.id(LoreBooks.GRAVEYARD, page) : null;
        }
        return null;
    }

    private static String writtenBook(WrittenBookContent c) {
        if (c == null) {
            return null;
        }
        String twilight = ModList.get().isLoaded(LoreBooks.TWILIGHT) ? LoreBooks.twilight(c.title().raw(), c.author()) : null;
        if (twilight != null) {
            return twilight;
        }
        return !c.pages().isEmpty() && c.pages().get(0).raw().getContents() instanceof TranslatableContents t ? LoreBooks.ours(t.getKey()) : null;
    }
}
