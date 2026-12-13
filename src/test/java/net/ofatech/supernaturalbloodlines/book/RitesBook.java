package net.ofatech.supernaturalbloodlines.book;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.ofatech.supernaturalbloodlines.core.rite.RiteAdvancements;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Writes this mod's chapter of Enchanted's book (a Modopedia book): one entry per rite file, built from the rite JSON (its circle) and the
 * {@code hub.rites.desc.<rite>.<n>} lang lines (what it does, who, the cost), so the book and the rite data cannot disagree.
 * Output is committed under {@link #BOOK}; {@code RitesBookTest} fails when the committed files are not what this makes.
 * Regenerate with {@code RITES_BOOK_WRITE=1 ./gradlew test --tests '*RitesBookTest'}.
 */
final class RitesBook {
    static final String NS = "supernaturalbloodlines";
    static final String BOOK = "src/main/resources/assets/supernaturalbloodlines/modopedia/books/art_of_witchcraft/en_us";
    static final String RITES = "src/main/resources/data/supernaturalbloodlines/enchanted/circle_magic/rite";
    /** The unlock advancements (generated with the book: {@code known/<rite>} and {@code sealed/<rite>}). */
    static final String ADV = "src/main/resources/data/supernaturalbloodlines/advancement/rites";
    /** What fits on one line of the book's entry list (its text is 100 pixels wide; the label is cut or wraps beyond this many characters). */
    static final int LABEL_CHARS = 36;
    static final String KIND = "supernaturalbloodlines.rites.kind.";
    static final String KIND_SHORT = "supernaturalbloodlines.rites.kind_short.";
    static final String LORE = "supernaturalbloodlines.rites.lore.";
    static final String LORE_SHORT = "supernaturalbloodlines.rites.lore_short.";
    static final String SEALED_TEXT = "supernaturalbloodlines.rites.sealed";
    static final String LANG = "src/main/resources/assets/supernaturalbloodlines/lang/en_us.json";
    static final String DESC = "supernaturalbloodlines.hub.rites.desc.";

    /** What fits on a Modopedia text page under its header (100 x 135 px of text): the longest a page's text may be. */
    static final int PAGE_CHARS = 230;

    static final String TOP = NS + "/rites";
    static final String INTRO = NS + "/intro";

    /** The chalks and shapes Enchanted has a circle picture for (circle_magic_shapes/&lt;shape&gt;_&lt;chalk&gt;.png). */
    static final List<String> SHAPES = List.of("small_circle", "medium_circle", "large_circle");
    static final Map<String, String> CHALKS = Map.of("ritual_chalk", "ritual chalk", "nether_chalk", "infernal chalk", "otherwhere_chalk", "otherwhere chalk");

    record Cat(String id, String title, String icon, String landing, List<String> rites) {
    }

    static final List<Cat> CATS = List.of(
            new Cat("vampires", "Vampires and Hunters", "minecraft:redstone",
                    "Rites of blood, and of the vampires who work them.",
                    List.of("immortality", "cleansing_blood", "augustine", "original_blood", "blood_offering", "rite_of_the_five", "rite_of_the_phoenix_sword", "rite_of_eight_lives")),
            new Cat("werewolves", "Werewolves", "minecraft:bone",
                    "Rites of the moon and of the wolf.",
                    List.of("rite_of_lineage_reveal", "rite_of_lineage_awaken", "rite_of_the_moon", "silver_moon", "hybrid_blood", "werewolf_brother", "alpha_trial", "rite_of_the_frequency", "rite_of_the_moonblood")),
            new Cat("witches", "Witchcraft", "minecraft:amethyst_shard",
                    "Rites a witch works, or that call witchcraft awake.",
                    List.of("ancestral_calling", "rite_of_kindred_magic", "rite_of_the_drained_vessel", "rite_of_the_old_blood", "rite_of_revelation", "doppelganger_blood", "rite_of_severance", "rite_of_cloaking", "rite_of_linking", "rite_of_the_valet_pike", "rite_of_the_ward", "rite_of_the_locator", "rite_of_the_locator_original_blood", "curse_insanity", "curse_susceptibility")),
            new Cat("covens", "Coven Rites", "minecraft:candle",
                    "Rites a circle of linked witches works together.",
                    List.of("fete_des_benedictions", "night_watch", "great_harvest", "coven_moon_ring", "coven_sun_ring")),
            new Cat("homes", "Homes", "minecraft:iron_door",
                    "Rites that keep an uninvited vampire out of a door.",
                    List.of("rite_of_the_door_ward")),
            new Cat("lines", "Lines of the Originals", "minecraft:white_dye",
                    "Rites that touch the line of an Original.",
                    List.of("rite_of_the_broken_line", "rite_of_the_imprisoned_original", "rite_of_the_cure")),
            new Cat("artifacts", "Wards and Tools", "minecraft:compass",
                    "Rites that make rings and tools.",
                    List.of("ward_of_daylight", "bind_forge_sun_ring", "bind_forge_sun_necklace", "bind_forge_sun_bracelet", "ward_of_the_moon", "bind_forge_moon_ring", "bind_forge_moon_necklace", "bind_forge_moon_bracelet", "ward_of_vervain", "bind_forge_vervain_ring", "bind_forge_vervain_necklace", "bind_forge_vervain_bracelet", "fuse_resurrection_stone", "ward_of_return", "bind_resurrection_ring", "vampire_compass", "hearing_device", "cursed_dagger")),
            new Cat("tensura", "Tensura", "minecraft:soul_sand",
                    "Rites that need Tensura.",
                    List.of("curse_magicule_drain", "curse_skill_seal", "magicule_offering", "purification", "purification_holy_water",
                            "rite_of_elemental_communion_fire", "rite_of_elemental_communion_water", "rite_of_elemental_communion_wind", "rite_of_elemental_communion_earth",
                            "rite_of_elemental_communion_light", "rite_of_elemental_communion_dark", "rite_of_the_hero_egg")),
            new Cat("forms", "Race Forms", "minecraft:slime_ball",
                    "Rites that open the human form of a Tensura race.",
                    List.of("rite_of_moon_bound", "rite_of_feast", "rite_of_cocoon", "rite_of_carved_body", "rite_of_flesh", "rite_of_shrink", "rite_of_shed_skin", "rite_of_second_shape")),
            new Cat("evolutions", "Evolution Rites", "minecraft:nether_star",
                    "Rites that open a road to a skill that already exists, and bring one to mastery.",
                    List.of("evolve_great_sage", "evolve_deus_sanguis", "evolve_great_mage", "evolve_king_of_curses", "evolve_butcher", "evolve_imitator",
                            "evolve_blood_sovereign", "evolve_raphael", "mastery_common", "mastery_extra", "mastery_unique", "mastery_ultimate")));

    /** The book entry's icon. Only {@code minecraft:} items: an icon from a mod that is not there would drop the whole entry. */
    static final Map<String, String> ICON = Map.ofEntries(
            Map.entry("alpha_trial", "minecraft:bone"), Map.entry("ancestral_calling", "minecraft:amethyst_shard"), Map.entry("augustine", "minecraft:golden_apple"),
            Map.entry("blood_offering", "minecraft:glass_bottle"), Map.entry("cleansing_blood", "minecraft:golden_apple"),
            Map.entry("curse_magicule_drain", "minecraft:soul_sand"), Map.entry("curse_skill_seal", "minecraft:soul_sand"), Map.entry("cursed_dagger", "minecraft:iron_sword"),
            Map.entry("doppelganger_blood", "minecraft:diamond"), Map.entry("hearing_device", "minecraft:note_block"),
            Map.entry("hybrid_blood", "minecraft:glass_bottle"), Map.entry("immortality", "minecraft:golden_apple"),
            Map.entry("magicule_offering", "minecraft:amethyst_shard"), Map.entry("original_blood", "minecraft:glass_bottle"),
            Map.entry("purification", "minecraft:gold_ingot"), Map.entry("purification_holy_water", "minecraft:gold_ingot"),
            Map.entry("rite_of_cloaking", "minecraft:phantom_membrane"), Map.entry("rite_of_lineage_awaken", "minecraft:bone"),
            Map.entry("rite_of_lineage_reveal", "minecraft:paper"), Map.entry("rite_of_linking", "minecraft:lead"),
            Map.entry("rite_of_kindred_magic", "minecraft:amethyst_shard"), Map.entry("rite_of_the_drained_vessel", "minecraft:fermented_spider_eye"),
            Map.entry("rite_of_the_moonblood", "minecraft:bone"), Map.entry("rite_of_the_old_blood", "minecraft:glass_bottle"), Map.entry("rite_of_revelation", "minecraft:spyglass"), Map.entry("rite_of_severance", "minecraft:shears"),
            Map.entry("rite_of_the_broken_line", "minecraft:chain"), Map.entry("rite_of_the_cure", "minecraft:enchanted_golden_apple"), Map.entry("rite_of_the_frequency", "minecraft:echo_shard"), Map.entry("rite_of_the_valet_pike", "minecraft:iron_sword"),
            Map.entry("rite_of_the_five", "minecraft:candle"), Map.entry("rite_of_the_phoenix_sword", "minecraft:iron_sword"), Map.entry("rite_of_eight_lives", "minecraft:totem_of_undying"), Map.entry("rite_of_the_imprisoned_original", "minecraft:iron_bars"),
            Map.entry("rite_of_the_moon", "minecraft:clock"), Map.entry("silver_moon", "minecraft:iron_ingot"),
            Map.entry("vampire_compass", "minecraft:compass"), Map.entry("ward_of_daylight", "minecraft:sunflower"),
            Map.entry("ward_of_return", "minecraft:totem_of_undying"), Map.entry("ward_of_the_moon", "minecraft:amethyst_shard"),
            Map.entry("bind_forge_sun_ring", "minecraft:glowstone"), Map.entry("bind_forge_moon_ring", "minecraft:amethyst_shard"), Map.entry("bind_resurrection_ring", "minecraft:diamond"),
            Map.entry("bind_forge_sun_necklace", "minecraft:chain"), Map.entry("bind_forge_sun_bracelet", "minecraft:lapis_lazuli"), Map.entry("bind_forge_moon_necklace", "minecraft:chain"),
            Map.entry("bind_forge_moon_bracelet", "minecraft:amethyst_shard"), Map.entry("ward_of_vervain", "minecraft:candle"), Map.entry("bind_forge_vervain_ring", "minecraft:iron_ingot"),
            Map.entry("bind_forge_vervain_necklace", "minecraft:chain"), Map.entry("bind_forge_vervain_bracelet", "minecraft:string"), Map.entry("fuse_resurrection_stone", "minecraft:netherite_ingot"),
            Map.entry("coven_moon_ring", "minecraft:amethyst_shard"), Map.entry("coven_sun_ring", "minecraft:sunflower"), Map.entry("fete_des_benedictions", "minecraft:honey_bottle"), Map.entry("night_watch", "minecraft:bell"), Map.entry("great_harvest", "minecraft:wheat"),
            Map.entry("rite_of_the_ward", "minecraft:shield"), Map.entry("rite_of_the_door_ward", "minecraft:iron_door"),
            Map.entry("rite_of_the_locator", "minecraft:compass"), Map.entry("rite_of_the_locator_original_blood", "minecraft:compass"), Map.entry("curse_insanity", "minecraft:fermented_spider_eye"), Map.entry("curse_susceptibility", "minecraft:soul_sand"),
            Map.entry("werewolf_brother", "minecraft:beef"), Map.entry("evolve_great_sage", "minecraft:ender_eye"), Map.entry("evolve_deus_sanguis", "minecraft:redstone_block"), Map.entry("evolve_blood_sovereign", "minecraft:nether_star"),
            Map.entry("evolve_raphael", "minecraft:nether_star"), Map.entry("evolve_great_mage", "minecraft:enchanted_book"),
            Map.entry("evolve_king_of_curses", "minecraft:wither_skeleton_skull"), Map.entry("evolve_butcher", "minecraft:beef"), Map.entry("evolve_imitator", "minecraft:echo_shard"),
            Map.entry("mastery_common", "minecraft:diamond_block"), Map.entry("mastery_extra", "minecraft:echo_shard"), Map.entry("mastery_unique", "minecraft:nether_star"),
            Map.entry("mastery_ultimate", "minecraft:dragon_breath"),
            Map.entry("rite_of_elemental_communion_fire", "minecraft:blaze_rod"), Map.entry("rite_of_elemental_communion_water", "minecraft:prismarine_crystals"),
            Map.entry("rite_of_elemental_communion_wind", "minecraft:feather"), Map.entry("rite_of_elemental_communion_earth", "minecraft:iron_block"),
            Map.entry("rite_of_elemental_communion_light", "minecraft:glowstone"), Map.entry("rite_of_elemental_communion_dark", "minecraft:obsidian"),
            Map.entry("rite_of_the_hero_egg", "minecraft:dragon_egg"),
            Map.entry("rite_of_moon_bound", "minecraft:bone"), Map.entry("rite_of_feast", "minecraft:cooked_porkchop"), Map.entry("rite_of_cocoon", "minecraft:string"),
            Map.entry("rite_of_carved_body", "minecraft:oak_sapling"), Map.entry("rite_of_flesh", "minecraft:rotten_flesh"), Map.entry("rite_of_shrink", "minecraft:chorus_fruit"),
            Map.entry("rite_of_shed_skin", "minecraft:slime_ball"), Map.entry("rite_of_second_shape", "minecraft:ender_pearl"));

    /** The items a rite makes: looking one up in the book opens the rite. */
    static final Map<String, String> MAKES = Map.of(
            "ward_of_daylight", NS + ":sun_ring", "ward_of_the_moon", NS + ":moon_ring", "ward_of_return", NS + ":resurrection_ring",
            "vampire_compass", NS + ":vampire_compass", "hearing_device", NS + ":hearing_device", "rite_of_the_cure", NS + ":the_cure",
            "blood_offering", NS + ":blood_stone", "magicule_offering", NS + ":condensed_magicule", "augustine", NS + ":augustine_syringe");

    /**
     * The width in pixels of a string in Minecraft's default font (the book draws its headers in it, centred in a 100 pixel line): most characters are 6
     * wide with their gap, the narrow ones less. "Rite of the Moon" is 81, as it measures on screen.
     */
    static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) {
            w += switch (c) {
                case ' ' -> 4;
                case '!', ',', '.', ':', ';', 'i', '|' -> 2;
                case '\'', 'l', '`' -> 3;
                case 'I', '[', ']', 't' -> 4;
                case '"', '(', ')', '*', '<', '>', 'f', 'k', '{', '}' -> 5;
                case '@', '~' -> 7;
                default -> 6;
            };
        }
        return w;
    }

    /** The widest header that stays inside the book's line (Modopedia's default line width is 100). */
    static final int HEADER_WIDTH = 98;

    /** A shorter header for the rites whose name does not fit; the entry's title (in the lists) is always the whole name. */
    static final Map<String, String> SHORT = Map.ofEntries(
            Map.entry("cursed_dagger", "Cursed Dagger"), Map.entry("rite_of_the_phoenix_sword", "Phoenix Sword"), Map.entry("purification_holy_water", "Holy Purification"), Map.entry("rite_of_the_imprisoned_original", "Imprisoned Original"),
            Map.entry("vampire_compass", "Vampire Compass"), Map.entry("doppelganger_blood", "Doppelg\u00e4nger"),
            Map.entry("hearing_device", "Hearing Device"), Map.entry("rite_of_lineage_awaken", "Lineage: Awaken"),
            Map.entry("rite_of_lineage_reveal", "Lineage: Reveal"), Map.entry("magicule_offering", "Magicule Offering"),
            Map.entry("ancestral_calling", "Ancestral Calling"), Map.entry("curse_magicule_drain", "Magicule Drain"),
            Map.entry("rite_of_the_broken_line", "The Broken Line"), Map.entry("cleansing_blood", "Cleansing Blood"),
            Map.entry("silver_moon", "The Silver Moon"), Map.entry("original_blood", "Vampire Blood"),
            Map.entry("blood_offering", "Blood Offering"), Map.entry("hybrid_blood", "Vampire Blood"),
            Map.entry("rite_of_the_frequency", "The Frequency"), Map.entry("rite_of_the_valet_pike", "The Valet Pike"),
            Map.entry("rite_of_kindred_magic", "Kindred Magic"), Map.entry("rite_of_the_drained_vessel", "Drained Vessel"), Map.entry("rite_of_the_moonblood", "The Moonblood"), Map.entry("rite_of_the_old_blood", "The Old Blood"),
            Map.entry("fete_des_benedictions", "The Fete"), Map.entry("rite_of_the_door_ward", "The Door Ward"), Map.entry("rite_of_the_locator_original_blood", "Blood Locator"), Map.entry("curse_insanity", "Insanity"), Map.entry("curse_susceptibility", "Susceptibility"),
            Map.entry("evolve_great_sage", "The Great Sage"), Map.entry("evolve_deus_sanguis", "Deus Sanguis"), Map.entry("evolve_blood_sovereign", "Blood Sovereign"), Map.entry("mastery_common", "Mastery: Common"),
            Map.entry("evolve_great_mage", "The Great Mage"), Map.entry("evolve_king_of_curses", "King of Curses"), Map.entry("evolve_butcher", "The Butcher"),
            Map.entry("evolve_imitator", "The Imitator"),
            Map.entry("bind_forge_vervain_ring", "Vervain Ring"), Map.entry("bind_forge_sun_necklace", "Sun Locket"), Map.entry("bind_forge_sun_bracelet", "Sun Bracelet"),
            Map.entry("bind_forge_moon_necklace", "Moon Locket"), Map.entry("bind_forge_moon_bracelet", "Moon Bracelet"), Map.entry("bind_forge_vervain_necklace", "Vervain Locket"),
            Map.entry("bind_forge_vervain_bracelet", "Vervain Bracelet"), Map.entry("fuse_resurrection_stone", "The Black Stone"),
            Map.entry("mastery_extra", "Mastery: Extra"), Map.entry("mastery_unique", "Mastery: Unique"), Map.entry("mastery_ultimate", "Mastery: Ultimate"),
            Map.entry("rite_of_elemental_communion_fire", "Communion: Ifrit"), Map.entry("rite_of_elemental_communion_water", "Communion: Undine"),
            Map.entry("rite_of_elemental_communion_wind", "Communion: Sylph"), Map.entry("rite_of_elemental_communion_earth", "Communion: Gnome"),
            Map.entry("rite_of_the_hero_egg", "The Hero Egg"), Map.entry("rite_of_carved_body", "The Carved Body"), Map.entry("rite_of_second_shape", "The Second Shape"), Map.entry("rite_of_moon_bound", "The Moon-Bound"), Map.entry("rite_of_shed_skin", "The Shed Skin"), Map.entry("rite_of_elemental_communion_light", "Communion: Light"), Map.entry("rite_of_elemental_communion_dark", "Communion: Dark"));

    static String header(String path, String name) {
        return width(name) <= HEADER_WIDTH ? name : SHORT.getOrDefault(path, name);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private RitesBook() {
    }

    /** The rite file names, without {@code .json}. */
    static List<String> rites(Path root) throws IOException {
        try (Stream<Path> files = Files.list(root.resolve(RITES))) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).sorted().toList();
        }
    }

    static JsonObject lang(Path root) throws IOException {
        return JsonParser.parseString(Files.readString(root.resolve(LANG))).getAsJsonObject();
    }

    static JsonObject rite(Path root, String path) throws IOException {
        return JsonParser.parseString(Files.readString(root.resolve(RITES).resolve(path + ".json"))).getAsJsonObject();
    }

    /** The {@code hub.rites.desc} lines of a rite, in order, until the first gap. */
    static List<String> desc(JsonObject lang, String path) {
        List<String> out = new ArrayList<>();
        for (int i = 1; lang.has(DESC + path + "." + i); i++) {
            out.add(lang.get(DESC + path + "." + i).getAsString());
        }
        return out;
    }

    /** "medium circle, infernal chalk" for each circle of the rite file, joined with "and". */
    static String circleLine(JsonObject rite) {
        List<String> circles = new ArrayList<>();
        for (var e : rite.getAsJsonObject("shapes").entrySet()) {
            String shape = e.getKey().substring(e.getKey().indexOf(':') + 1).replace('_', ' ');
            String chalk = e.getValue().getAsString().substring(e.getValue().getAsString().indexOf(':') + 1);
            circles.add(shape + ", " + CHALKS.getOrDefault(chalk, chalk));
        }
        return "Circle: " + String.join(" and ", circles) + ".";
    }

    /** The text pages of an entry: the parts joined with a blank line, a new page when the next part would not fit. */
    static List<String> textPages(String path, List<String> parts) {
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (String part : parts) {
            if (part.length() > PAGE_CHARS) {
                throw new IllegalStateException(path + ": a line of " + part.length() + " characters does not fit a book page (" + PAGE_CHARS + "): " + part);
            }
            if (page.length() > 0 && page.length() + 2 + part.length() > PAGE_CHARS) {
                pages.add(page.toString());
                page.setLength(0);
            }
            page.append(page.length() > 0 ? "\n\n" : "").append(part);
        }
        pages.add(page.toString());
        return pages;
    }

    private static JsonObject component(String template, String key, String value) {
        JsonObject c = new JsonObject();
        c.addProperty("template", template);
        c.addProperty(key, value);
        return c;
    }

    private static JsonObject page(JsonObject... components) {
        JsonArray list = new JsonArray();
        for (JsonObject c : components) {
            list.add(c);
        }
        JsonObject page = new JsonObject();
        page.add("components", list);
        return page;
    }

    private static JsonObject icon(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("count", 1);
        o.addProperty("id", id);
        return o;
    }

    static JsonObject entry(Path root, JsonObject lang, String path) throws IOException {
        String name = lang.get("rite." + NS + "." + path).getAsString();
        String header = header(path, name);
        String circle = circleLine(rite(root, path));
        List<String> text = desc(lang, path);
        // the circle line first; when the next line does not fit beside it the first page would be only that line, so it goes (the picture and the text say it)
        List<String> parts = new ArrayList<>();
        parts.add(circle);
        parts.addAll(text);
        List<String> texts = textPages(path, parts);
        if (texts.get(0).equals(circle)) {
            texts = textPages(path, text);
        }
        JsonObject entry = new JsonObject();
        entry.addProperty("title", name);
        entry.add("icon", icon(ICON.get(path)));
        JsonArray assigned = new JsonArray();
        RiteUnlockTable.Gate gate = RiteUnlockTable.GATED.get(path);
        // the study key opens an entry from an item without asking for its advancement: a gated rite must not be reachable that way
        if (MAKES.containsKey(path) && gate == null) {
            assigned.add(MAKES.get(path));
        }
        entry.add("assigned_items", assigned);
        if (gate != null) {
            entry.addProperty("advancement", RiteAdvancements.known(path));
        }
        JsonArray pages = new JsonArray();
        for (String page : texts) {
            JsonObject c = component("modopedia:page/headered_text", "text", page);
            c.addProperty("header", header);
            pages.add(page(c));
        }
        JsonObject rite = component(NS + ":page/rite", "rite", NS + ":" + path);
        rite.addProperty("header", header);
        pages.add(page(rite));
        entry.add("pages", pages);
        return entry;
    }

    /** The words of a list: "a, b or c". */
    static String orList(List<String> items) {
        if (items.size() <= 1) {
            return String.join("", items);
        }
        return String.join(", ", items.subList(0, items.size() - 1)) + " or " + items.get(items.size() - 1);
    }

    /** How a sealed rite is learned, in a sentence: by becoming its kind, by its lore, or either. Names no rite. */
    static String hint(JsonObject lang, String rite) {
        RiteUnlockTable.Gate gate = RiteUnlockTable.GATED.get(rite);
        List<String> kinds = gate.kinds().stream().sorted().map(k -> lang.get(KIND + k.name().toLowerCase()).getAsString()).toList();
        List<String> lore = gate.lore().stream().sorted().map(l -> lang.get(LORE + l).getAsString()).toList();
        String how = kinds.isEmpty() ? orList(lore) : lore.isEmpty() ? "becoming " + orList(kinds) : "becoming " + orList(kinds) + ", or by " + orList(lore);
        return "Unlocked by " + how + ".";
    }

    /** The label in the book's list: short, because the list line is one line. */
    static String label(JsonObject lang, String rite) {
        RiteUnlockTable.Gate gate = RiteUnlockTable.GATED.get(rite);
        List<String> parts = new ArrayList<>();
        List<String> kinds = gate.kinds().stream().sorted().map(k -> lang.get(KIND_SHORT + k.name().toLowerCase()).getAsString()).toList();
        // three kinds and a lore source do not fit one line: the lore, which is what a player can go and find, and the page says the rest.
        // Three kinds alone fit ("witch, siphoner or tribrid"), so they are named.
        if (kinds.size() > 2 && !gate.lore().isEmpty()) {
            kinds = List.of();
        } else if (kinds.size() > 3) {
            // four kinds (Deus Sanguis: a vampire, or the three witch types) are longer than the line: the page names them
            kinds = List.of(lang.get(KIND_SHORT + "several").getAsString());
        }
        parts.addAll(kinds);
        gate.lore().stream().sorted().forEach(l -> parts.add(lang.get(LORE_SHORT + l).getAsString()));
        return "??? \u00b7 " + orList(parts);
    }

    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    /**
     * The list labels of one category, no two alike: rites that are learned the same way (two of Esther's, the two curses) get a numeral in the order of
     * the list, so the lines of one list never read the same.
     */
    static Map<String, String> uniqueLabels(JsonObject lang, List<String> rites) {
        Map<String, Integer> total = new java.util.HashMap<>();
        for (String rite : rites) {
            if (RiteUnlockTable.isGated(rite)) {
                total.merge(label(lang, rite), 1, Integer::sum);
            }
        }
        Map<String, Integer> seen = new java.util.HashMap<>();
        Map<String, String> out = new java.util.LinkedHashMap<>();
        for (String rite : rites) {
            if (RiteUnlockTable.isGated(rite)) {
                String base = label(lang, rite);
                int n = seen.merge(base, 1, Integer::sum);
                String numbered = base + " (" + NUMERALS[n - 1] + ")";
                if (total.get(base) > 1 && numbered.length() > LABEL_CHARS) {
                    // the three witch kinds and a numeral do not fit one line (plan 19's four masteries): "witch types" is the short name of the three
                    numbered = base.replace("witch, siphoner or tribrid", "witch types") + " (" + NUMERALS[n - 1] + ")";
                }
                out.put(rite, total.get(base) > 1 ? numbered : base);
            }
        }
        return out;
    }

    /** The "???" entry that stands for a gated rite while it is sealed: how it is learned, and nothing of the rite (no name, circle or item). */
    static JsonObject sealedEntry(JsonObject lang, String path, String title) {
        JsonObject entry = new JsonObject();
        entry.addProperty("title", title);
        entry.add("icon", icon("minecraft:honeycomb"));
        entry.add("assigned_items", new JsonArray());
        entry.addProperty("advancement", RiteAdvancements.sealed(path));
        JsonObject text = component("modopedia:page/headered_text", "text", hint(lang, path) + "\n\n" + lang.get(SEALED_TEXT).getAsString());
        text.addProperty("header", "???");
        JsonArray pages = new JsonArray();
        pages.add(page(text));
        entry.add("pages", pages);
        return entry;
    }
    /**
     * The unlock advancements carry no load conditions: an advancement that is not loaded loses every player's progress on the next save. A rite that is
     * not loaded is kept out of view in code ({@code RiteUnlocks.present}).
     */
    static String advancementJson() {
        JsonObject criterion = new JsonObject();
        criterion.addProperty("trigger", "minecraft:impossible");
        JsonObject criteria = new JsonObject();
        criteria.add(RiteAdvancements.CRITERION, criterion);
        JsonObject adv = new JsonObject();
        adv.add("criteria", criteria);
        // without it the advancement has no requirement at all and can never be done (a datapack advancement does not build it from the criteria)
        JsonArray requirements = new JsonArray();
        JsonArray all = new JsonArray();
        all.add(RiteAdvancements.CRITERION);
        requirements.add(all);
        adv.add("requirements", requirements);
        return GSON.toJson(adv) + "\n";
    }

    private static JsonObject category(String title, String icon, String landing, List<String> children, List<String> entries, int sort, boolean front) {
        JsonObject c = new JsonObject();
        JsonArray kids = new JsonArray();
        children.forEach(kids::add);
        JsonArray ents = new JsonArray();
        entries.forEach(ents::add);
        c.add("children", kids);
        if (!front) {
            c.addProperty("display_on_front_page", false);
        }
        c.add("entries", ents);
        c.add("icon", icon(icon));
        c.addProperty("landing_text", landing);
        if (front) {
            c.addProperty("sort_num", sort);
        }
        c.addProperty("title", title);
        return c;
    }

    static JsonObject intro() {
        String link = "$(b)$(el:circle_magic/tutorial/performing_rites)Performing Rites$(/el)$(/b)";
        JsonObject entry = new JsonObject();
        entry.addProperty("title", "Supernatural Rites");
        entry.add("icon", icon("minecraft:ender_eye"));
        entry.add("assigned_items", new JsonArray());
        JsonArray pages = new JsonArray();
        JsonObject one = component("modopedia:page/headered_text", "text",
                "These rites come with Supernatural Bloodlines and work like all circle magic: draw the golden heart glyph and the circle, put the items in it and activate it.\n\nThe basics: " + link + ".");
        one.addProperty("header", "Supernatural Rites");
        pages.add(page(one));
        JsonObject two = component("modopedia:page/headered_text", "text",
                "Many of these rites act on whoever stands on the heart glyph in the centre. When nobody does, they act on whoever performs the rite.\n\nA rite a server has switched off shows a note in place of its circle.");
        two.addProperty("header", "On the Centre");
        pages.add(page(two));
        entry.add("pages", pages);
        return entry;
    }

    /** Every generated file, by path relative to the project root. */
    static Map<String, String> generate(Path root) throws IOException {
        JsonObject lang = lang(root);
        Map<String, String> out = new TreeMap<>();
        Map<String, String> titles = new java.util.HashMap<>();
        for (Cat cat : CATS) {
            titles.putAll(uniqueLabels(lang, cat.rites()));
        }
        List<String> all = rites(root);
        List<String> listed = new ArrayList<>();
        List<String> kids = new ArrayList<>();
        for (Cat cat : CATS) {
            String id = TOP + "/" + cat.id();
            kids.add(id);
            List<String> entries = new ArrayList<>();
            for (String path : cat.rites()) {
                // a gated rite is two entries side by side: the "???" one while it is sealed, its own once it is known (one of them shows)
                if (RiteUnlockTable.isGated(path)) {
                    entries.add(RiteAdvancements.sealedEntry(path));
                }
                entries.add(TOP + "/" + path);
                listed.add(path);
            }
            out.put(BOOK + "/categories/" + id + ".json", GSON.toJson(category(cat.title(), cat.icon(), cat.landing(), List.of(), entries, 0, false)) + "\n");
        }
        out.put(BOOK + "/categories/" + TOP + ".json", GSON.toJson(category("Supernatural Bloodlines", "minecraft:ender_eye",
                "The rites of Supernatural Bloodlines: vampires, werewolves, witches, the lines of the Originals and the things they make.\n\nThey are performed like any other circle magic.",
                kids, List.of(INTRO), 6, true)) + "\n");
        out.put(BOOK + "/entries/" + INTRO + ".json", GSON.toJson(intro()) + "\n");
        for (String path : all) {
            if (!listed.contains(path)) {
                throw new IllegalStateException(path + " is in no category of RitesBook.CATS");
            }
            out.put(BOOK + "/entries/" + TOP + "/" + path + ".json", GSON.toJson(entry(root, lang, path)) + "\n");
            if (RiteUnlockTable.isGated(path)) {
                out.put(BOOK + "/entries/" + RiteAdvancements.sealedEntry(path) + ".json", GSON.toJson(sealedEntry(lang, path, titles.get(path))) + "\n");
                out.put(ADV + "/known/" + path + ".json", advancementJson());
                out.put(ADV + "/sealed/" + path + ".json", advancementJson());
            }
        }
        return out;
    }

    static Map<String, String> onDisk(Path root) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        for (String dir : List.of(BOOK, ADV)) {
            Path base = root.resolve(dir);
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(base)) {
                for (Path p : files.filter(Files::isRegularFile).toList()) {
                    out.put(root.relativize(p).toString().replace('\\', '/'), Files.readString(p).replace("\r\n", "\n"));
                }
            }
        }
        return out;
    }
}
