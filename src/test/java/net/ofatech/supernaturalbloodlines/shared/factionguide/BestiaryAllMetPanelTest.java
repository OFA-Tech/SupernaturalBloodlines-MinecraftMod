package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Panel check: the tracker's early exit (3-arg allMet) must wait for every visible Bestiary creature, and no more. */
class BestiaryAllMetPanelTest {
    private static final Predicate<String> ALL = s -> true;

    /** Every id the tracker would have written with these mods and parts: the chapter creatures and the Bestiary members. */
    private static List<String> everything(Predicate<String> mods, Predicate<String> parts) {
        List<String> found = new ArrayList<>();
        for (String id : FactionGuide.WATCHED_CREATURES) {
            if (mods.test(id.substring(0, id.indexOf(':')))) {
                found.add(FactionGuide.met(id));
            }
        }
        for (String id : Bestiary.watched(mods, parts)) {
            found.add(FactionGuide.met(id));
        }
        return found;
    }

    @Test
    void allMetWaitsForEveryBestiaryCreature() {
        List<String> found = everything(ALL, ALL);
        assertTrue(FactionGuide.allMet(found, ALL, ALL), "control: everything met is all met");
        // a Bestiary-only member (not named by any chapter), so the old two-argument check cannot be what fails here
        String only = Bestiary.watched(ALL, ALL).stream().filter(id -> !FactionGuide.WATCHED_CREATURES.contains(id)).findFirst().orElseThrow();
        assertTrue(found.remove(FactionGuide.met(only)));
        assertFalse(FactionGuide.allMet(found, ALL, ALL), "the scan would stop without " + only);
    }

    @Test
    void absentModsAreNotWaitedFor() {
        Predicate<String> noVampirism = s -> !s.equals("vampirism") && !s.equals("werewolves");
        assertTrue(Bestiary.watched(noVampirism, ALL).stream().noneMatch(id -> id.startsWith("vampirism:") || id.startsWith("werewolves:")));
        assertTrue(FactionGuide.allMet(everything(noVampirism, ALL), noVampirism, ALL));
    }

    @Test
    void offPartsAreNotWaitedFor() {
        Predicate<String> speciesOff = p -> !p.equals("species");
        assertTrue(FactionGuide.allMet(everything(ALL, speciesOff), ALL, speciesOff), "a switched-off part's creatures are not owed");
        assertFalse(FactionGuide.allMet(everything(ALL, speciesOff), ALL, ALL), "switched on, the same finds are missing creatures");
    }
}
