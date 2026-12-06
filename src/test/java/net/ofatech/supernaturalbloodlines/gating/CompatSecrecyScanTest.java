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

    private static List<String> files() {
        return SourceTree.javaFiles("main").stream().filter(f -> f.startsWith(DIR + "jade/") || f.startsWith(DIR + "jei/")).toList();
    }

    @Test
    void theScanFindsTheCompatCode() {
        assertTrue(files().stream().filter(f -> f.contains("/jade/")).count() >= 6, "the Jade code is not where the scan looks: " + files());
        assertTrue(files().stream().filter(f -> f.contains("/jei/")).count() >= 2, "the JEI code is not where the scan looks: " + files());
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
