package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.DevShots;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideChapters;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.BestiarySaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuideSaved;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionLevels;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;

/**
 * The Vampirism and Werewolves chapters inside the hub's Guide, drawn with the hub's own text in every theme. The mods' text comes from their own keys; ours
 * (tips, labels) is marked. A part the player has not found yet is a greyed "???" line. Shows nothing without Vampirism.
 */
final class FactionGuideView {
    private static final String K = FactionGuide.OURS;
    /** Development only: with the dev shots on, {@code -Dsupernaturalbloodlines.devshots.found=<id>,<id>,...} stands in for the found ids (the Bestiary's mixed tiers). */
    private static final List<String> SEED = seed();

    private FactionGuideView() {
    }

    private static List<String> seed() {
        String seed = System.getProperty(DevShots.PROPERTY + ".found");
        return seed != null && System.getProperty(DevShots.PROPERTY) != null ? List.of(seed.split(",")) : null;
    }

    /** The ids the player has found (the server's sync), or the dev shots' {@link #SEED}; empty before the player exists. */
    static List<String> found() {
        if (SEED != null) {
            return SEED;
        }
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : FactionGuideSaved.found(p);
    }

    private static List<String> lastBestiary;
    private static java.util.Set<String> bestiarySet = java.util.Set.of();

    /**
     * The Bestiary ids the player has found ({@link BestiarySaved}, or the dev shots' {@link #SEED}), as a set: hundreds of tiles each look up two ids a frame.
     * Rebuilt only when the synced list is replaced.
     */
    static java.util.Set<String> bestiary() {
        List<String> now = SEED != null ? SEED : Minecraft.getInstance().player == null ? List.of() : BestiarySaved.found(Minecraft.getInstance().player);
        if (now != lastBestiary) {
            lastBestiary = now;
            bestiarySet = java.util.Set.copyOf(now);
        }
        return bestiarySet;
    }

    static boolean open(String id) {
        return FactionGuide.chapter(id).map(c -> FactionGuide.unlocked(c.unlock(), found())).orElse(true);
    }

    /** A chapter's name in the list and as its title: ours, the mod's, or "???" while locked. */
    static Component title(String id) {
        var c = FactionGuide.chapter(id);
        if (c.isEmpty()) {
            return Component.translatable(GuideChapters.titleKey(id));
        }
        return open(id) && Language.getInstance().has(c.get().title()) ? Component.translatable(c.get().title()) : Component.translatable(K + "locked");
    }

    /** Draws chapter {@code id}'s parts from {@code y}; returns the y under them. */
    static int draw(HubScreen.Frame f, String id, int x, int y, int w) {
        HubTheme t = f.theme();
        FactionGuide.Chapter c = FactionGuide.chapter(id).orElseThrow();
        List<String> found = found();
        y = PageKit.wrapped(f, Component.translatable(K + "from_mod", modName(c.mod())), x, y, w, t.muted()) + 2;
        if (!FactionGuide.unlocked(c.unlock(), found)) {
            return PageKit.wrapped(f, Component.translatable(FactionGuide.hintKey(c.unlock())), x, y, w, t.muted());
        }
        for (FactionGuide.Part p : c.parts()) {
            // a key or id the installed mod no longer has (renamed in an update) reads as "???", not as a raw key or "Air"
            if (!FactionGuide.unlocked(p.unlock(), found) || p instanceof FactionGuide.Text tx && !present(tx)) {
                y = PageKit.wrapped(f, Component.translatable(K + "locked"), x, y, w, t.muted()) + 4;
                continue;
            }
            y = switch (p) {
                case FactionGuide.Text tx -> PageKit.wrapped(f, modText(tx), x, y, w, t.ink());
                case FactionGuide.Tip tip -> tip(f, tip, x, y, w);
                case FactionGuide.Levels lv -> levels(f, lv.table(), found, x, y, w);
                case FactionGuide.Image im -> image(f, im, x, y, w);
            } + 4;
        }
        return y;
    }

