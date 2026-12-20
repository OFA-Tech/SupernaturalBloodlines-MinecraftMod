package net.ofatech.supernaturalbloodlines.shared.factionguide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What the guide must not open or write: other factions' chapters, another mod's faction, routes a chapter does not have. */
class FactionGuidePanelTest {

    @Test
    void aVampireDoesNotOpenHunterOrWerewolfChapters() {
        Set<String> vampire = FactionGuide.discovered(FactionGuide.VAMPIRE, 1, List.of());
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            if (c.id().startsWith("vampirism_hunter") || c.mod().equals("werewolves")) {
                assertFalse(FactionGuide.unlocked(c.unlock(), vampire), "a vampire opened " + c.id());
            }
        }
    }

    @Test
    void aWerewolfDoesNotOpenVampireChapters() {
        Set<String> wolf = FactionGuide.discovered(FactionGuide.WEREWOLF, 1, List.of());
        for (FactionGuide.Chapter c : FactionGuide.CHAPTERS) {
            if (c.mod().equals("vampirism") && !c.id().equals("vampirism_start")) {
                assertFalse(FactionGuide.unlocked(c.unlock(), wolf), "a werewolf opened " + c.id());
            }
        }
    }

    @Test
    void everythingAPlayerCanFindFitsTheSyncCap() {
        Set<String> all = new java.util.HashSet<>();
        for (String faction : List.of(FactionGuide.VAMPIRE, FactionGuide.HUNTER, FactionGuide.WEREWOLF)) {
            all.addAll(FactionGuide.discovered(faction, 14, FactionGuide.WATCHED_ITEMS));
            FactionGuide.WATCHED_CREATURES.forEach(c -> all.add(FactionGuide.met(c)));
        }
        assertTrue(all.size() <= 256 / 2, "ids a player can hold: " + all.size() + " (FactionGuideSaved syncs at most 256)");
    }

    @Test
    void creaturesOfAMissingModDoNotKeepTheScanRunning() {
        List<String> vampirismMet = FactionGuide.WATCHED_CREATURES.stream().filter(id -> id.startsWith("vampirism:")).map(FactionGuide::met).toList();
        assertTrue(FactionGuide.allMet(vampirismMet, ns -> !ns.equals("werewolves")));
        assertFalse(FactionGuide.allMet(vampirismMet, ns -> true));
    }

    @Test
    void anotherModsFactionWritesNothing() {
        assertTrue(FactionGuide.discovered("othermod:lich", 500, List.of()).isEmpty());
    }

    @Test
    void theHintNamesOnlyRoutesTheChapterHas() {
        assertTrue(FactionGuide.hintKey(List.of(FactionGuide.faction(FactionGuide.WEREWOLF))).endsWith("locked.hint.faction"));
        assertTrue(FactionGuide.hintKey(List.of(FactionGuide.faction(FactionGuide.WEREWOLF), FactionGuide.met("werewolves:werewolf"))).endsWith("locked.hint.met"));
        assertTrue(FactionGuide.hintKey(List.of(FactionGuide.item("a:b"))).endsWith("locked.hint.item"));
        assertTrue(FactionGuide.hintKey(List.of(FactionGuide.item("a:b"), FactionGuide.met("a:c"))).endsWith("locked.hint"));
    }

    @Test
    void levelZeroWritesTheFactionButNoLevelIds() {
        Set<String> d = FactionGuide.discovered(FactionGuide.HUNTER, 0, List.of());
        assertTrue(d.contains(FactionGuide.faction(FactionGuide.HUNTER)), d.toString());
        assertTrue(d.stream().noneMatch(s -> s.startsWith("level:")), d.toString());
    }
}
