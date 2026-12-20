package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The Vampirism and Werewolves chapters of the hub's Guide: the mods' own guide keys (so the text follows the player's language), the levelling tables and our
 * tips, each with the discovery ids that unlock it (any of them; none: always open). Pure data; facts and sources in docs/compat/faction-guides-audit.md.
 */
public final class FactionGuide {
    public static final String VAMPIRE = "vampirism:vampire";
    public static final String HUNTER = "vampirism:hunter";
    public static final String WEREWOLF = "werewolves:werewolf";
    private static final String V = "guide.vampirism.";
    private static final String W = "guide.werewolves.werewolf.";
    /** Our own keys (tips and labels). */
    public static final String OURS = "supernaturalbloodlines.hub.guide.faction.";

    /** The three levelling tables, and the faction each belongs to. */
    public enum Table {
        VAMPIRE(FactionGuide.VAMPIRE), HUNTER(FactionGuide.HUNTER), WEREWOLF(FactionGuide.WEREWOLF);

        public final String faction;

        Table(String faction) {
            this.faction = faction;
        }
    }

    /** What a tip's arguments are worked out from (totals over a levelling table), or nothing. */
    public enum TipArgs {
        NONE(null), VAMPIRE_TOTALS(Table.VAMPIRE), HUNTER_TOTALS(Table.HUNTER), WEREWOLF_TOTALS(Table.WEREWOLF);

        /** Null for {@link #NONE}. */
        public final Table table;

        TipArgs(Table table) {
            this.table = table;
        }
    }

    public sealed interface Arg permits ItemName, EntityName, KeyName {
    }

    public record ItemName(String id) implements Arg {
    }

    public record EntityName(String id) implements Arg {
    }

    /** A key binding's name, as the player bound it. */
    public record KeyName(String mapping) implements Arg {
    }

    public sealed interface Part permits Text, Tip, Levels, Image {
        List<String> unlock();
    }

    /** One of the mods' guide keys, with the arguments the mod itself gives it (audit section 3). */
    public record Text(String key, List<Arg> args, List<String> unlock) implements Part {
    }

    /** One of our tips: {@code OURS + "tip." + id}, marked as ours when drawn. */
    public record Tip(String id, TipArgs args, List<String> unlock) implements Part {
        public String key() {
            return OURS + "tip." + id;
        }
    }

    public record Levels(Table table, List<String> unlock) implements Part {
    }

    /** One of the mods' guide pictures; {@code w} x {@code h} is its size in pixels. */
    public record Image(String texture, int w, int h, String caption, List<String> unlock) implements Part {
    }

    public record Chapter(String id, String mod, String title, List<String> unlock, List<Part> parts) {
    }

    public static String faction(String factionId) {
        return "faction:" + factionId;
    }

    private static final String LEVEL = "level:";
    private static final String ITEM = "item:";
    private static final String MET = "met:";

    public static String level(String factionId, int level) {
        return LEVEL + factionId + ":" + level;
    }

    public static String item(String id) {
        return ITEM + id;
    }

    public static String met(String id) {
        return MET + id;
    }

    private static Text text(String key, List<String> unlock, Arg... args) {
        return new Text(key, List.of(args), unlock);
    }

    private static final List<String> ALWAYS = List.of();
    private static final List<String> IS_VAMPIRE = List.of(faction(VAMPIRE));
    private static final List<String> IS_HUNTER = List.of(faction(HUNTER));
    private static final List<String> IS_WOLF = List.of(faction(WEREWOLF));

    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter("vampirism_start", "vampirism", V + "overview.getting_started", ALWAYS, List.of(
                    text(V + "overview.getting_started.text", ALWAYS))),
            new Chapter("vampirism_vampire", "vampirism", V + "vampire.getting_started",
                    List.of(faction(VAMPIRE), met("vampirism:vampire"), met("vampirism:advanced_vampire"), met("vampirism:vampire_baron"), item("vampirism:vampire_fang")), List.of(
                    text(V + "vampire.getting_started.become", ALWAYS),
                    text(V + "vampire.getting_started.as_vampire", IS_VAMPIRE),
                    text(V + "vampire.getting_started.zombie", IS_VAMPIRE),
                    text(V + "vampire.getting_started.blood", IS_VAMPIRE, new KeyName("keys.vampirism.suck")),
                    text(V + "vampire.getting_started.level", IS_VAMPIRE),
                    text(V + "vampire.getting_started.level2", List.of(level(VAMPIRE, 2))))),
            new Chapter("vampirism_vampire_leveling", "vampirism", V + "vampire.leveling", IS_VAMPIRE, List.of(
                    text(V + "vampire.leveling.intro", ALWAYS),
                    new Levels(Table.VAMPIRE, ALWAYS),
                    text(V + "vampire.leveling.inspiration.reach", ALWAYS),
                    text(V + "vampire.leveling.inspiration.text", ALWAYS),
                    text(V + "vampire.leveling.infusion.reach", ALWAYS),
                    text(V + "vampire.leveling.infusion.intro", List.of(level(VAMPIRE, 3), item("vampirism:altar_infusion")),
                            new ItemName("vampirism:altar_infusion"), new ItemName("vampirism:altar_pillar"), new ItemName("vampirism:altar_tip")),
                    text(V + "items.human_heart.text", List.of(item("vampirism:human_heart"), met("vampirism:hunter"))),
                    text(V + "items.vampire_book.text", List.of(item("vampirism:vampire_book"))),
                    new Image("vampirismguide:textures/images/infusion1.png", 742, 704, V + "vampire.leveling.infusion.image1", List.of(level(VAMPIRE, 4))),
                    new Image("vampirismguide:textures/images/infusion5.png", 742, 704, V + "vampire.leveling.infusion.image5", List.of(level(VAMPIRE, 11))),
                    new Tip("vampire_totals", TipArgs.VAMPIRE_TOTALS, ALWAYS),
                    new Tip("pure_blood", TipArgs.NONE, pureBlood()))),
            new Chapter("vampirism_hunter", "vampirism", V + "hunter.getting_started",
                    List.of(faction(HUNTER), met("vampirism:hunter"), met("vampirism:advanced_hunter"), met("vampirism:hunter_trainer"), item("vampirism:injection_garlic")), List.of(
                    text(V + "hunter.getting_started.become", ALWAYS, new EntityName("vampirism:hunter_trainer"), new ItemName("vampirism:injection_garlic")),
                    new Image("vampirismguide:textures/images/hunter_trainer.png", 1135, 1169, OURS + "hunter_trainer", List.of(met("vampirism:hunter_trainer"), faction(HUNTER))),
                    text(V + "hunter.getting_started.as_hunter", IS_HUNTER))),
            new Chapter("vampirism_hunter_leveling", "vampirism", V + "hunter.leveling", IS_HUNTER, List.of(
                    text(V + "hunter.leveling.intro", ALWAYS),
                    new Levels(Table.HUNTER, ALWAYS),
                    text(V + "hunter.leveling.train2.text", List.of(level(HUNTER, 3), item("vampirism:hunter_table")),
                            new ItemName("vampirism:hunter_table"), new ItemName("vampirism:weapon_table"), new ItemName("vampirism:potion_table"), new ItemName("vampirism:alchemical_cauldron")),
                    text(V + "items.vampire_book.text", List.of(item("vampirism:vampire_book"))),
                    new Tip("hunter_totals", TipArgs.HUNTER_TOTALS, ALWAYS),
                    new Tip("hunter_fee", TipArgs.NONE, List.of(level(HUNTER, 4))))),
            new Chapter("werewolves_werewolf", "werewolves", W + "getting_started",
                    List.of(faction(WEREWOLF), met("werewolves:werewolf_beast"), met("werewolves:werewolf_survivalist"), met("werewolves:human_werewolf"), met("werewolves:alpha_werewolf")), List.of(
                    text(W + "getting_started.become", ALWAYS),
                    text(W + "getting_started.as_werewolf", IS_WOLF),
                    text(W + "getting_started.weakness", IS_WOLF),
                    text(W + "getting_started.skills", IS_WOLF))),
            new Chapter("werewolves_leveling", "werewolves", W + "leveling", IS_WOLF, List.of(
                    text(W + "leveling.intro", ALWAYS),
                    new Levels(Table.WEREWOLF, ALWAYS),
                    text(W + "leveling.stone.reach", ALWAYS),
                    text(W + "leveling.stone.intro", ALWAYS, new ItemName("minecraft:flint_and_steel"), new ItemName("minecraft:torch")),
                    text(W + "leveling.stone.structure", ALWAYS, new ItemName("werewolves:stone_altar"), new ItemName("werewolves:stone_altar_fire_bowl"),
                            new ItemName("werewolves:stone_altar"), new ItemName("werewolves:stone_altar_fire_bowl"), new ItemName("minecraft:flint_and_steel")),
                    new Image("vampirismguide:textures/images/stone1.png", 1334, 1148, W + "leveling.stone.image1", List.of(item("werewolves:stone_altar"), level(WEREWOLF, 2))),
                    text(W + "leveling.stone.items", ALWAYS),
                    text(W + "slayed_creatures.text", ALWAYS),
                    text("guide.werewolves.items.liver.text", List.of(item("werewolves:liver"))),
                    text("guide.werewolves.items.cracked_bone.text", List.of(item("werewolves:cracked_bone"))),
                    new Tip("stone_altar", TipArgs.NONE, ALWAYS),
                    new Tip("werewolf_totals", TipArgs.WEREWOLF_TOTALS, ALWAYS),
                    new Tip("creatures", TipArgs.NONE, ALWAYS))),
            new Chapter("werewolves_skills", "werewolves", W + "skills", IS_WOLF, List.of(
                    text(W + "skills.text", ALWAYS, new KeyName("keys.vampirism.skill_screen")),
                    new Tip("first_skill", TipArgs.NONE, ALWAYS),
                    text(W + "skills.decision", List.of(level(WEREWOLF, 2))))),
            new Chapter("werewolves_cure", "werewolves", W + "un_werewolf", IS_WOLF, List.of(
                    text(W + "un_werewolf.text", ALWAYS, new ItemName("werewolves:injection_un_werewolf"), new ItemName("vampirism:med_chair")))));

    private static List<String> pureBlood() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i <= 4; i++) {
            out.add(item("vampirism:pure_blood_" + i));
        }
        out.add(met("vampirism:vampire_baron"));
        return List.copyOf(out);
    }

    private FactionGuide() {
    }

    /** The chapter ids shown: Werewolves needs Vampirism (it is a Vampirism faction). */
    public static List<String> ids(boolean vampirism, boolean werewolves) {
        List<String> out = new ArrayList<>();
        for (Chapter c : CHAPTERS) {
            if (vampirism && (c.mod().equals("vampirism") || (werewolves && c.mod().equals("werewolves")))) {
                out.add(c.id());
            }
        }
        return out;
    }

    public static Optional<Chapter> chapter(String id) {
        return CHAPTERS.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    public static boolean unlocked(List<String> unlock, Collection<String> found) {
        return unlock.isEmpty() || unlock.stream().anyMatch(found::contains);
    }

    /** The highest level of {@code factionId} in {@code found} (0: none). */
    public static int reached(Collection<String> found, String factionId) {
        int best = 0;
        String head = LEVEL + factionId + ":";
        for (String s : found) {
            if (s.startsWith(head)) {
                try {
                    best = Math.max(best, Integer.parseInt(s.substring(head.length())));
                } catch (NumberFormatException ignored) {
                    // not ours
                }
            }
        }
        return best;
    }

    /** The hint a locked chapter shows: what opens it, from the kinds of ids it unlocks on (a faction always opens its own chapters). */
    public static String hintKey(List<String> unlock) {
        boolean met = unlock.stream().anyMatch(s -> s.startsWith(MET));
        boolean item = unlock.stream().anyMatch(s -> s.startsWith(ITEM));
        return OURS + (met && item ? "locked.hint" : met ? "locked.hint.met" : item ? "locked.hint.item" : "locked.hint.faction");
    }

    /**
     * {@code now} and {@code ids}, sorted, at most {@code cap}: the new ids that would pass it are left out, so the list never outgrows its sync. The ids come
     * from fixed sets (worst case {@link Bestiary#worstCaseIds()}), but a lore mod's update can add books the count does not know.
     */
    public static List<String> merge(List<String> now, Collection<String> ids, int cap) {
        java.util.TreeSet<String> all = new java.util.TreeSet<>(now);
        for (String id : ids) {
            if (all.size() < cap || all.contains(id)) {
                all.add(id);
            }
        }
        return List.copyOf(all);
    }

    /** The mod a namespaced id belongs to. */
    public static String modOf(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    /** Whether a creature some chapter watches for counts here: its mod is loaded. */
    public static boolean watchedHere(String id, java.util.function.Predicate<String> modLoaded) {
        return WATCHED_CREATURES.contains(id) && modLoaded.test(modOf(id));
    }

    /** Whether every watched creature of a loaded mod is already in {@code found}, so the server can skip looking around the player. */
    public static boolean allMet(Collection<String> found, java.util.function.Predicate<String> modLoaded) {
        return WATCHED_CREATURES.stream().filter(id -> watchedHere(id, modLoaded)).allMatch(id -> found.contains(met(id)));
    }

    /**
     * {@link #allMet(Collection, java.util.function.Predicate)} and every Bestiary creature of an enabled part and loaded mods too. Rare in play, as it needs
     * every member (each converted creature too): most players are scanned every 40 ticks for good, which is one small entity query.
     */
    public static boolean allMet(Collection<String> found, java.util.function.Predicate<String> modLoaded, java.util.function.Predicate<String> partOn) {
        return allMet(found, modLoaded) && Bestiary.watched(modLoaded, partOn).stream().allMatch(id -> found.contains(met(id)));
    }

    /** A levelling row is readable once its level is reached or is the next one. */
    public static boolean rowShown(int level, int reached) {
        return level <= reached + 1;
    }

    /** The item and creature ids the server watches for (see {@link #watched}). */
    public static final Set<String> WATCHED_ITEMS = Set.copyOf(watched(ITEM));
    public static final Set<String> WATCHED_CREATURES = Set.copyOf(watched(MET));

    /** Every {@code item:} or {@code met:} id some chapter or part names, without the prefix. */
    private static Set<String> watched(String prefix) {
        Set<String> out = new LinkedHashSet<>();
        for (Chapter c : CHAPTERS) {
            add(out, c.unlock(), prefix);
            c.parts().forEach(p -> add(out, p.unlock(), prefix));
        }
        return out;
    }

    private static void add(Set<String> out, List<String> ids, String prefix) {
        ids.stream().filter(s -> s.startsWith(prefix)).forEach(s -> out.add(s.substring(prefix.length())));
    }

    /**
     * The ids a player has now: their faction, every level up to theirs, and the watched items among {@code items} (the creatures are the Bestiary tracker's).
     * @param factionId null without a faction
     */
    public static Set<String> discovered(String factionId, int level, Collection<String> items) {
        Set<String> out = new LinkedHashSet<>();
        // only the guide's own factions: another mod's faction with hundreds of levels would push the synced list past its cap
        if (Arrays.stream(Table.values()).anyMatch(t -> t.faction.equals(factionId))) {
            out.add(faction(factionId));
            for (int l = 1; l <= level; l++) {
                out.add(level(factionId, l));
            }
        }
        items.stream().filter(WATCHED_ITEMS::contains).forEach(i -> out.add(item(i)));
        return out;
    }
}
