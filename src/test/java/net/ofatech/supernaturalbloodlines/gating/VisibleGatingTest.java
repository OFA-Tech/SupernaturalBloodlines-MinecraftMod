package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.PlayerSettings;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingEntry;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import org.junit.jupiter.api.Test;

/**
 * What a player sees and what a client can send, for a mod that may be missing (#1236): hub pages and Other mods badges, key binds, book links, wheel providers,
 * creative-tab entries, Admin rows, Settings keys, and payload handlers that reach another mod's classes. A source scan (the other mods are not on the test
 * runtime classpath) with today's offenders frozen in {@code gating/visible-known.txt}; fixing one means deleting its line. The lists that live on the server
 * (Admin rows of a part that is off, creative tabs, the wheel catalogue) are also read live by {@code PartOffVisibilityGameTests}.
 */
class VisibleGatingTest {
    private static final String KNOWN = "src/test/resources/gating/visible-known.txt";
    private static final String PAGE = "parts/supernatural/client/hub/page/";

    // ---- the known list -------------------------------------------------------------------------------------------------------------------------------

    /** {@code <category> | <where> | <modid>} lines. */
    static List<String> knownList() {
        return GatingScan.knownRows(KNOWN, 3).stream().map(f -> String.join(" | ", f)).toList();
    }

    private static void matchesKnown(Set<String> found, String... categories) {
        Set<String> cats = Set.of(categories);
        Set<String> known = knownList().stream().filter(k -> cats.contains(k.substring(0, k.indexOf(' ')))).collect(Collectors.toCollection(TreeSet::new));
        Set<String> fresh = new TreeSet<>(found);
        fresh.removeAll(known);
        Set<String> fixed = new TreeSet<>(known);
        fixed.removeAll(found);
        assertTrue(fresh.isEmpty(), "reachable without its mod (gate it, or freeze it in " + KNOWN + " with the owner's say):\n" + String.join("\n", fresh));
        assertTrue(fixed.isEmpty(), "fixed; delete these lines from " + KNOWN + ":\n" + String.join("\n", fixed));
    }

    @Test
    void knownListIsSortedWithNoDuplicates() {
        List<String> known = knownList();
        assertEquals(known.stream().sorted().distinct().toList(), known, KNOWN + " must be sorted with no duplicates");
    }

    // ---- source helpers ----------------------------------------------------------------------------------------------------------------------------------

    /** A source read once: {@code code} has comments and string contents blanked (for structure), {@code text} keeps strings (for guard patterns). */
    record Src(String file, String code, String text) {
        static Src of(String file) {
            String source = SourceTree.read(GatingScan.ROOT + file);
            return new Src(file, GatingScan.mask(source, false), GatingScan.mask(source, true));
        }

        int lineAt(int index) {
            return (int) code.substring(0, index).chars().filter(c -> c == '\n').count() + 1;
        }

        /** The unclosed {@code &#123;} before {@code index}, outermost first. */
        List<Integer> blocks(int index) {
            return GatingScan.openBlocks(code, index);
        }

        int statementStart(int index) {
            int s = index;
            while (s > 0 && ";{}".indexOf(code.charAt(s - 1)) < 0) {
                s--;
            }
            return s;
        }

        /** The block of the method (or initializer) that holds {@code index}: the first block inside the innermost type; -1 in a field initializer. */
        int methodBlock(int index) {
            List<Integer> chain = blocks(index);
            int lastType = -1;
            for (int i = 0; i < chain.size(); i++) {
                if (Pattern.compile("\\b(class|interface|enum|record)\\b").matcher(text.substring(statementStart(chain.get(i)), chain.get(i))).find()) {
                    lastType = i;
                }
            }
            return lastType + 1 < chain.size() ? chain.get(lastType + 1) : -1;
        }

        /**
         * Whether the code at {@code index} runs only with {@code mod}: a guard in its own statement ({@code cond ? a : b}, {@code if (cond) x;}), in the header
         * of an enclosing block, or an early {@code if (!guard) return;} before it in the same method ({@link GatingScan#exitBefore}, which also rejects one in
         * a block closed before {@code index}). {@code extra} adds patterns (a field {@code != null}). Every gate goes through {@link GatingScan#gateBefore}'s rules.
         */
        boolean guardedAt(int index, String mod, String... extra) {
            if (anyGuard(text.substring(statementStart(index), index), mod, extra)) {
                return true;
            }
            for (int open : blocks(index)) {
                if (anyGuard(text.substring(statementStart(open), open), mod, extra)) {
                    return true;
                }
            }
            int m = methodBlock(index);
            return m >= 0 && GatingScan.exitBefore(text.substring(m, index), GatingScan.gatePatterns(mod), index - m);
        }

        /** Whether a gate for {@code mod} stands in the method before {@code index} (a button handed {@code hasBook()} as its enabled flag, say); one after the call does not count. */
        boolean guardedInMethod(int index, String mod) {
            int m = methodBlock(index);
            return guardedAt(index, mod) || m >= 0 && GatingScan.gateBefore(text.substring(m, index), mod, index - m);
        }

        private static boolean anyGuard(String segment, String mod, String... extra) {
            if (GatingScan.gateBefore(segment, mod, segment.length())) {
                return true;
            }
            String stripped = segment.replaceAll("\\s+", "");
            for (String e : extra) {
                if (stripped.contains(e)) {
                    return true;
                }
            }
            return false;
        }
    }

    /** The mods a code location may name without a check: its part's {@code requiredMods}. */
    private static boolean partNeeds(String file, String mod) {
        return GatingScan.partOf(Path.of(file)).map(p -> p.requiredMods().contains(mod)).orElse(false);
    }

    private static boolean guarded(Src src, int index, String mod, String... extra) {
        return partNeeds(src.file(), mod) || src.guardedAt(index, mod, extra);
    }

    private static List<String> files() {
        return GatingScan.javaFiles();
    }

