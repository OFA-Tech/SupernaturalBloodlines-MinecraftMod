package net.ofatech.supernaturalbloodlines.parts.racemerge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;

/** The race merge's server switch (R575): on by default; off gives the mods' own pools and evolutions back and takes back what the merge granted. */
public final class RaceMergeConfig {
    public static final String FILE = AdminEntries.RACE_MERGE_FILE;
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue RACE_MERGE;
    private static final Map<String, Object> OVERRIDES = new ConcurrentHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        RACE_MERGE = b.comment("Merge the duplicate races of Tensura and its addons into one line each, start every line at its first stage, and give each kept stage the skills and",
                "resistances of the races merged into it. Off: the mods' own start lists and evolutions, no player is moved, nothing is granted, and what the merge granted is taken back.")
                .translation("supernaturalbloodlines.configuration.race_merge").define("race_merge", true);
        SPEC = b.build();
    }

    private RaceMergeConfig() {
    }

    /** For tests, which cannot write the config: pins a key; null clears it. */
    public static void override(String key, Object value) {
        if (value == null) {
            OVERRIDES.remove(key);
        } else {
            OVERRIDES.put(key, value);
        }
        RaceMergeData.reset();
    }

    public static boolean enabled() {
        Object pinned = OVERRIDES.get("race_merge");
        return pinned != null ? (Boolean) pinned : ConfigAccess.get(RACE_MERGE);
    }
}
