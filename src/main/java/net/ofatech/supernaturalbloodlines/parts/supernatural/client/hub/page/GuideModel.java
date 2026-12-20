package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClientConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.BestiaryCatalog;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;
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
    static final Set<String> LINKED = Set.of("rule:white_oak", OURS + "mikael", OURS + "elijah", OURS + "kol", OURS + "rebekah", OURS + "finn", OURS + "klaus");
    /** Sections whose entries can be locked count "unlocked / shown" (§5.5). */
    private static final Set<String> COUNTED = Set.of("factions", "bestiary", "lore");
    /** A boss's default portrait ({@code textures/gui/boss/<name>.png}) where it is not the boss's own name. */
    static final Map<String, String> PORTRAIT = Map.of("klaus", "klaus_human", "deucalion", "deucalion_human", "peter_hale", "peter_human",
            "beast_of_gevaudan", "beast_beast", "gevaudan_host", "beast_host", "gevaudan_spirit", "beast_spirit");
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private static List<GuideSearch.Doc> index = List.of();
    private static Integer indexKey;
    /** Bumped by a resource reload (the language), so the index is built again. */
    private static int lang;
    /** The Tensura look, where a Bestiary entry not yet seen is "Unidentified". */
    static boolean tensura(HubTheme t) {
        return "tensura".equals(t.kit());
    }

    /** {@link #tensura(HubTheme)} for the theme the hub draws with, read where no frame is at hand (titles, narration). */
    static boolean tensura() {
        return HubClientConfig.resolve(HubClientConfig.theme(), id -> HubHooks.theme(id).isPresent()) == HubClientConfig.ThemeId.TENSURA;
    }

    private GuideModel() {
    }

    static GuideSections.Inputs inputs(HubPage.Context c) {
        return new GuideSections.Inputs(c.creature(), c.magic(), c.werewolves(), c.enchanted(), c.loadout(), EnabledParts.isEnabled("bosses"),
                ModList.get().isLoaded("vampirism"), LoreView.books(), ModList.get()::isLoaded, EnabledParts::isEnabled, BestiaryCatalog.auto());
    }

    private static List<Section> sections = List.of();
    private static Integer sectionsKey;

    /** The shown sections; built again only when what decides them changes (the Bestiary alone can hold hundreds of entries, so not every frame). */
    static List<Section> sections(HubPage.Context c) {
        GuideSections.Inputs in = inputs(c);
        int parts = Bestiary.ENTRIES.stream().map(Bestiary.Entry::part).distinct().map(EnabledParts::isEnabled).toList().hashCode();
        int key = Objects.hash(in.creature(), in.magic(), in.werewolves(), in.enchanted(), in.loadout(), in.bosses(), in.books(), in.vampirism(),
                System.identityHashCode(in.others()), parts);
        if (sectionsKey == null || key != sectionsKey) {
            sections = GuideSections.visible(in);
            sectionsKey = key;
        }
        return sections;
    }

    /** Bumped with the language: what sorts by name sorts again. */
    static int lang() {
        return lang;
    }

    static void reload() {
        lang++;
        LoreView.reload();
    }

    static boolean unlocked(Entry e) {
        return switch (e.kind()) {
            case FACTION -> FactionGuideView.open(e.id());
            case BOSS, CREATURE -> tier(e) != Bestiary.Tier.UNKNOWN; // Seen or better (design doc 5.5)
            case BOOK -> FactionGuideView.found().contains(GuideSections.loreId(e.id()));
            default -> true;
        };
    }

    /** What a locked entry says it takes; null for an entry that cannot be locked. */
    static Component hint(Entry e) {
        return switch (e.kind()) {
            case FACTION -> Component.translatable(FactionGuide.hintKey(FactionGuide.chapter(e.id()).orElseThrow().unlock()));
            case BOOK -> Component.translatable(LoreBooks.KEY + ".intro"); // says how a book is found
            case BOSS, CREATURE -> beast(e) != null && !beast(e).curated()
                    ? Component.translatable(Bestiary.KEYS + "auto.hint", FactionGuideView.modName(FactionGuide.modOf(e.id())))
                    : Component.translatable(Bestiary.key(e.id(), "hint"));
            default -> null;
        };
    }

    static Component title(Entry e) {
        if (!unlocked(e)) {
            return Component.translatable(tensura() && beast(e) != null ? Bestiary.KEYS + "tensura.unknown" : FactionGuide.OURS + "locked");
        }
        return switch (e.kind()) {
            case FACTION -> FactionGuideView.title(e.id());
            // the entity type's own name; a group's is its first member's
            case BOSS, CREATURE -> typeName(beast(e).members().get(0));
            case RULE -> Component.translatable(KEY + "rule." + name(e));
            case BOOK -> {
                LoreView.Entry b = LoreView.entry(GuideSections.loreId(e.id()));
                yield b == null ? Component.translatable(FactionGuide.OURS + "locked") : b.title();
            }
            default -> Component.translatable(GuideChapters.titleKey(e.id()));
        };
    }

    /** An entity type's own name (its mod's lang file, so its pt_br too), by its registered description key. */
    static Component typeName(String typeId) {
        ResourceLocation id = ResourceLocation.tryParse(typeId);
        return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id) ? BuiltInRegistries.ENTITY_TYPE.get(id).getDescription()
                : Component.translatable("entity." + typeId.replace(':', '.'));
    }

    /** A bookmark's name even when its entry is not shown here (a mod or race gone); the id itself when nothing names it. */
    static Component markTitle(String id) {
        if (id.startsWith("book:")) {
            LoreView.Entry b = LoreView.entry(GuideSections.loreId(id));
            return b == null ? Component.literal(id) : b.title();
        }
        String key = GuideSections.RULES.contains(id) ? KEY + "rule." + id.substring(id.indexOf(':') + 1)
                : java.util.Optional.ofNullable(BestiaryCatalog.byId(id)).map(b -> "entity." + b.members().get(0).replace(':', '.'))
                        .orElseGet(() -> FactionGuide.chapter(id).map(FactionGuide.Chapter::title).orElse(GuideChapters.titleKey(id)));
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(id);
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

    /** Whether the section's entries can be locked, so it has a found / total progress. */
    static boolean counted(Section s) {
        return COUNTED.contains(s.id());
    }

    /** The share of the section's entries found, 0 to 1. */
    static float progress(Section s) {
        return s.entries().isEmpty() ? 0f : s.entries().stream().filter(GuideModel::unlocked).count() / (float) s.entries().size();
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
        int key = Objects.hash(all.stream().map(Entry::id).toList(), found.size(), found.hashCode(), FactionGuideView.bestiary().size(), lang);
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
            case BOSS, CREATURE, RULE -> paragraphs(e).stream().map(Component::getString).collect(Collectors.joining("\n"));
            case BOOK -> {
                LoreView.Entry b = LoreView.entry(GuideSections.loreId(e.id()));
                yield b == null || b.author() == null ? null : b.author().getString();
            }
            default -> Component.translatable(GuideChapters.bodyKey(e.id())).getString();
        };
    }

    /** The Bestiary entry of a Guide entry, or null for one that is not a creature. */
    static Bestiary.Entry beast(Entry e) {
        if (e.kind() != GuideSections.Kind.BOSS && e.kind() != GuideSections.Kind.CREATURE) {
            return null;
        }
        return BestiaryCatalog.byId(e.id());
    }

    /** The player's tier of a creature entry, from the found ids. */
    static Bestiary.Tier tier(Entry e) {
        Bestiary.Entry b = beast(e);
        return b == null ? Bestiary.Tier.UNKNOWN : Bestiary.tier(b, FactionGuideView.bestiary());
    }

    /** The tier's word ("Seen"). */
    static Component tierWord(Bestiary.Tier t) {
        return Component.translatable(Bestiary.KEYS + "tier." + t.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** What a creature's tile or row says to the narrator and in its tooltip: the name and tier, or "Unknown creature. Hint: …" (never "???"). */
    static List<Component> beastTip(Entry e) {
        Bestiary.Tier t = tier(e);
        if (t == Bestiary.Tier.UNKNOWN) {
            return List.of(Component.translatable(Bestiary.KEYS + "narrate.unknown", hint(e)));
        }
        return List.of(title(e), tierWord(t));
    }

    private static String name(Entry e) {
        return e.id().substring(e.id().indexOf(':') + 1);
    }

    /**
     * A world rule's paragraphs ({@code p1} on while the key exists), or the Bestiary paragraphs the player's tier shows (design doc 7.1): the Seen ones, and
     * the Defeated ones once complete; Vampirism's own text where the entry reuses it and the mod still has it, else ours if we have one.
     */
    static List<Component> paragraphs(Entry e) {
        Bestiary.Entry b = beast(e);
        if (b != null) {
            Bestiary.Tier t = tier(e);
            if (!b.curated()) {
                // another mod's creature has no lore of ours: say whose it is
                return t == Bestiary.Tier.UNKNOWN ? List.of() : List.of(Component.translatable(Bestiary.KEYS + "auto.from", FactionGuideView.modName(FactionGuide.modOf(b.id()))));
            }
            List<Component> out = new ArrayList<>(Bestiary.shown(b, t).stream().<Component>map(p -> Component.translatable(p.key())).toList());
            if (b.modText() != null && t != Bestiary.Tier.UNKNOWN) {
                FactionGuide.Text tx = new FactionGuide.Text(b.modText(),
                        Bestiary.modTextItems(b.modText()).stream().<FactionGuide.Arg>map(FactionGuide.ItemName::new).toList(), List.of());
                String own = Bestiary.key(b.id(), "p1");
                if (FactionGuideView.present(tx)) {
                    out.add(FactionGuideView.modText(tx));
                } else if (Language.getInstance().has(own)) {
                    out.add(Component.translatable(own));
                }
            }
            return out;
        }
        String base = KEY + "rule." + name(e) + ".p"; // a boss is a Bestiary entry, handled above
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
            // the bosses are under their mods now, so their second paragraph joins the first
            y = PageKit.wrapped(f, Component.translatable(KEY + "boss.intro.p2"), x, y, w, f.theme().muted()) + 4;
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
            if (tensura(t) && beast(e) != null) {
                y = PageKit.wrapped(f, Component.translatable(Bestiary.KEYS + "tensura.failed"), x, y, w, t.accent()) + 4;
            }
            return PageKit.wrapped(f, hint(e), x, y, w, t.muted());
        }
        switch (e.kind()) {
            case BOOK -> {
                return LoreView.book(f, GuideSections.loreId(e.id()), x, y, w);
            }
            case BOSS, CREATURE, RULE -> {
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

    /**
     * The entry's icon in a {@code size} square: a boss's portrait, a creature's spawn egg or a spawner (all darkened while Unknown), or else its section's item; false
     * when there is none to draw.
     */
    static boolean icon(HubScreen.Frame f, Section s, Entry e, int x, int y, int size) {
        if (e != null && beast(e) != null) {
            f.g.flush();
            if (tier(e) == Bestiary.Tier.UNKNOWN) {
                RenderSystem.setShaderColor(0.25f, 0.22f, 0.3f, 1f);
            }
            try {
                String n = name(e);
                // ours try a portrait first (the Gevaudan host and spirit have one but are not bosses), then the spawn egg
                boolean drawn = e.id().startsWith(OURS) && NpcFaceTex.draw(f.g, PORTRAIT.getOrDefault(n, n), x, y, size)
                        || e.kind() != GuideSections.Kind.BOSS && item(f, beast(e).members().get(0) + "_spawn_egg", x, y, size)
                        || item(f, "minecraft:spawner", x, y, size); // a type with neither (Vampirism's ghost has no egg): a cage, not an empty tile
                f.g.flush();
                return drawn;
            } finally {
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            }
        }
        return s.icon() != null && item(f, s.icon(), x, y, size);
    }

    /** Item {@code itemId} in a {@code size} square; false when no such item is registered. */
    private static boolean item(HubScreen.Frame f, String itemId, int x, int y, int size) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return false;
        }
        var pose = f.g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(size / 16f, size / 16f, 1f);
        f.g.renderItem(STACKS.computeIfAbsent(itemId, i -> new ItemStack(BuiltInRegistries.ITEM.get(id))), 0, 0);
        pose.popPose();
        return true;
    }
}