    // ---- hub pages, Other mods badges, keys, book links, wheel providers -----------------------------------------------------------------------------------------

    /** Other mods entry id -> the mods its badge needs (the Enchanted book is a Modopedia book). */
    private static final Map<String, List<String>> LAUNCHERS = Map.ofEntries(
            Map.entry("tensura_status", List.of("tensura")), Map.entry("vampirism_skills", List.of("vampirism")),
            Map.entry("ascension_codex", List.of("ascension")), Map.entry("horizons_journal", List.of("tensurahorizons")),
            Map.entry("enchanted_book", List.of("enchanted", "modopedia")),
            Map.entry("tensura_reload", List.of("tensura")), Map.entry("magic_growth_hud", List.of("tensura_magic_growth")),
            Map.entry("voicechat_menu", List.of("voicechat")), Map.entry("voicechat_groups", List.of("voicechat")), Map.entry("voicechat_settings", List.of("voicechat")),
            // the 2026-12-14 audit (docs/compat/other-mods-audit.md)
            Map.entry("infinity_codex", List.of("infinity")), Map.entry("infinity_panel", List.of("infinity")), Map.entry("infinity_fear", List.of("infinity")), Map.entry("jade_config", List.of("jade")),
            Map.entry("jes_browser", List.of("justenoughstructures")), Map.entry("pingwheel_settings", List.of("pingwheel")),
            Map.entry("voicephysics_settings", List.of("vc_audio_distance")), Map.entry("iris_shaders", List.of("iris")), Map.entry("modernfix_config", List.of("modernfix")),
            Map.entry("configured_mods", List.of("configured")), Map.entry("modmenu_mods", List.of("mod_menu")), Map.entry("chunkloaders_map", List.of("chunkloaders")),
            Map.entry("xaero_minimap_settings", List.of("xaerominimap")), Map.entry("xaero_waypoints", List.of("xaerominimap")),
            Map.entry("xaero_worldmap_settings", List.of("xaeroworldmap")), Map.entry("opac_menu", List.of("openpartiesandclaims")),
            Map.entry("opac_party", List.of("openpartiesandclaims")), Map.entry("oreexcavation_shapes", List.of("oreexcavation")),
            // Forgematica (section C of the audit): its menu only; the printer has no screen of its own
            Map.entry("litematica_menu", List.of("forgematica")));

    /** Key bind id -> the mod whose feature it drives (empty: none). Every {@code new KeyMapping("key...")} must be here. */
    private static final Map<String, List<String>> KEYS = Map.of(
            "key.supernaturalbloodlines.alpha_roar", List.of("werewolves"),
            "key.supernaturalbloodlines.hub", List.<String>of(),
            "key.supernaturalbloodlines.answer_request", List.<String>of());

    /** Wheel provider class -> the mod it reads: the table PartOffVisibilityGameTests reads too. */
    private static final Map<String, String> PROVIDERS = net.ofatech.supernaturalbloodlines.core.wheel.ProviderMods.BY_PROVIDER;

    /** Hub page -> the mod its visibility rests on: none does; a page that shows only some of the time gates on race, a group or permission, and the Group tab's text leaves a type of an absent mod out. */
    private static final Map<HubPage, String> PAGE_MODS = Map.of();

    private static final Pattern LAUNCHER = Pattern.compile("(?:OtherMods\\.Entry|\\botherModsEntry)\\(\\s*\"(\\w+)\"");
    private static final Pattern KEY = Pattern.compile("new\\s+KeyMapping\\(\\s*\"([\\w.]+)\"");
    private static final Pattern INSTALL = Pattern.compile("WheelCatalogue\\.install\\(\\s*new\\s+(?:[\\w.]+\\.)?(\\w+)\\(");
    /** {@code RiteLinks.open} refuses without the book by itself (see {@link #riteLinksRefuseWithoutTheBook}); {@code openEnchantedBook} and the raw {@code EnchantedBook.openRite/openEntry} throw without Modopedia, so any other caller must be guarded. */
    private static final Pattern BOOK_LINK = Pattern.compile("\\b(?:openEnchantedBook|EnchantedBook\\.open(?:Rite|Entry))\\b");

    static Set<String> uiOffenders() {
        Set<String> out = new TreeSet<>();
        for (String file : files()) {
            Src src = Src.of(file);
            Matcher l = LAUNCHER.matcher(src.text());
            while (l.find()) {
                List<String> mods = LAUNCHERS.get(l.group(1));
                assertTrue(mods != null, file + ": launcher \"" + l.group(1) + "\" is not in LAUNCHERS: say which mods its badge needs");
                for (String mod : mods) {
                    if (!guarded(src, l.start(), mod)) {
                        out.add("launcher | " + file + "#" + l.group(1) + " | " + mod);
                    }
                }
            }
            Matcher k = KEY.matcher(src.text());
            while (k.find()) {
                List<String> mods = KEYS.get(k.group(1));
                assertTrue(mods != null, file + ": key " + k.group(1) + " is not in KEYS: say which mod it drives");
                String holder = file.substring(file.lastIndexOf('/') + 1, file.length() - ".java".length());
                for (String mod : mods) {
                    out.addAll(registrationsOf(holder, mod));
                }
            }
            Matcher p = INSTALL.matcher(src.text());
            while (p.find()) {
                String mod = PROVIDERS.get(p.group(1));
                assertTrue(mod != null, file + ": wheel provider " + p.group(1) + " is not in PROVIDERS: say which mod it reads");
                if (!mod.isEmpty() && !guarded(src, p.start(), mod)) {
                    out.add("wheel-provider | " + file + "#" + p.group(1) + " | " + mod);
                }
            }
            if (!file.endsWith("/RiteLinks.java") && !file.endsWith("/HubClient.java") && !file.endsWith("/DevBook.java") && !file.endsWith("/EnchantedBook.java")) {
                Matcher b = BOOK_LINK.matcher(src.code());
                while (b.find()) {
                    for (String mod : List.of("enchanted", "modopedia")) {
                        if (!partNeeds(file, mod) && !src.guardedInMethod(b.start(), mod)) {
                            out.add("book-link | " + file + ":" + src.lineAt(b.start()) + " | " + mod);
                        }
                    }
                }
            }
        }
        return out;
    }

