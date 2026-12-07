package net.ofatech.supernaturalbloodlines.shared.admin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Config;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactsConfig;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossesConfig;
import net.ofatech.supernaturalbloodlines.parts.celestials.CelestialsConfig;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedConfig;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.EnchantedCursesConfig;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.EnchantedTensuraConfig;
import net.ofatech.supernaturalbloodlines.parts.evolutionrites.EvolutionRitesConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryConfig;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceFormsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.RaceMapperConfig;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.SpeciesTensuraConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClientConfig;
import net.ofatech.supernaturalbloodlines.parts.vampirismtensura.VampireSyncConfig;
import org.junit.jupiter.api.Test;

/**
 * NeoForge's configuration screen names a config file, a section and an entry from the mod's language file, and shows the raw key when it is missing. So every
 * registered spec needs a title for its file, a name for each section and entry, and a tooltip for each one that has no comment. A key added later without
 * its lines fails here; the failure also writes build/config-lang-missing.json with the lines to paste (names from the Admin page when it has the row).
 */
class ConfigScreenNamesTest {
    private static final String MOD = SupernaturalBloodlines.MODID;
    private static final String ADMIN_KEY = MOD + ".hub.admin.key.";
    private static final Pattern REGISTER = Pattern.compile("registerConfig\\(\\s*ModConfig\\.Type\\.\\w+,\\s*([\\w.]+?)\\.(SPEC|COMMON)\\b");

    private record Known(String file, ModConfigSpec spec, String owner) {}

    private static final List<Known> CONFIGS = List.of(
            new Known(Config.FILE, Config.COMMON, "Config"),
            new Known(VampireSyncConfig.FILE, VampireSyncConfig.SPEC, "VampireSyncConfig"),
            new Known(SupernaturalConfig.FILE, SupernaturalConfig.SPEC, "SupernaturalConfig"),
            new Known(HudConfig.FILE, HudConfig.SPEC, "HudConfig"),
            new Known(HudClientConfig.FILE, HudClientConfig.SPEC, "HudClientConfig"),
            new Known(HubClientConfig.FILE, HubClientConfig.SPEC, "HubClientConfig"),
            new Known(ArtifactsConfig.FILE, ArtifactsConfig.SPEC, "ArtifactsConfig"),
            new Known(EnchantedCursesConfig.FILE, EnchantedCursesConfig.SPEC, "EnchantedCursesConfig"),
            new Known(EnchantedTensuraConfig.FILE, EnchantedTensuraConfig.SPEC, "EnchantedTensuraConfig"),
            new Known(SpeciesConfig.FILE, SpeciesConfig.SPEC, "SpeciesConfig"),
            new Known(GroupsConfig.FILE, GroupsConfig.SPEC, "GroupsConfig"),
            new Known(SpeciesTensuraConfig.FILE, SpeciesTensuraConfig.SPEC, "SpeciesTensuraConfig"),
            new Known(RaceMapperConfig.FILE, RaceMapperConfig.SPEC, "RaceMapperConfig"),
            new Known(CelestialsConfig.FILE, CelestialsConfig.SPEC, "CelestialsConfig"),
            new Known(BossesConfig.FILE, BossesConfig.SPEC, "BossesConfig"),
            new Known(EvolutionRitesConfig.FILE, EvolutionRitesConfig.SPEC, "EvolutionRitesConfig"),
            new Known(RaceFormsConfig.FILE, RaceFormsConfig.SPEC, "RaceFormsConfig"),
            new Known(MimicryConfig.FILE, MimicryConfig.SPEC, "MimicryConfig"),
            new Known(CopiedConfig.FILE, CopiedConfig.SPEC, "CopiedConfig"),
            new Known(net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig.FILE, net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig.SPEC, "RaceMergeConfig"));

    /** What ConfigurationScreen.translatableConfig builds from a file name. */
    static String sectionKey(String file) {
        return MOD + ".configuration.section." + file.replaceAll("[^a-zA-Z0-9]+", ".").replaceFirst("^\\.", "").replaceFirst("\\.$", "").toLowerCase(Locale.ENGLISH);
    }

    private static Path repoRoot() {
        for (Path at = Path.of(System.getProperty("user.dir")).toAbsolutePath(); at != null; at = at.getParent()) {
            if (Files.isDirectory(at.resolve("src/main/java"))) {
                return at;
            }
        }
        throw new IllegalStateException("no src/main/java above " + System.getProperty("user.dir"));
    }

