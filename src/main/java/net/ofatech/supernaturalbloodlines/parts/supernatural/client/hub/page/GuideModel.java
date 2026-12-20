package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideChapters;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSearch;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections.Entry;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections.Section;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.NpcFaceTex;

/**
 * The Guide codex's client glue (design doc §5, §9): feeds the pure catalogue from the hub's context, the loaded mods, the parts and the found ids, and
 * says how each entry is titled, locked, counted, searched and drawn. Shared by the three Guide pages.
 */
final class GuideModel {
    static final String KEY = PageKit.HUB + "guide.";
    private static final String OURS = "supernaturalbloodlines:";
    /** The entries that end with the link to the Bloodline page, where the line and its Original are (design doc §5.3). */
    private static final Set<String> LINKED = Set.of("rule:white_oak", OURS + "mikael", OURS + "elijah", OURS + "kol", OURS + "rebekah", OURS + "finn", OURS + "klaus");
    /** Sections whose entries can be locked count "unlocked / shown" (§5.5). */
    private static final Set<String> COUNTED = Set.of("factions", "bestiary", "lore");
    /** A boss's default portrait ({@code textures/gui/boss/<name>.png}) where it is not the boss's own name. */
    private static final Map<String, String> PORTRAIT = Map.of("klaus", "klaus_human", "deucalion", "deucalion_human", "peter_hale", "peter_human",
            "beast_of_gevaudan", "beast_beast");
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private static List<GuideSearch.Doc> index = List.of();
    private static Integer indexKey;
    /** Bumped by a resource reload (the language), so the index is built again. */
    private static int lang;

    private GuideModel() {
    }

    static GuideSections.Inputs inputs(HubPage.Context c) {
        return new GuideSections.Inputs(c.creature(), c.magic(), c.werewolves(), c.enchanted(), c.loadout(), EnabledParts.isEnabled("bosses"),
                ModList.get().isLoaded("vampirism"), LoreView.books());
    }

    static List<Section> sections(HubPage.Context c) {
        return GuideSections.visible(inputs(c));
    }

    static void reload() {
        lang++;
        LoreView.reload();
    }

    static boolean unlocked(Entry e) {
        return switch (e.kind()) {
            case FACTION -> FactionGuideView.open(e.id());
            case BOOK -> FactionGuideView.found().contains(GuideSections.loreId(e.id()));
            default -> true;
        };
    }

    /** What a locked entry says it takes; null for an entry that cannot be locked. */
    static Component hint(Entry e) {
        return switch (e.kind()) {
            case FACTION -> Component.translatable(FactionGuide.hintKey(FactionGuide.chapter(e.id()).orElseThrow().unlock()));
            case BOOK -> Component.translatable(LoreBooks.KEY + ".intro"); // says how a book is found
            default -> null;
        };
    }

    static Component title(Entry e) {
        if (!unlocked(e)) {
            return Component.translatable(FactionGuide.OURS + "locked");
        }
        return switch (e.kind()) {
            case FACTION -> FactionGuideView.title(e.id());
            case BOSS -> Component.translatable("entity.supernaturalbloodlines." + name(e));
            case RULE -> Component.translatable(KEY + "rule." + name(e));
            case BOOK -> {
                LoreView.Entry b = LoreView.entry(GuideSections.loreId(e.id()));
                yield b == null ? Component.translatable(FactionGuide.OURS + "locked") : b.title();
            }
            default -> Component.translatable(GuideChapters.titleKey(e.id()));
        };
    }

    static Component sectionTitle(String id) {
        return Component.translatable(KEY + "section." + id);
    }

    /** The section a section id names among the shown ones, or null. */
    static Section section(List<Section> shown, String id) {
        return shown.stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }

    /** The shown entry with this id, or null (a stale bookmark or Continue reading id). */
    static Entry entry(List<Section> shown, String id) {
        return shown.stream().flatMap(s -> s.entries().stream()).filter(e -> e.id().equals(id)).findFirst().orElse(null);
    }

    /** A section's counter as drawn ("4 / 9", or "6" where nothing can be locked; B17). */
    static String counter(Section s) {
        return count(s, "count").getString();
    }

    /** The counter as narrated ("4 of 9"). */
    static Component counterNarration(Section s) {
        return count(s, "count.narrate");
    }

    private static Component count(Section s, String key) {
        String all = NumberText.grouped(s.entries().size());
        if (!COUNTED.contains(s.id())) {
            return Component.empty().append(all);
        }
        long open = s.entries().stream().filter(GuideModel::unlocked).count();
        return Component.translatable(KEY + key, NumberText.grouped(open), all);
    }

    /** The search index of the shown, unlocked entries; built again when the shown entries, the found ids or the language change (§9). */
    static List<GuideSearch.Doc> index(List<Section> shown) {
        List<Entry> all = shown.stream().flatMap(s -> s.entries().stream()).toList();
        List<String> found = FactionGuideView.found();
        int key = Objects.hash(all.stream().map(Entry::id).toList(), found.size(), found.hashCode(), lang);
        if (indexKey == null || key != indexKey) {
            Map<String, Entry> byId = all.stream().collect(Collectors.toMap(Entry::id, Function.identity(), (a, b) -> a));
            index = GuideSearch.index(all, id -> unlocked(byId.get(id)), e -> title(e).getString(), GuideModel::body);
            indexKey = key;
        }
        return index;
    }

