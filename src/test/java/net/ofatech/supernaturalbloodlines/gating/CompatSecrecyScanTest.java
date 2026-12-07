package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * The Jade and JEI code must never reach what the viewer may not know: the Ripper gene, the sire and the Originals, the lines, a race or a form behind a
 * look, a mimic's true shape, group membership, a dormant curse. A source scan of {@code compat/}: none of those names appears in code there (comments
 * and strings are blanked), a tag is written only through {@code JadeShare}, and the one read of a player's own state is the viewer's. The GameTests of
 * the providers check the behaviour; this keeps a later edit from reading a secret in the first place.
 */
class CompatSecrecyScanTest {
    private static final String DIR = GatingScan.ROOT + "compat/";

    /** A lower-case name must start a word ({@code desired} is fine); a capitalised one may follow a lower-case letter ({@code isOriginal}). */
    static final Pattern SECRET = Pattern.compile("(?<![A-Za-z])(?:sire|ripper|lineage|original|hybrid|curse|doppelg)|Sire|Ripper|Lineage|Original|Hybrid|Curse|Doppelg"
            + "|BloodlineAccess|BloodlineState|GroupIndex|PackIndex|MimicSaved|MimicState|MimicBook|MimicView|RaceFormSaved|FormView|LooksHuman|PassAsHuman|TensuraRaceId"
            + "|Species|ownView|clientView");

    /**
     * The adapters of the other mods that look at players (a minimap radar, Jade's hide hook, Ping Wheel) ask {@code SeenClient}/{@code SeenAs} and nothing
     * else: the raw client state (the creature copy, the form looks, the cloak, the saved views) is not theirs to read.
     */
    static final Pattern RAW = Pattern.compile("BodyRender|FormLooks|FormLookSync|CloakAccess|CLOAK_UNTIL|RaceForm|Mimic|PreviewOverride|AppearanceSaved|DisguiseAside|WerewolfAside");

    private static List<String> files() {
        return SourceTree.javaFiles("main").stream()
                .filter(f -> f.startsWith(DIR + "jade/") || f.startsWith(DIR + "jei/") || f.startsWith(DIR + "xaero/") || f.startsWith(DIR + "pingwheel/")).toList();
    }

    private static List<String> seenAdapters() {
        return files().stream().filter(f -> f.startsWith(DIR + "xaero/") || f.startsWith(DIR + "pingwheel/") || f.endsWith("jade/HideHiddenPlayers.java")).toList();
    }

    @Test
    void theScanFindsTheCompatCode() {
        assertTrue(files().stream().filter(f -> f.contains("/jade/")).count() >= 6, "the Jade code is not where the scan looks: " + files());
        assertTrue(files().stream().filter(f -> f.contains("/jei/")).count() >= 2, "the JEI code is not where the scan looks: " + files());
        assertTrue(files().stream().filter(f -> f.contains("/xaero/")).count() >= 2, "the Xaero code is not where the scan looks: " + files());
        assertTrue(files().stream().filter(f -> f.contains("/pingwheel/")).count() >= 1, "the Ping Wheel code is not where the scan looks: " + files());
        assertTrue(files().stream().anyMatch(f -> f.endsWith("jade/HideHiddenPlayers.java")), "the Jade hide hook is not where the scan looks: " + files());
    }

    @Test
    void jadeHidesAHiddenPlayerBeforeAnyProviderOrAddonRuns() {
        String plugin = GatingScan.mask(SourceTree.read(DIR + "jade/SbJadePlugin.java"), false);
        assertTrue(plugin.contains("addRayTraceCallback(") && plugin.contains("HideHiddenPlayers"), "Jade's ray-trace callback (which sits before every provider and every addon) is not registered");
    }

    @Test
    void thePlayerAdaptersReadHowAPlayerIsSeenOnlyThroughSeenClient() {
        assertTrue(RAW.matcher("BodyRender.copyOf(id)").find() && RAW.matcher("p.getData(MimicSaved.VIEW)").find() && RAW.matcher("CloakAccess.cloaked(p)").find());
        assertFalse(RAW.matcher("SeenClient.of(player).onRadar()").find());
        List<String> found = new ArrayList<>();
        for (String file : seenAdapters()) {
            if (file.endsWith("GameTests.java")) {
                continue;
            }
            Matcher m = RAW.matcher(GatingScan.mask(SourceTree.read(file), false));
            while (m.find()) {
                found.add(file.substring(DIR.length()) + ": " + m.group());
            }
        }
        assertTrue(found.isEmpty(), "an adapter reads raw client state instead of asking SeenClient: " + found);
        for (String group : List.of(DIR + "xaero/", DIR + "pingwheel/", DIR + "jade/HideHiddenPlayers.java")) {
            assertTrue(seenAdapters().stream().filter(f -> f.startsWith(group)).anyMatch(f -> GatingScan.mask(SourceTree.read(f), false).contains("SeenClient.of(")),
                    group + " does not ask SeenClient");
        }
    }