    /** A key class is registered where {@code Holder.register(} is called; that call must run only with the mod the key drives. */
    private static Set<String> registrationsOf(String holder, String mod) {
        Set<String> out = new TreeSet<>();
        int calls = 0;
        for (String file : files()) {
            Src src = Src.of(file);
            Matcher m = Pattern.compile("\\b" + holder + "\\.register\\(").matcher(src.code());
            while (m.find()) {
                calls++;
                if (!guarded(src, m.start(), mod)) {
                    out.add("key | " + file + "#" + holder + " | " + mod);
                }
            }
        }
        assertTrue(calls > 0, "no caller of " + holder + ".register( found: the scan looks in the wrong place");
        return out;
    }

    @Test
    void launchersAndPagesForAModAreGuarded() {
        // the pages: the one that depends on a mod reads the Context flag, and the flag is only set from isLoaded
        String visible = GatingScan.methodBodies("shared/hub/HubPage.java", "visible").get(0).replaceAll("\\s+", "");
        for (Map.Entry<HubPage, String> e : PAGE_MODS.entrySet()) {
            Matcher row = Pattern.compile("case" + e.getKey().name() + "->([^;]*);").matcher(visible);
            assertTrue(row.find(), "HubPage." + e.getKey() + " has no row in visible()");
            // each alternative of the row reads the flag, but for group membership (a coven or clan is a pack page for any race, no mod needed)
            for (String alt : row.group(1).split("\\|\\|")) {
                assertTrue(alt.equals("c.inPack()") || GatingScan.gateBefore(alt, e.getValue(), alt.length()),
                        "HubPage." + e.getKey() + " shows on \"" + alt + "\" without reading the " + e.getValue() + " flag of the Context");
            }
        }
        for (String flag : List.of("werewolves", "enchanted")) {
            assertTrue(GatingScan.methodBodies("parts/supernatural/client/hub/HubView.java", "of").stream().anyMatch(b -> GatingScan.guards(b, flag)),
                    "HubView.of must set the Context's " + flag + " flag from isLoaded(\"" + flag + "\")");
        }
        matchesKnown(uiOffenders().stream().filter(s -> !s.startsWith("book-link")).collect(Collectors.toCollection(TreeSet::new)), "launcher", "key", "wheel-provider");
    }

    @Test
    void everyHubPageIsClassified() {
        // a new HubPage must be added to PAGE_MODS when it needs a mod; the pages that need none are the ones the nav always shows or gates on race, pack or permission
        Set<HubPage> none = Set.of(HubPage.HOME, HubPage.PATH, HubPage.SKILLS, HubPage.QUESTS, HubPage.BLOODLINE, HubPage.PACK, HubPage.GUIDE, HubPage.SETTINGS, HubPage.OTHER_MODS, HubPage.ADMIN, HubPage.LOADOUT);
        // OTHER_MODS is in the nav only while OtherMods.installed() has an entry whose mod is loaded and whose opener works: that check is its mod gate
        for (HubPage page : HubPage.values()) {
            assertTrue(none.contains(page) || PAGE_MODS.containsKey(page), "HubPage." + page + " is new: say which mod it needs (PAGE_MODS) or that it needs none");
        }
    }

    @Test
    void bookLinksAreGuarded() {
        matchesKnown(uiOffenders().stream().filter(s -> s.startsWith("book-link")).collect(Collectors.toCollection(TreeSet::new)), "book-link");
    }

    // ---- creative tabs -----------------------------------------------------------------------------------------------------------------------------------

    private static final Pattern CONDITIONAL_FIELD = Pattern.compile("(\\w+)\\s*=\\s*(?:[\\w.]+\\.)?ModList\\.get\\(\\)\\.isLoaded\\(\"(\\w+)\"\\)([^;]*);");

    /**
     * A tab entry that needs a mod must be guarded by it: the items of {@code ItemMods} (by field name, the item path in capitals) and fields registered
     * behind {@code isLoaded}. And the table is complete: an item registered behind {@code isLoaded}, or listed in a tab behind one, must be in it.
     */
    static Set<String> tabOffenders() {
        Set<String> out = new TreeSet<>();
        for (String file : files()) {
            Src src = Src.of(file);
            if (!src.code().contains("BuildCreativeModeTabContentsEvent e")) {
                continue;
            }
            Map<String, String> needs = new HashMap<>();
            net.ofatech.supernaturalbloodlines.core.ItemMods.BY_PATH.forEach((path, mod) -> needs.put(path.toUpperCase(java.util.Locale.ROOT), mod));
            Matcher f = CONDITIONAL_FIELD.matcher(src.text());
            while (f.find()) {
                needs.put(f.group(1), f.group(2));
                Matcher path = Pattern.compile("register\\(\\s*\"(\\w+)\"").matcher(f.group(3));
                if (path.find() && !inItemMods(path.group(1), f.group(2))) {
                    out.add("item-table | " + file + "#" + path.group(1) + " | " + f.group(2));
                }
            }
            Matcher a = Pattern.compile("\\.accept\\(\\s*([\\w.]+)\\s*\\)").matcher(src.code());
            while (a.find()) {
                String name = a.group(1).substring(a.group(1).lastIndexOf('.') + 1);
                String mod = needs.get(name);
                if (mod != null && !guarded(src, a.start(), mod, name + "!=null")) {
                    out.add("creative-tab | " + file + "#" + name + " | " + mod);
                }
                for (String gate : GatingScan.modIds()) {
                    // an entry listed only with a mod (its own isLoaded, not one its part already needs) is an item that exists for that mod
                    if (mod == null && !partNeeds(file, gate) && ownGate(src, a.start(), gate)) {
                        out.add("item-table | " + file + "#" + name.toLowerCase(java.util.Locale.ROOT) + " | " + gate);
                    }
                }
            }
        }
        return out;
    }

