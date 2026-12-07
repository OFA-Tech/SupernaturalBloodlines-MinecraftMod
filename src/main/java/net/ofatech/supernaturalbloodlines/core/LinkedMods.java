package net.ofatech.supernaturalbloodlines.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;

/**
 * The versions of the linked mods this build was tested with (13d M10). The ranges in {@code neoforge.mods.toml} are wide enough to load (FML refuses to
 * start when an optional dependency is present but out of range, checked), so a version beyond the tested series loads with a warning instead.
 */
public final class LinkedMods {
    /** Mod id to the tested version series: a version equal to it, or continuing it (a dot, dash or plus), is tested. */
    public static final Map<String, String> TESTED = tested();

    private LinkedMods() {
    }

    private static Map<String, String> tested() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("tensura", "2.0.1");
        m.put("ascension", "1.0"); // the jar is named ascension-3.1.0 but its mods.toml declares 1.0.0; Deus Sanguis is its Unique, the rite reads one config switch of it (plan 19)
        // plan 19d: the series the jars were read at (race links and one Unique each)
        m.put("mysticism", "2.2");
        m.put("stextras", "2.1");
        m.put("tensurahorizons", "0.31");
        m.put("tensura_kumodesu", "2.0.3");
        // plan 19b: the Raphael merge and Great Sage's HUD entries were read at Great Sage 0.0.7.1 and FoxAblaze 1.0.6.8 (javap; reflection only)
        m.put("greatsage", "0.0.7");
        m.put("foxablazeultimate", "1.0.6");
        m.put("manascore_race", "4.0");
        m.put("vampirism", "1.10.13");
        m.put("werewolves", "2.0.3");
        m.put("enchanted", "4.2.7");
        m.put("curios", "9.5,9.6"); // 9.6.0: every Curios class we call has the same public signatures as 9.5.1
        m.put("geckolib", "4.9");
        m.put("enhancedcelestials2core", "2.0.3");
        return Map.copyOf(m);
    }

    /** True when {@code actual} is none of the tested series in {@code tested} (comma-separated). Pure. */
    public static boolean untested(String actual, String tested) {
        for (String series : tested.split(",")) {
            if (!untestedSeries(actual, series.trim())) {
                return false;
            }
        }
        return true;
    }

    private static boolean untestedSeries(String actual, String tested) {
        if (actual.equals(tested)) {
            return false;
        }
        if (!actual.startsWith(tested) || actual.length() == tested.length()) {
            return true;
        }
        char next = actual.charAt(tested.length());
        return next != '.' && next != '-' && next != '+';
    }

    /**
     * Warns when the Accessories Compatibility Layer sits beside a Curios older than 9.5.1. The layer's own mods.toml lists Curios 9.5.1 and newer as its optional partner
     * (its Curios mixins are made for it) and everything older as incompatible; the pack's 9.6.1 is the supported pair and boots, so it is not warned about.
     * Returns whether it warned.
     */
    public static boolean warnCrashPair(Predicate<String> loaded, Function<String, String> versionOf, Logger log) {
        if (!loaded.test("accessories_compat_layer") || !loaded.test("curios")) {
            return false;
        }
        String curios = versionOf.apply("curios");
        if (curios == null || !below(curios, 9, 5, 1)) {
            return false;
        }
        log.warn("accessories_compat_layer needs Curios 9.5.1 or newer and Curios {} is older; update Curios or remove the compat layer.", curios);
        return true;
    }

    /** True when the leading numbers of {@code version} (9.5.0+1.21.1) are below major.minor.patch. */
    static boolean below(String version, int major, int minor, int patch) {
        String[] parts = version.split("[^0-9]+");
        int[] have = new int[3];
        int n = 0;
        for (String part : parts) {
            if (!part.isEmpty() && n < 3) {
                have[n++] = Integer.parseInt(part);
            } else if (n >= 3) {
                break;
            }
        }
        int[] want = {major, minor, patch};
        for (int i = 0; i < 3; i++) {
            if (have[i] != want[i]) {
                return have[i] < want[i];
            }
        }
        return false;
    }

    /** Warns once per linked mod that is installed in an untested version; {@code versionOf} answers null for a mod that is not installed. */
    public static int warnUntested(Function<String, String> versionOf, Logger log) {
        int warned = 0;
        for (Map.Entry<String, String> testedEntry : TESTED.entrySet()) {
            String actual = versionOf.apply(testedEntry.getKey());
            if (actual != null && untested(actual, testedEntry.getValue())) {
                log.warn("{} {} is not a version this build was tested with ({}); it loads, but a hook may be missing (see the log lines about mixins)",
                        testedEntry.getKey(), actual, testedEntry.getValue());
                warned++;
            }
        }
        return warned;
    }
}