    /** The map side of the same rule (R860, R861): the party list and the ping waypoint are cut by the same answer as the radar. */
    @Test
    void theMapAdaptersCutTheTrackedListAndThePingWaypointByTheSameAnswer() {
        String radar = GatingScan.mask(SourceTree.read(DIR + "xaero/XaeroRadarCompat.java"), true);
        for (String needed : List.of("TrackerPrune.prune(", "TrackerPrune.trackedPlayers(", "loaded(\"xaeroworldmap\")", "loaded(\"xaerominimap\")", "SeenClient.of(")) {
            assertTrue(radar.contains(needed), "XaeroRadarCompat lacks " + needed);
        }
        assertTrue(radar.contains("getClientSyncedTrackedPlayerManager") && radar.contains("getSyncedTrackedPlayerManager"),
                "XaeroRadarCompat does not reach both tracked-player managers (World Map, Minimap)");
        String ping = GatingScan.mask(SourceTree.read(DIR + "xaero/PingToMapCompat.java"), true);
        for (String needed : List.of("PingMapRule.anonymise(", "SeenClient.of(", "isLoaded(\"pingtomapxaeros\")")) {
            assertTrue(ping.contains(needed), "PingToMapCompat lacks " + needed);
        }
    }

    /** Jade shows what the viewer may know; a line's owner and Emissary flag, a hunter's mark and a rite chalk are not that (docs/compat/maps-and-jade.md). */
    @Test
    void noJadeCodeReadsAWorldPlaceOrAHunterMark() {
        Pattern place = Pattern.compile("MountainAshLine|EmissaryLines|isEmissary|AshBarrier|ChalkCaster|ChalkCircle|PhoenixSoul|PhoenixMark|HerbPaste|\\.owner\\(");
        assertTrue(place.matcher("be.isEmissary()").find() && place.matcher("line.owner()").find() && place.matcher("ChalkCaster.of(p)").find());
        List<String> found = new ArrayList<>();
        for (String file : files()) {
            if (!file.contains("/jade/") || file.endsWith("GameTests.java")) {
                continue;
            }
            Matcher m = place.matcher(GatingScan.mask(SourceTree.read(file), false));
            while (m.find()) {
                found.add(file.substring(DIR.length()) + ": " + m.group());
            }
        }
        assertTrue(found.isEmpty(), "Jade code reads a secret of a line, a rite or a mark: " + found);
    }

    @Test
    void theScanNamesWhatItForbids() {
        for (String bad : List.of("BloodlineAccess.get(p)", "state.ripper()", "x.sireOf(p)", "Species.HYBRID", "isOriginal", "GroupIndex.of(l)", "LooksHuman.of(p, true)")) {
            assertTrue(SECRET.matcher(bad).find(), bad);
        }
        for (String fine : List.of("desired", "FormService.state(viewer)", "JadeShare.writeBlood(true, false, 1, 2)")) {
            assertFalse(SECRET.matcher(fine).find(), fine);
        }
    }

    @Test
    void noCompatCodeNamesAHiddenState() {
        List<String> found = new ArrayList<>();
        for (String file : files()) {
            if (file.endsWith("GameTests.java")) {
                continue;
            }
            Matcher m = SECRET.matcher(GatingScan.mask(SourceTree.read(file), false));
            while (m.find()) {
                found.add(file.substring(DIR.length()) + ": " + m.group());
            }
        }
        assertTrue(found.isEmpty(), "compat code reaches a hidden state (Jade and JEI send only what the viewer already knows): " + found);
    }

    @Test
    void aProviderWritesItsTagOnlyThroughJadeShare() {
        List<String> found = new ArrayList<>();
        Pattern put = Pattern.compile("\\.put\\w*\\(");
        for (String file : files()) {
            if (!file.endsWith("GameTests.java") && put.matcher(GatingScan.mask(SourceTree.read(file), false)).find()) {
                found.add(file);
            }
        }
        assertTrue(found.isEmpty(), "a tag is written by hand (use JadeShare, whose keys the tests hold to JadeShare.KEYS): " + found);
    }

    @Test
    void theOnlyPlayerStateReadIsTheViewers() {
        Pattern state = Pattern.compile("FormService\\.state\\(([^)]*)\\)");
        int reads = 0;
        for (String file : files()) {
            if (file.endsWith("GameTests.java")) {
                continue;
            }
            Matcher m = state.matcher(GatingScan.mask(SourceTree.read(file), false));
            while (m.find()) {
                reads++;
                assertEquals("viewer", m.group(1).trim(), file + " reads the state of someone who is not the viewer");
            }
        }
        assertEquals(1, reads, "the cocoon line is the one place a player's own state is read");
    }
}