    private static boolean inItemMods(String path, String mod) {
        return net.ofatech.supernaturalbloodlines.core.ItemMods.modOf(path).filter(mod::equals).isPresent();
    }

    /** Whether {@code mod}'s own isLoaded literal (not one that only covers it, as Werewolves covers Vampirism) guards the code at {@code index}. */
    private static boolean ownGate(Src src, int index, String mod) {
        List<String> blocks = new ArrayList<>();
        blocks.add(src.text().substring(src.statementStart(index), index));
        for (int open : src.blocks(index)) {
            blocks.add(src.text().substring(src.statementStart(open), open));
        }
        return blocks.stream().anyMatch(s -> GatingScan.gateBefore(s, List.of("isLoaded\\(\"" + mod + "\"\\)"), s.length()));
    }

    @Test
    void creativeTabEntriesNeedTheirMod() {
        Set<String> found = tabOffenders();
        matchesKnown(found, "creative-tab", "item-table");
    }

    @Test
    void theTabScanSeesAnUnlistedGuardedItem() {
        // the bosses' two are found through the table, guarded; dropping one from the table would make its guarded tab entry an item-table offender
        assertTrue(tabOffenders().isEmpty(), "control: today's tabs are clean");
        String source = "class T { static final Object X = ModList.get().isLoaded(\"werewolves\") ? ITEMS.register(\"new_wolf_thing\", null) : null;\n"
                + " void tabs(BuildCreativeModeTabContentsEvent e) { if (ModList.get().isLoaded(\"tensura\")) { e.accept(SLIME_THING); } } }";
        Src src = new Src("parts/hud/T.java", GatingScan.mask(source, false), GatingScan.mask(source, true));
        assertTrue(ownGate(src, source.indexOf("e.accept"), "tensura") && !ownGate(src, source.indexOf("e.accept"), "vampirism"));
        assertTrue(!inItemMods("new_wolf_thing", "werewolves") && inItemMods("valet_pike", "werewolves") && inItemMods("yellow_wolfsbane_seeds", "werewolves"));
    }

    // ---- Admin rows and Settings keys --------------------------------------------------------------------------------------------------------------------

    /**
     * Admin rows whose setting acts on another mod, by the key's dotted path: the mods it needs. A row of a part that is off is already dropped by
     * {@code AdminRows.of}; what remains is a row that needs a mod the part (or core) does not guarantee, and such a row must carry it in
     * {@code SettingEntry.needs}, which {@code AdminRows.of} and {@code AdminSettings.apply} both check. The species keys only Werewolves-gated code reads
     * are listed below ({@link #WOLF_SPECIES_KEYS}); a species key read by shared code (absent_leader_days, the doppelganger and locator keys) is not.
     */
    private static final List<String> WOLF_SPECIES_KEYS = List.of("npc_packs_enabled", "npc_pack_chance", "npc_lone_wolf_chance", "npc_pack_alpha_chance", "npc_pack_min_size",
            "npc_pack_max_size", "npc_max_packs_per_night", "npc_pack_dawn_despawn", "feral_attack_factor", "feral_speed_factor", "npc_alpha_spark_enabled", "weak_spark_grow_days",
            "weak_spark_max_held", "weak_spark_cooldown_days", "moonblood_surge_enabled", "wolf_spirits_enabled", "hybrid_pack_moon_control", "alpha_trial_enabled",
            "alpha_trial_min_level", "alpha_trial_hp_factor", "npc_recruit_enabled", "max_npc_members_per_player", "max_npc_members_per_pack", "npc_hunt_trips",
            "npc_hunt_period_minutes", "npc_chest_sort", "npc_weight_brother", "npc_weight_tensura", "npc_bonus_share", "only_alphas_turn", "max_stacked_sparks",
            "duel_reconnect_seconds", "left_pack_grace_minutes", "alpha_bite_death_chance", "lunar_eclipse_chance", "delayed_awakening_nights", "latent_gene_chance");

    private static Map<String, List<String>> adminRowMods() {
        Map<String, List<String>> table = new TreeMap<>(ADMIN_ROW_BASE);
        WOLF_SPECIES_KEYS.forEach(key -> table.put("species." + key, List.of("werewolves")));
        return table;
    }

    private static final Map<String, List<String>> ADMIN_ROW_BASE = new TreeMap<>(Map.ofEntries(
            Map.entry("werewolves.full_form_level", List.of("werewolves")),
            Map.entry("werewolves.moon_bound_werewolves", List.of("werewolves")),
            Map.entry("werewolf_skill_grants", List.of("werewolves")),
            Map.entry("werewolf_beastfolk_enabled", List.of("werewolves")),
            Map.entry("rite_complete_signal", List.of("enchanted")),
            Map.entry("vampire_feed_blood", List.of("vampirism")),
            Map.entry("tweak_sunlight_ignites_vampires", List.of("vampirism")),
            Map.entry("tweak_hostile_mobs_attack_vampires", List.of("vampirism")),
            Map.entry("tweak_cleansing_altar_disabled", List.of("vampirism")),
            Map.entry("skill_map_previews", List.of("vampirism")),
            Map.entry("show_accurate_skills", List.of("vampirism")),
            Map.entry("tweak_skeletons_attack_werewolves", List.of("werewolves")),
            Map.entry("celestial_rite_discount", List.of("enchanted")),
            Map.entry("celestial_mana_factor", List.of("enchanted")),
            Map.entry("witch_spells", List.of("enchanted")),
            Map.entry("witch_mana_max", List.of("enchanted")),
            Map.entry("witch_mana_regen_per_second", List.of("enchanted")),
            Map.entry("witch_siphon_per_mana", List.of("enchanted")),
            Map.entry("witch_vados_destroys_blocks", List.of("enchanted")),
            Map.entry("witch_magicule_per_mana", List.of("tensura", "enchanted")),
            Map.entry("witch_tensura_boost", List.of("tensura", "enchanted")),
            Map.entry("bite_reach", List.of("vampirism")),
            Map.entry("bite_drain_link", List.of("vampirism", "tensura")),
            Map.entry("wheel_unslotted_tensura", List.of("tensura")),
            Map.entry("mixins.next_preset_active", List.of("tensura")),
            Map.entry("mixins.tensura_feed_fills_blood", List.of("vampirism", "tensura")),
            Map.entry("artifacts.ward_use_claims", List.of("openpartiesandclaims")),
            Map.entry("artifacts.ward_blocks_werewolves", List.of("werewolves")),
            Map.entry("species.opac_link_enabled", List.of("openpartiesandclaims"))));