    private static JsonObject lang() throws IOException {
        return JsonParser.parseString(Files.readString(repoRoot().resolve("src/main/resources/assets/" + MOD + "/lang/en_us.json"))).getAsJsonObject();
    }

    /** One thing the screen labels: where it is, the key it asks the language file for, and whether it has a comment to stand in for a tooltip. */
    private record Label(String file, String path, String key, boolean hasComment) {}

    private static void walk(Known k, UnmodifiableConfig level, List<String> at, List<Label> out) {
        for (Map.Entry<String, Object> e : level.valueMap().entrySet()) {
            List<String> path = new ArrayList<>(at);
            path.add(e.getKey());
            String dotted = String.join(".", path);
            if (e.getValue() instanceof ModConfigSpec.ValueSpec vs) {
                String key = vs.getTranslationKey() != null ? vs.getTranslationKey() : MOD + ".configuration." + e.getKey();
                out.add(new Label(k.file(), dotted, key, vs.getComment() != null && !vs.getComment().isBlank()));
            } else if (e.getValue() instanceof UnmodifiableConfig inner) {
                String levelKey = k.spec().getLevelTranslationKey(path);
                String comment = k.spec().getLevelComment(path);
                out.add(new Label(k.file(), dotted, levelKey != null ? levelKey : MOD + ".configuration." + e.getKey(), comment != null && !comment.isBlank()));
                walk(k, inner, path, out);
            }
        }
    }

    private static List<Label> labels() {
        List<Label> out = new ArrayList<>();
        CONFIGS.forEach(k -> walk(k, k.spec().getSpec(), List.of(), out));
        return out;
    }

    @Test
    void everyRegisteredSpecIsListedHere() throws IOException {
        List<String> registered = new ArrayList<>();
        try (var files = Files.walk(repoRoot().resolve("src/main/java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = REGISTER.matcher(Files.readString(f));
                while (m.find()) {
                    registered.add(m.group(1).substring(m.group(1).lastIndexOf('.') + 1));
                }
            }
        }
        List<String> known = CONFIGS.stream().map(Known::owner).toList();
        List<String> unlisted = registered.stream().filter(r -> !known.contains(r)).toList();
        assertTrue(unlisted.isEmpty(), "registered config classes missing from CONFIGS (their keys are not checked): " + unlisted);
    }

    @Test
    void twoEntriesNeverShareOneTranslationKey() {
        Map<String, String> owner = new LinkedHashMap<>();
        List<String> clashes = new ArrayList<>();
        for (Label l : labels()) {
            String where = l.file() + ":" + l.path();
            String other = owner.putIfAbsent(l.key(), where);
            if (other != null) {
                clashes.add(l.key() + " is the name of both " + other + " and " + where + " (give one a .translation(key))");
            }
        }
        assertTrue(clashes.isEmpty(), clashes.toString());
    }

    @Test
    void everyFileSectionAndEntryHasAReadableName() throws IOException {
        JsonObject lang = lang();
        Map<String, String> missing = new TreeMap<>();
        for (Known k : CONFIGS) {
            String base = sectionKey(k.file());
            for (String key : new String[] {base, base + ".title"}) {
                if (!lang.has(key)) {
                    missing.put(key, "TODO file title of " + k.file());
                }
            }
        }
        if (!lang.has(MOD + ".configuration.title")) {
            missing.put(MOD + ".configuration.title", "TODO screen title");
        }
        for (Label l : labels()) {
            if (!lang.has(l.key())) {
                String admin = ADMIN_KEY + l.file() + ":" + l.path();
                missing.put(l.key(), lang.has(admin) ? lang.get(admin).getAsString() : titleCase(l.path().substring(l.path().lastIndexOf('.') + 1)));
            }
            if (!l.hasComment() && !lang.has(l.key() + ".tooltip")) {
                missing.put(l.key() + ".tooltip", "TODO tooltip of " + l.file() + ":" + l.path());
            }
        }
        if (!missing.isEmpty()) {
            JsonObject proposal = new JsonObject();
            missing.forEach(proposal::addProperty);
            Path out = repoRoot().resolve("build/config-lang-missing.json");
            Files.createDirectories(out.getParent());
            Files.writeString(out, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(proposal));
        }
        assertTrue(missing.isEmpty(), missing.size() + " config screen lines missing from en_us.json (proposal in build/config-lang-missing.json): " + missing.keySet());
    }

    static String titleCase(String keyName) {
        StringBuilder sb = new StringBuilder();
        for (String w : keyName.split("_")) {
            if (!w.isEmpty()) {
                sb.append(sb.length() == 0 ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }
}
