package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks;

/**
 * The Guide codex's catalogue: its sections in order, the groups inside them and every entry with its visibility (design doc §5). Ids and keys only;
 * whether an entry is locked is the caller's business. Pure.
 */
public final class GuideSections {
    public enum Kind { TEXT, FACTION, BOSS, RULE, BOOK, CREATURE }

    /** @param group null for none */
    public record Entry(String id, String section, String group, Kind kind) {
    }

    /** @param icon an item id, drawn only if the item exists; null for {@code kind}, whose page draws the race's emblem */
    public record Section(String id, String titleKey, String introKey, String icon, List<Entry> entries) {
    }

    /**
     * @param books     lore group id to book ids (in {@link LoreBooks#id} form), only groups that have readable books, in group order
     * @param modLoaded whether a mod is loaded, and {@code partOn} whether a part (by config key) is on: the Bestiary's gates
     * @param others    the registry-made Bestiary entries of every other mod's creature ({@link Bestiary#auto})
     */
    public record Inputs(SupernaturalRace creature, Optional<SupernaturalRace> magic, boolean werewolves, boolean enchanted, boolean loadout, boolean bosses,
                         boolean vampirism, Map<String, List<String>> books, Predicate<String> modLoaded, Predicate<String> partOn, List<Bestiary.Entry> others) {
        public Inputs(SupernaturalRace creature, Optional<SupernaturalRace> magic, boolean werewolves, boolean enchanted, boolean loadout, boolean bosses,
                      boolean vampirism, Map<String, List<String>> books, Predicate<String> modLoaded, Predicate<String> partOn) {
            this(creature, magic, werewolves, enchanted, loadout, bosses, vampirism, books, modLoaded, partOn, List.of());
        }
    }

    public static final List<String> SECTIONS = List.of("start", "kind", "powers", "factions", "bestiary", "lore");
    public static final List<String> RULES = List.of("rule:cloaking", "rule:linking_spell", "rule:valet_pike", "rule:white_oak");
    private static final List<String> START = List.of("hub", "path", "out_cold", "moon", "loadout");
    private static final List<String> POWERS = List.of("skills", "quests", "rites", "bloodline", "pack", "trial");
    private static final String BOOK = "book:";
    private static final String LORE = "lore:";
    private static final String KEY = "supernaturalbloodlines.hub.guide.section.";

    private GuideSections() {
    }

    public static List<Section> visible(Inputs in) {
        List<String> chapters = GuideChapters.forRaces(in.creature(), in.magic(), in.werewolves(), in.enchanted(), in.loadout());
        List<Section> out = new ArrayList<>();
        for (String s : SECTIONS) {
            List<Entry> e = new ArrayList<>();
            switch (s) {
                case "start" -> START.stream().filter(chapters::contains).forEach(id -> e.add(new Entry(id, s, null, Kind.TEXT)));
                case "kind" -> chapters.stream().filter(id -> id.startsWith("race_")).forEach(id -> e.add(new Entry(id, s, null, Kind.TEXT)));
                case "powers" -> POWERS.stream().filter(chapters::contains).forEach(id -> e.add(new Entry(id, s, null, Kind.TEXT)));
                case "factions" -> FactionGuide.ids(in.vampirism(), in.werewolves())
                        .forEach(id -> e.add(new Entry(id, s, FactionGuide.chapter(id).orElseThrow().mod(), Kind.FACTION)));
                // D5: a gated creature is absent, not a silhouette; grouped by the creature's mod
                case "bestiary" -> beasts(in).forEach(b -> e.add(new Entry(b.id(), s, FactionGuide.modOf(b.id()), b.boss() ? Kind.BOSS : Kind.CREATURE)));
                default -> {
                    // the Diaries grouped by the mod that wrote them
                    in.books().forEach((group, books) -> books.forEach(b -> e.add(new Entry(bookEntry(b), s, group, Kind.BOOK))));
                    if (in.bosses()) {
                        RULES.forEach(r -> e.add(new Entry(r, s, "rules", Kind.RULE)));
                    }
                }
            }
            if (!e.isEmpty()) {
                out.add(new Section(s, KEY + s, KEY + s + ".intro", icon(s), List.copyOf(e)));
            }
        }
        return out;
    }

    /** The Bestiary shown: ours gated by part and mod, then every other mod's creature, in {@link Bestiary#ORDER}. */
    public static List<Bestiary.Entry> beasts(Inputs in) {
        List<Bestiary.Entry> out = new ArrayList<>(Bestiary.visible(in.modLoaded(), in.partOn()));
        out.addAll(in.others());
        out.sort(Bestiary.ORDER);
        return out;
    }

    public static List<String> visibleIds(Inputs in) {
        return visible(in).stream().flatMap(s -> s.entries().stream()).map(Entry::id).toList();
    }

    public static Optional<Entry> find(Inputs in, String id) {
        return visible(in).stream().flatMap(s -> s.entries().stream()).filter(e -> e.id().equals(id)).findFirst();
    }

    /** The section an old chapter id, a section id or an entry id belongs to; null when it is none of them. */
    public static String sectionOf(String legacyId) {
        if (SECTIONS.contains(legacyId)) {
            return legacyId;
        }
        if (legacyId.equals("bosses") || Bestiary.ENTRIES.stream().anyMatch(b -> b.id().equals(legacyId))) {
            return "bestiary";
        }
        if (legacyId.equals("diaries") || RULES.contains(legacyId) || legacyId.startsWith(BOOK)) {
            return "lore";
        }
        if (START.contains(legacyId)) {
            return "start";
        }
        if (POWERS.contains(legacyId)) {
            return "powers";
        }
        if (legacyId.startsWith("race_")) {
            return "kind";
        }
        return FactionGuide.chapter(legacyId).isPresent() ? "factions" : null;
    }

    /** {@code lore:<group>/<book>} becomes {@code book:<group>/<book>}: the found id minus its prefix, so it maps back one to one. */
    public static String bookEntry(String loreId) {
        return BOOK + loreId.substring(LORE.length());
    }

    /** The found id ({@link LoreBooks#id} form) of a book entry. */
    public static String loreId(String bookEntry) {
        return LORE + bookEntry.substring(BOOK.length());
    }

    private static String icon(String section) {
        return switch (section) {
            case "start" -> "minecraft:book";
            case "kind" -> "minecraft:player_head";
            case "powers" -> "minecraft:enchanted_book";
            case "factions" -> "vampirism:vampire_fang";
            case "bestiary" -> "minecraft:skeleton_skull";
            case "lore" -> "minecraft:writable_book";
            default -> null;
        };
    }
}