    /** The text search reads in an unlocked entry: its body, the faction parts the player has opened, a book's author only (its pages can be long). */
    private static String body(Entry e) {
        return switch (e.kind()) {
            case FACTION -> {
                List<String> found = FactionGuideView.found();
                yield FactionGuide.chapter(e.id()).orElseThrow().parts().stream()
                        .filter(p -> p instanceof FactionGuide.Text tx && FactionGuide.unlocked(tx.unlock(), found) && FactionGuideView.present(tx))
                        .map(p -> FactionGuideView.modText((FactionGuide.Text) p).getString()).collect(Collectors.joining("\n"));
            }
            case BOSS, RULE -> paragraphs(e).stream().map(Component::getString).collect(Collectors.joining("\n"));
            case BOOK -> {
                LoreView.Entry b = LoreView.entry(GuideSections.loreId(e.id()));
                yield b == null || b.author() == null ? null : b.author().getString();
            }
            default -> Component.translatable(GuideChapters.bodyKey(e.id())).getString();
        };
    }

    private static String name(Entry e) {
        return e.id().substring(e.id().indexOf(':') + 1);
    }

    /** A boss's or a world rule's paragraphs, {@code p1} on while the key exists (step 1 shows every one). */
    static List<Component> paragraphs(Entry e) {
        String base = KEY + (e.kind() == GuideSections.Kind.BOSS ? "boss." : "rule.") + name(e) + ".p";
        List<Component> out = new ArrayList<>();
        for (int i = 1; Language.getInstance().has(base + i); i++) {
            out.add(Component.translatable(base + i));
        }
        return out;
    }

    /** The section's intro, and for the Bestiary the bosses' first paragraph (B16); {@code book} starts it with a drop cap. Returns the y under it. */
    static int intro(HubScreen.Frame f, Section s, int x, int y, int w, boolean book) {
        y = text(f, Component.translatable(s.introKey()), x, y, w, book) + 4;
        if (s.entries().stream().anyMatch(e -> e.kind() == GuideSections.Kind.BOSS)) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "boss.intro.p1"), x, y, w, f.theme().ink()) + 4;
        }
        return y;
    }

    /**
     * An entry's text (§8.2): the chapter body, the faction chapter, a boss's or rule's paragraphs, or the open Diaries book; a locked entry its "???" and
     * hint; then the Bloodline link where it has one. {@code book} is the Grimoire's look (drop cap, red link). Returns the y under it.
     */
    static int drawBody(HubScreen.Frame f, Entry e, int x, int y, int w, boolean book) {
        HubTheme t = f.theme();
        if (e.kind() == GuideSections.Kind.FACTION) {
            return FactionGuideView.draw(f, e.id(), x, y, w);
        }
        if (!unlocked(e)) {
            return PageKit.wrapped(f, hint(e), x, y, w, t.muted());
        }
        switch (e.kind()) {
            case BOOK -> {
                return LoreView.book(f, GuideSections.loreId(e.id()), x, y, w);
            }
            case BOSS, RULE -> {
                boolean first = book;
                for (Component p : paragraphs(e)) {
                    y = text(f, p, x, y, w, first) + 4;
                    first = false;
                }
            }
            default -> y = text(f, Component.translatable(GuideChapters.bodyKey(e.id())), x, y, w, book);
        }
        return LINKED.contains(e.id()) ? link(f, x, y, w, book) : y;
    }

    private static int text(HubScreen.Frame f, Component c, int x, int y, int w, boolean dropCap) {
        return dropCap ? BookKit.dropCap(f, c, x, y, w, f.theme().ink()) : PageKit.wrapped(f, c, x, y, w, f.theme().ink());
    }

    private static int link(HubScreen.Frame f, int x, int y, int w, boolean book) {
        Component label = Component.translatable(KEY + "bosses.link");
        Runnable open = () -> f.screen().setPage(HubPage.BLOODLINE);
        if (book) {
            // BookKit.link returns the link's width, not a y
            BookKit.link(f, "guide:link:bloodline", label, x, y + 6, List.of(Component.translatable("supernaturalbloodlines.hub.page.bloodline")), open);
            return BookGuidePage.afterLink(y);
        }
        Rect b = new Rect(x, y + 6, Math.min(w, PageWidgets.widthOf(f.font(), label)), PageWidgets.H);
        PageWidgets.button(f, "guide:link:bloodline", b, label, true, false, null, open);
        return b.bottom() + 2;
    }

    /** The entry's icon, a boss's portrait or else its section's item, in a {@code size} square; false when there is none to draw. */
    static boolean icon(HubScreen.Frame f, Section s, Entry e, int x, int y, int size) {
        if (e != null && e.kind() == GuideSections.Kind.BOSS) {
            String n = name(e);
            return NpcFaceTex.draw(f.g, PORTRAIT.getOrDefault(n, n), x, y, size);
        }
        ResourceLocation id = s.icon() == null ? null : ResourceLocation.tryParse(s.icon());
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return false;
        }
        var pose = f.g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(size / 16f, size / 16f, 1f);
        f.g.renderItem(STACKS.computeIfAbsent(s.icon(), i -> new ItemStack(BuiltInRegistries.ITEM.get(id))), 0, 0);
        pose.popPose();
        return true;
    }
}