    /** The mod's text in the player's language; its guide writes line breaks as a literal backslash-n that Guide-API splits on, so they are made real here. */
    static Component modText(FactionGuide.Text tx) {
        String resolved = Component.translatable(tx.key(), tx.args().stream().map(FactionGuideView::arg).toArray()).getString();
        return Component.literal(breaks(resolved));
    }

    /** Whether the loaded mods still have this text's key and every item or creature it names. */
    static boolean present(FactionGuide.Text tx) {
        return Language.getInstance().has(tx.key()) && tx.args().stream().allMatch(a -> switch (a) {
            case FactionGuide.ItemName i -> BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(i.id()));
            case FactionGuide.EntityName e -> BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(e.id()));
            case FactionGuide.KeyName k -> true;
        });
    }

    static String breaks(String s) {
        return s.replace("\\n", "\n");
    }

    static Component modName(String mod) {
        return Component.literal(ModList.get().getModContainerById(mod).map(m -> m.getModInfo().getDisplayName()).orElse(mod));
    }

    private static Object arg(FactionGuide.Arg a) {
        return switch (a) {
            case FactionGuide.ItemName i -> itemName(i.id());
            case FactionGuide.EntityName e -> BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(e.id())).getDescription();
            case FactionGuide.KeyName k -> key(k.mapping());
        };
    }

    private static Component key(String mapping) {
        for (KeyMapping m : Minecraft.getInstance().options.keyMappings) {
            if (m.getName().equals(mapping)) {
                return m.getTranslatedKeyMessage();
            }
        }
        return Component.translatable(mapping);
    }

    /** An item's name, or "???" for one the installed mod no longer has (never "Air"). */
    private static Component itemName(String id) {
        ResourceLocation rl = ResourceLocation.parse(id);
        return BuiltInRegistries.ITEM.containsKey(rl) ? BuiltInRegistries.ITEM.get(rl).getDescription() : Component.translatable(K + "locked");
    }

    private static int tip(HubScreen.Frame f, FactionGuide.Tip tip, int x, int y, int w) {
        Object[] args = tipArgs(tip.args());
        HubTheme t = f.theme();
        if (args == null) {
            return PageKit.wrapped(f, Component.translatable(K + "unknown_table"), x, y, w, t.muted());
        }
        if (f.whole(y, PageKit.LINE) && y >= f.clipTop()) {
            f.g.drawString(f.font(), Component.translatable(K + "tip_label"), x, y, t.accent(), false);
        }
        f.g.fill(x, y + PageKit.LINE, x + 1, y + PageKit.LINE + 1, t.accent());
        return PageKit.wrapped(f, Component.translatable(tip.key(), args), x + 4, y + PageKit.LINE, w - 4, t.ink());
    }

    /** The tip's arguments; null when a table it needs could not be read. */
    private static Object[] tipArgs(FactionGuide.TipArgs a) {
        if (a.table == null) {
            return new Object[0];
        }
        List<FactionLevels.Row> rows = FactionLevels.of(a.table);
        if (rows.isEmpty()) {
            return null;
        }
        List<Object> out = new java.util.ArrayList<>();
        out.add(NumberText.grouped(rows.get(rows.size() - 1).level()));
        for (String item : FactionLevels.tipItems(a)) {
            out.add(NumberText.grouped(FactionLevels.total(rows, item, null)));
            out.add(itemName(item));
        }
        for (String label : FactionLevels.tipLabels(a)) {
            out.add(NumberText.grouped(FactionLevels.total(rows, null, label)));
        }
        return out.toArray();
    }

    private static final int CELL = 18;

    private static int levels(HubScreen.Frame f, FactionGuide.Table table, List<String> found, int x, int y, int w) {
        HubTheme t = f.theme();
        y = PageKit.title(f, Component.translatable(K + "levels"), x, y, w, t.accent());
        t.drawRule(f.g, x, y + 1, w);
        y += 5;
        List<FactionLevels.Row> rows = FactionLevels.of(table);
        if (rows.isEmpty()) {
            return PageKit.wrapped(f, Component.translatable(K + "unknown_table"), x, y, w, t.muted());
        }
        int reached = FactionGuide.reached(found, table.faction);
        java.util.Set<String> legend = new java.util.LinkedHashSet<>();
        for (FactionLevels.Row r : rows) {
            boolean shown = FactionGuide.rowShown(r.level(), reached);
            boolean done = r.level() <= reached;
            Component head = Component.translatable(K + "level", NumberText.grouped(r.level()));
            if (done) {
                head = Component.translatable(K + "reached", head);
            }
            int color = !shown || done ? t.muted() : t.ink();
            if (f.whole(y, PageKit.LINE) && y >= f.clipTop()) {
                f.g.drawString(f.font(), head, x, y, shown && !done ? t.accent() : color, false);
            }
            int headW = f.font().width(head) + 8;
            if (!shown) {
                if (f.whole(y, PageKit.LINE) && y >= f.clipTop()) {
                    f.g.drawString(f.font(), Component.translatable(K + "locked"), x + headW, y, t.muted(), false);
                }
                y += PageKit.LINE + 2;
                continue;
            }
            // a heading wider than a third of the page ("Level 14 (reached)") puts its cells on the next line instead of under the text
            boolean below = headW > w / 3;
            int cx = below ? x + 8 : x + headW;
            int cy = below ? y + PageKit.LINE - 2 : y - 4;
            int left = cx;
            for (FactionLevels.Cell cell : r.cells()) {
                String count = NumberText.grouped(cell.count());
                Component label = cell.label() == null ? null : Component.translatable(cell.label());
                int cw = (cell.item() != null ? 17 : f.font().width(label) + 3) + f.font().width(count) + 6;
                if (cx + cw > x + w && cx > left) {
                    cx = left;
                    cy += CELL;
                }
                boolean draw = f.whole(cy, CELL) && cy >= f.clipTop();
                if (cell.item() != null) {
                    legend.add(cell.item());
                    if (draw) {
                        f.g.renderItem(stack(cell.item()), cx, cy);
                        f.g.drawString(f.font(), count, cx + 17, cy + 4, color, false);
                    }
                } else {
                    if (draw) {
                        f.g.drawString(f.font(), label, cx, cy + 4, t.muted(), false);
                        f.g.drawString(f.font(), count, cx + f.font().width(label) + 3, cy + 4, color, false);
                    }
                }
                cx += cw;
            }
            y = cy + CELL + 1;
        }
        return legend(f, legend, x, y, w);
    }

    /** Each item of the shown rows with its name, so a table of icons can be read without hovering. */
    private static int legend(HubScreen.Frame f, java.util.Set<String> items, int x, int y, int w) {
        if (items.isEmpty()) {
            return y;
        }
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(K + "legend"), x, y + 2, w, t.muted());
        for (String id : items) {
            if (f.whole(y, CELL) && y >= f.clipTop() && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) {
                f.g.renderItem(stack(id), x, y);
            }
            y = Math.max(y + CELL, PageKit.wrapped(f, itemName(id), x + 20, y + 4, w - 20, t.ink()));
        }
        return y;
    }

    private static final java.util.Map<String, ItemStack> STACKS = new java.util.HashMap<>();

    private static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, i -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(i))));
    }

    private static int image(HubScreen.Frame f, FactionGuide.Image im, int x, int y, int w) {
        int h = w * im.h() / im.w();
        if (f.visible(new Rect(x, y, w, h))) {
            f.g.blit(ResourceLocation.parse(im.texture()), x, y, w, h, 0, 0, im.w(), im.h(), im.w(), im.h());
        }
        y += h + 2;
        return im.caption() == null ? y : PageKit.wrapped(f, Component.translatable(im.caption()), x, y, w, f.theme().muted());
    }
}