    /** The part whose config registers a section of the Admin page; empty for core, which is always loaded. */
    private static Part partOfSection(String section) {
        if (section.equals("groups")) {
            return Part.SPECIES;
        }
        return java.util.Arrays.stream(Part.values()).filter(p -> p.configKey().equals(section)).findFirst().orElse(null);
    }

    static Set<String> adminOffenders() {
        // the filter must really sit in the row path (the server list) and in the write path (a modified client can send any id)
        assertTrue(GatingScan.mask(SourceTree.read(GatingScan.ROOT + "shared/admin/AdminRows.java"), false).contains(".isAvailable("), "AdminRows.of no longer filters by SettingEntry.needs");
        assertTrue(GatingScan.mask(SourceTree.read(GatingScan.ROOT + "shared/admin/AdminSettings.java"), false).contains(".isAvailable("), "AdminSettings.apply no longer refuses a key whose mods are missing");
        Map<String, List<String>> table = adminRowMods();
        Set<String> out = new TreeSet<>();
        Set<String> seen = new LinkedHashSet<>();
        for (SettingEntry e : AdminEntries.ALL) {
            Part part = partOfSection(e.section());
            if (e.dottedPath().startsWith("parts.")) {
                // the 12 parts.* toggles stay visible, they are how an admin sees that a part exists and is off for a missing mod; the Admin page has no reason line per row to name the mods
                continue;
            }
            List<String> mods = table.get(e.dottedPath());
            if (mods == null) {
                // every row is classified: one the table does not know needs no mod, so a row that needs one must be in the table
                if (!e.needs().isEmpty()) {
                    out.add("admin-row | " + e.dottedPath() + " | unclassified:" + String.join(",", e.needs()));
                }
                continue;
            }
            seen.add(e.dottedPath());
            List<String> missing = mods.stream().filter(m -> (part == null || !part.requiredMods().contains(m)) && !e.needs().contains(m)).toList();
            if (!missing.isEmpty()) {
                out.add("admin-row | " + e.dottedPath() + " | " + String.join(",", missing));
            }
        }
        assertEquals(table.keySet(), new TreeSet<>(seen), "the table names a key that is not an Admin row (renamed or removed?)");
        return out;
    }

    @Test
    void adminRowsForAModNeedTheMod() {
        matchesKnown(adminOffenders(), "admin-row");
    }

    /** A species key needs exactly what the table says: Werewolves for {@link #WOLF_SPECIES_KEYS}, OPAC for its link, nothing for the rest. */
    @Test
    void everySpeciesKeyIsClassified() {
        Map<String, List<String>> table = adminRowMods();
        List<SettingEntry> species = AdminEntries.ALL.stream().filter(e -> e.dottedPath().startsWith("species.")).toList();
        assertTrue(species.size() > 50, "only " + species.size() + " species keys: the filter is looking in the wrong place");
        for (SettingEntry e : species) {
            assertEquals(table.getOrDefault(e.dottedPath(), List.of()), e.needs(), e.dottedPath());
        }
    }

    @Test
    void adminSectionChipsFollowTheParts() {
        String chips = GatingScan.methodBodies(PAGE + "AdminPage.java", "sectionIds").get(0);
        boolean filtered = chips.contains("EnabledParts") || chips.contains("PartLoader") || chips.contains(".filter(");
        Set<String> found = new TreeSet<>();
        if (!filtered) {
            found.add("admin-section | " + PAGE + "AdminPage.java#sectionIds | part");
        }
        matchesKnown(found, "admin-section");
    }

    /** Client Settings keys that act on another mod: the mods each needs. Every {@code PlayerSettings} key is in here or in {@link #NO_MOD_SETTINGS}. */
    private static final Map<String, List<String>> SETTING_MODS = new TreeMap<>(Map.of(
            "hide_tensura_skill_hud", List.of("tensura"),
            "sprint_leap", List.of("werewolves"), // and so Vampirism (GatingScan.REQUIRES)
            "blood_in_food_spot", List.of("tensura", "vampirism"),
            "wheel", List.of("infinity"),
            "hide_vampirism_inventory_button", List.of("vampirism")));

    private static final Set<String> NO_MOD_SETTINGS = Set.of("contextual_wheel_actions", "hub_theme", "open_on", "reduce_motion", "hud_enabled", "hud_visibility", "hide_covered_keys", "mode",
            "tracker_anchor", "toast_anchor", "wheel_tap_ms", "wheel_remember_last");

