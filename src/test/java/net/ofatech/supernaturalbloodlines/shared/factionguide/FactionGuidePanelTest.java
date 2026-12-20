package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Panel tester: negative cases the existing FactionGuideTest does not pin (members of one faction must not open another faction's chapters). */
class FactionGuidePanelTest {

    @Test
    void aVampireDoesNotOpenHunterOrWerewolfChapters() {
        Set<String> vampire = FactionGuide.discovered(FactionGuide.VAMPIRE, 1, List.of(), List.of());
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            if (c.id().startsWith("vampirism_hunter") || c.mod().equals("werewolves")) {
                assertFalse(FactionGuide.unlocked(c.unlock(), vampire), "a vampire opened " + c.id());
            }
        }
    }

    @Test
    void aWerewolfDoesNotOpenVampireChapters() {
        Set<String> wolf = FactionGuide.discovered(FactionGuide.WEREWOLF, 1, List.of(), List.of());
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            if (c.mod().equals("vampirism") && !c.id().equals("vampirism_start")) {
                assertFalse(FactionGuide.unlocked(c.unlock(), wolf), "a werewolf opened " + c.id());
            }
        }
    }

    @Test
    void levelZeroWritesTheFactionButNoLevelIds() {
        Set<String> d = FactionGuide.discovered(FactionGuide.HUNTER, 0, List.of(), List.of());
        assertTrue(d.contains(FactionGuide.faction(FactionGuide.HUNTER)), d.toString());
        assertTrue(d.stream().noneMatch(s -> s.startsWith("level:")), d.toString());
    }
}
