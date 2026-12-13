package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class RaceLinksTest {
    private static final Path IDS = root().resolve("docs/superpowers/research/tensura-addons/ids");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    /** The ids of a research list ({@code id | name} per line). */
    private static List<String> ids(String file) throws IOException {
        return Files.readAllLines(IDS.resolve(file)).stream().map(l -> l.split("\\|")[0].trim()).filter(s -> s.contains(":")).toList();
    }

    @Test
    void theFiveBloodfiendsAreVampires() {
        Set<String> expected = Set.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble", "ascension:elder_bloodfiend",
                "ascension:progenitor_bloodfiend");
        for (String id : expected) {
            assertTrue(RaceLinks.isVampire(id), id);
            assertEquals(Set.of(RiteKind.VAMPIRE), RaceLinks.kindsOfRace(id), id);
        }
        assertEquals(expected, RaceLinks.VAMPIRE_RACES);
    }

    @Test
    void noWolfRaceAddsAKindByItself() throws IOException {
        // a wolf pick that worked gives the Werewolves faction (RaceMapper), which is the one werewolf rule; the race alone adds nothing (R359)
        for (String id : ids("mysticism_races.txt")) {
            assertEquals(Set.of(), RaceLinks.kindsOfRace(id), id);
        }
        for (String id : List.of("mysticism:direwolf", "mysticism:magic_spirit_wolf", "mysticism:divine_wolf", "tensura:beastfolk")) {
            assertEquals(Set.of(), RaceLinks.kindsOfRace(id), id);
        }
    }

    @Test
    void noIdOfAnyOtherAddonListIsMapped() throws IOException {
        for (String file : List.of("ascension_races.txt", "tensurahorizons_races.txt", "tensura_kumodesu_races.txt", "stextras_races.txt")) {
            for (String id : ids(file)) {
                boolean bloodfiend = RaceLinks.VAMPIRE_RACES.contains(id);
                assertEquals(bloodfiend, RaceLinks.isVampire(id), id);
                assertEquals(bloodfiend ? Set.of(RiteKind.VAMPIRE) : Set.of(), RaceLinks.kindsOfRace(id), id);
            }
        }
        // tensura:vampire_lord is now in the Tensura vampire line (race merge redirects bloodfiends onto it)
        for (String own : List.of("ascension:kitsune", "ascension:lich", "tensura:spirit_beast", "tensura:direwolf", "tensura:human")) {
            assertEquals(Set.of(), RaceLinks.kindsOfRace(own), own);
        }
    }

    @Test
    void tensuraVampireLineRacesAreVampiresForRites() {
        for (String id : List.of("tensura:ghoul", "tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire")) {
            assertEquals(Set.of(RiteKind.VAMPIRE), RaceLinks.kindsOfRace(id), id);
        }
    }
    @Test
    void nothingAndNullAreNothing() {
        assertEquals(Set.of(), RaceLinks.kindsOfRace(""));
        assertEquals(Set.of(), RaceLinks.kindsOfRace(null));
        assertFalse(RaceLinks.isVampire(null));
    }
}