    @Test
    void settingsKeysThatNeedAModCarryItsNeeds() {
        Set<String> keys = PlayerSettings.ENTRIES.stream().map(SettingEntry::dottedPath).collect(Collectors.toCollection(TreeSet::new));
        Set<String> classified = new TreeSet<>(SETTING_MODS.keySet());
        classified.addAll(NO_MOD_SETTINGS);
        assertEquals(classified, keys, "every PlayerSettings key must be in SETTING_MODS (needs a mod) or NO_MOD_SETTINGS");
        // the page hides a key by its needs: SettingsPage.applies must read them
        String applies = GatingScan.methodBodies(PAGE + "SettingsPage.java", "applies").get(0);
        assertTrue(applies.contains(".isAvailable("), "SettingsPage.applies no longer hides a key by SettingEntry.needs");
        Set<String> found = new TreeSet<>();
        for (SettingEntry e : PlayerSettings.ENTRIES) {
            for (String mod : SETTING_MODS.getOrDefault(e.dottedPath(), List.of())) {
                if (!e.needs().contains(mod)) {
                    found.add("settings-key | " + e.dottedPath() + " | " + mod);
                }
            }
            if (NO_MOD_SETTINGS.contains(e.dottedPath()) && !e.needs().isEmpty()) {
                found.add("settings-key | " + e.dottedPath() + " | unclassified:" + String.join(",", e.needs()));
            }
        }
        matchesKnown(found, "settings-key");
    }

    // ---- payload handlers --------------------------------------------------------------------------------------------------------------------------------

    private static final Pattern REGISTER = Pattern.compile("\\.(playToServer|playToClient|playBidirectional)\\s*\\(");
    private static final Set<String> KEYWORDS = Set.of("if", "for", "while", "switch", "catch", "return", "new", "synchronized", "this", "super");

    private static Map<String, List<String>> byClassName;

    private static List<String> filesNamed(String simple) {
        if (byClassName == null) {
            byClassName = new HashMap<>();
            for (String f : files()) {
                byClassName.computeIfAbsent(f.substring(f.lastIndexOf('/') + 1, f.length() - ".java".length()), k -> new ArrayList<>()).add(f);
            }
        }
        return byClassName.getOrDefault(simple, List.of());
    }

    private static List<String> splitTop(String args) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        int from = 0;
        for (int i = 0; i < args.length(); i++) {
            char c = args.charAt(i);
            if (c == '(' || c == '{' || c == '[') {
                depth++;
            } else if (c == ')' || c == '}' || c == ']') {
                depth--;
            } else if (c == ',' && depth == 0) {
                out.add(args.substring(from, i));
                from = i + 1;
            }
        }
        out.add(args.substring(from));
        return out;
    }

    /** The mods whose classes a body names, each with where it is first named: through the file's imports (simple names) or fully qualified. */
    private static Map<String, Integer> foreignIn(String file, String body) {
        String code = GatingScan.mask(body, false);
        Map<String, Integer> mods = new TreeMap<>();
        Matcher imp = Pattern.compile("import\\s+([\\w.]+)\\.(\\w+)\\s*;").matcher(SourceTree.read(GatingScan.ROOT + file));
        while (imp.find()) {
            GatingScan.modOf(imp.group(1) + "." + imp.group(2)).ifPresent(mod -> {
                Matcher use = Pattern.compile("(?<![\\w.])" + Pattern.quote(imp.group(2)) + "(?!\\w)").matcher(code);
                if (use.find()) {
                    mods.merge(mod, use.start(), Math::min);
                }
            });
        }
        Matcher fqn = Pattern.compile("[a-z]\\w*(?:\\.\\w+){2,}").matcher(code);
        while (fqn.find()) {
            int at = fqn.start();
            GatingScan.modOf(fqn.group()).ifPresent(mod -> mods.merge(mod, at, Math::min));
        }
        return mods;
    }

    /** A method a body calls: its file, its body, and where the body calls it. */
    private record Callee(String file, String body, int at) {
    }

    /** The methods a body calls: {@code Class.method(}, {@code Class::method} and a method of the same file. */
    private static List<Callee> callees(String file, String body) {
        String code = GatingScan.mask(body, false);
        List<Callee> out = new ArrayList<>();
        Matcher q = Pattern.compile("(?<![\\w.])([A-Z]\\w*)(?:\\.|::)([a-z]\\w*)").matcher(code);
        while (q.find()) {
            for (String f : filesNamed(q.group(1))) {
                int at = q.start();
                GatingScan.methodBodies(f, q.group(2)).forEach(b -> out.add(new Callee(f, b, at)));
            }
        }
        Matcher u = Pattern.compile("(?<![\\w.])([a-z]\\w*)\\s*\\(").matcher(code);
        while (u.find()) {
            if (!KEYWORDS.contains(u.group(1))) {
                int at = u.start();
                GatingScan.methodBodies(file, u.group(1)).forEach(b -> out.add(new Callee(file, b, at)));
            }
        }
        return out;
    }

    /**
     * The mods a body reaches without checking them, following calls {@code depth} levels (handler, the method it calls, the service method that one
     * calls). A gate counts only when it is written before the reference or the call (a check after it guards nothing).
     */
    static Set<String> reach(String file, String body, int depth) {
        Set<String> mods = new TreeSet<>();
        foreignIn(file, body).forEach((mod, at) -> {
            if (!GatingScan.gateBefore(body, mod, at)) {
                mods.add(mod);
            }
        });
        if (depth > 0) {
            for (Callee callee : callees(file, body)) {
                for (String mod : reach(callee.file(), callee.body(), depth - 1)) {
                    if (!GatingScan.gateBefore(body, mod, callee.at())) {
                        mods.add(mod);
                    }
                }
            }
        }
        return mods;
    }
    static Set<String> payloadOffenders() {
        Set<String> out = new TreeSet<>();
        int registrations = 0;
        for (String file : files()) {
            Src src = Src.of(file);
            Matcher m = REGISTER.matcher(src.code());
            while (m.find()) {
                int open = m.end() - 1;
                int close = GatingScan.matching(src.code(), open);
                List<String> args = splitTop(src.text().substring(open + 1, close));
                String payload = args.get(0).trim().replaceAll("\\.TYPE$", "");
                payload = payload.substring(payload.lastIndexOf('.') + 1);
                String handler = args.size() > 2 ? String.join(",", args.subList(2, args.size())) : "";
                registrations++;
                for (String mod : reach(file, handler, 2)) {
                    if (!guarded(src, m.start(), mod)) {
                        out.add("payload | " + file + "#" + payload + " | " + mod);
                    }
                }
            }
        }
        assertTrue(registrations > 40, "the scan found only " + registrations + " payload registrations: it is looking in the wrong place");
        return out;
    }

    @Test
    void payloadHandlersForAModAreGuarded() {
        matchesKnown(payloadOffenders(), "payload");
    }

    // ---- the helpers, on fixed input ---------------------------------------------------------------------------------------------------------------------

    @Test
    void guardedAtReadsTheEnclosingBlocksAndEarlyReturns() {
        String source = "class A { void a() { if (ModList.get().isLoaded(\"tensura\")) { x(); } y(); }\n"
                + " void b() { if (!ModList.get().isLoaded(\"tensura\")) return; z(); }\n"
                + " void c() { w(); } Object f = ModList.get().isLoaded(\"werewolves\") ? q() : null; }";
        Src src = new Src("A.java", GatingScan.mask(source, false), GatingScan.mask(source, true));
        assertTrue(src.guardedAt(source.indexOf("x()"), "tensura"));
        assertTrue(!src.guardedAt(source.indexOf("y()"), "tensura"));
        assertTrue(src.guardedAt(source.indexOf("z()"), "tensura"));
        assertTrue(!src.guardedAt(source.indexOf("w()"), "tensura"));
        assertTrue(src.guardedAt(source.indexOf("q()"), "werewolves"));
        assertTrue(src.guardedAt(source.indexOf("x()"), "vampirism") == false);
    }

    @Test
    void theStricterGuardEngineRejectsNegatedClosedAndLateGates() {
        String source = "class A {\n"
                + " void neg() { if (!ModList.get().isLoaded(\"tensura\")) { n1(); } }\n"
                + " void negParen() { if (!(ModList.get().isLoaded(\"tensura\"))) { n2(); } }\n"
                + " void sibling(boolean a) { if (a) { if (!ModList.get().isLoaded(\"tensura\")) return; } s1(); }\n"
                + " void sibling2() { if (!ModList.get().isLoaded(\"tensura\")) { return; } s2(); }\n"
                + " void late() { l1(); if (ModList.get().isLoaded(\"tensura\")) { l2(); } }\n"
                + " void early() { boolean b = ModList.get().isLoaded(\"tensura\"); e1(); }\n"
                + " void tail() { if (!ModList.get().isLoaded(\"tensura\") || x == null) return; t1(); }\n"
                + " void nested() { Runnable r = () -> { if (!ModList.get().isLoaded(\"tensura\")) return; }; m1(); }\n"
                + " void both() { if (!ModList.get().isLoaded(\"tensura\") && x == null) return; a1(); }\n"
                + " void grouped() { if (!(ModList.get().isLoaded(\"tensura\") && x != null)) return; g1(); }\n"
                + " void tokens(Ctx c) { c.werewolves() ? k1() : null; werewolves() ? k2() : null; c.werewolvesX() ? k3() : null; !c.werewolves() ? k4() : null; }\n"
                + "}";
        Src src = new Src("A.java", GatingScan.mask(source, false), GatingScan.mask(source, true));
        assertTrue(!src.guardedAt(source.indexOf("n1()"), "tensura"), "a negated header is not a guard");
        assertTrue(!src.guardedAt(source.indexOf("n2()"), "tensura"), "a negated, parenthesised header is not a guard");
        assertTrue(!src.guardedAt(source.indexOf("s1()"), "tensura"), "an early return in a closed sibling block guards nothing after it");
        assertTrue(src.guardedAt(source.indexOf("s2()"), "tensura"), "a braced early return at the method's top level is a guard");
        assertTrue(!src.guardedAt(source.indexOf("l1()"), "tensura") && !src.guardedInMethod(source.indexOf("l1()"), "tensura"), "a gate after the call is no guard");
        assertTrue(src.guardedAt(source.indexOf("l2()"), "tensura"));
        assertTrue(!src.guardedAt(source.indexOf("e1()"), "tensura") && src.guardedInMethod(source.indexOf("e1()"), "tensura"), "a gate before the call counts at method level only");
        // the one engine (GatingScan.gateBefore) takes no side of || and only `if (!gate) return;` as an exit: these two are false alarms, never a missed guard
        assertTrue(!src.guardedAt(source.indexOf("t1()"), "tensura"), "if (!gate || ...) return; puts the gate beside ||: the strict engine rejects it");
        assertTrue(!src.guardedAt(source.indexOf("m1()"), "tensura"), "an early return inside a lambda is not at the method's top level");
        assertTrue(!src.guardedAt(source.indexOf("a1()"), "tensura"), "if (!gate && ...) return; returns only when both hold: no guard");
        assertTrue(!src.guardedAt(source.indexOf("g1()"), "tensura"), "if (!(gate && ...)) return; is not the gate alone: the strict engine rejects it");
        assertTrue(src.guardedAt(source.indexOf("k1()"), "werewolves"), "c.werewolves() is the Context flag");
        assertTrue(!src.guardedAt(source.indexOf("k2()"), "werewolves"), "a bare werewolves() is not the flag");
        assertTrue(!src.guardedAt(source.indexOf("k3()"), "werewolves"), "werewolvesX() is not the flag");
        assertTrue(!src.guardedAt(source.indexOf("k4()"), "werewolves"), "!c.werewolves() is negated");
    }

    @Test
    void theUiScanUsesTheSameRulesAsTheSourceScan() {
        String source = "class A {\n"
                + " void or() { Object o = ModList.get().isLoaded(\"tensura\") || DEV ? o1() : null; }\n"
                + " void orHeader() { if (DEV || ModList.get().isLoaded(\"tensura\")) { o2(); } }\n"
                + " void closed(boolean a) { if (a) { boolean b = ModList.get().isLoaded(\"tensura\"); } c1(); }\n"
                + " void orExit() { if (!ModList.get().isLoaded(\"tensura\") || y) return; x1(); }\n"
                + " void and() { Object o = DEV && ModList.get().isLoaded(\"tensura\") ? d1() : null; }\n"
                + "}";
        Src src = new Src("A.java", GatingScan.mask(source, false), GatingScan.mask(source, true));
        assertTrue(!src.guardedAt(source.indexOf("o1()"), "tensura") && !src.guardedInMethod(source.indexOf("o1()"), "tensura"), "a gate beside || in a ternary is no guard");
        assertTrue(!src.guardedAt(source.indexOf("o2()"), "tensura"), "a gate beside || in a header is no guard");
        assertTrue(!src.guardedInMethod(source.indexOf("c1()"), "tensura"), "a gate in a block closed before the call is no guard");
        assertTrue(!src.guardedAt(source.indexOf("x1()"), "tensura") && !src.guardedInMethod(source.indexOf("x1()"), "tensura"), "if (!gate || y) return; is rejected");
        assertTrue(src.guardedAt(source.indexOf("d1()"), "tensura"), "control: && keeps the guard");
        // reach and the source scan answer the same for the same text
        for (String body : List.of("{ Object o = ModList.get().isLoaded(\"vampirism\") || DEV ? VampirismAPI.x() : null; }",
                "{ if (a) { if (!ModList.get().isLoaded(\"vampirism\")) return; } VampirismAPI.x(); }",
                "{ if (!ModList.get().isLoaded(\"vampirism\") || y) return; VampirismAPI.x(); }")) {
            assertTrue(!GatingScan.gateBefore(body, "vampirism", body.indexOf("VampirismAPI")), body);
            assertTrue(!GatingScan.guardBefore(body, "vampirism", body.indexOf("VampirismAPI")), body);
            assertTrue(reach("parts/supernatural/net/LadderNet.java", body.replace("VampirismAPI.x()", "de.teamlapen.vampirism.api.VampirismAPI.x()"), 0).contains("vampirism"), body);
        }
    }

    @Test
    void reachFollowsTwoLevelsAndStopsAtAGuard() {
        // a lambda -> ModSkillService.unlockSkill -> check -> VampirismRegistries: the path the offender took before unlock checked Vampirism
        String lambda = "(payload, ctx) -> ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p) { ModSkillService.unlockSkill(p, payload.skillId()); } })";
        assertTrue(reach("parts/supernatural/net/LadderNet.java", lambda, 2).contains("vampirism"), "the scan no longer follows the handler into the service");
        assertTrue(!reach("parts/supernatural/net/LadderNet.java", lambda.replace("unlockSkill", "unlock"), 2).contains("vampirism"), "unlock's isLoaded check no longer stops the scan");
        assertTrue(!reach("parts/supernatural/net/LadderNet.java", "(payload, ctx) -> { if (ModList.get().isLoaded(\"vampirism\")) { ModSkillService.unlock(null, null); } }", 2).contains("vampirism"));
        assertTrue(reach("parts/supernatural/net/LadderNet.java", "(payload, ctx) -> { ModSkillService.unlockSkill(null, null); if (ModList.get().isLoaded(\"vampirism\")) { } }", 2)
                .contains("vampirism"), "a gate written after the call guarded it");
    }

    @Test
    void riteLinksRefuseWithoutTheBook() {
        String links = "parts/supernatural/client/hub/RiteLinks.java";
        assertTrue(GatingScan.methodBodies(links, "open").stream().allMatch(b -> b.contains("decide(")), "RiteLinks.open no longer goes through decide()");
        assertTrue(GatingScan.methodBodies(links, "decide").stream().allMatch(b -> b.contains("hasBook()")), "RiteLinks.decide no longer reads hasBook()");
        assertTrue(GatingScan.methodBodies(links, "hasBook").stream().allMatch(b -> b.contains("available()")), "RiteLinks.hasBook no longer starts at available()");
        assertTrue(GatingScan.methodBodies(links, "available").stream().allMatch(b -> GatingScan.guards(b, "modopedia") && GatingScan.guards(b, "enchanted")),
                "RiteLinks.available must check Enchanted and Modopedia");
        // TheCureItem.usable() is an Enchanted gate of the table: it must stay one
        List<String> usable = GatingScan.methodBodies("parts/artifacts/item/TheCureItem.java", "usable");
        assertTrue(!usable.isEmpty() && usable.stream().allMatch(b -> GatingScan.guards(b, "enchanted")), "TheCureItem.usable must check Enchanted");
    }

    @Test
    void theScanSeesTheUiItGuards() {
        int launchers = 0;
        int keys = 0;
        int installs = 0;
        int bookLinks = 0;
        for (String file : files()) {
            Src src = Src.of(file);
            launchers += (int) LAUNCHER.matcher(src.text()).results().count();
            keys += (int) KEY.matcher(src.text()).results().count();
            installs += (int) INSTALL.matcher(src.text()).results().count();
            bookLinks += file.endsWith("/HubClient.java") || file.endsWith("/DevBook.java") ? 0 : (int) BOOK_LINK.matcher(src.code()).results().count();
        }
        assertEquals(29, launchers, "Other mods entries seen (27 menus and 2 debug toggles): an entry moved or the pattern broke");
        assertEquals(3, keys, "KeyMapping literals seen");
        assertEquals(3, installs, "wheel providers installed");
        assertTrue(bookLinks > 0, "no book opener seen outside HubClient (RiteLinks has two): the scan looks in the wrong place");
    }
}
