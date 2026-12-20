package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GuideNavTest {
    @BeforeEach
    void clean() {
        GuideNav.reset();
    }

    @Test
    void pushPopReturnsToSection() {
        GuideNav.openSection("bestiary");
        GuideNav.openEntry("bestiary", "supernaturalbloodlines:klaus");
        assertEquals(new Location("bestiary", "supernaturalbloodlines:klaus"), GuideNav.at());
        assertTrue(GuideNav.back());
        assertEquals(new Location("bestiary", null), GuideNav.at());
        assertTrue(GuideNav.back());
        assertEquals(Location.LANDING, GuideNav.at());
    }

    @Test
    void entryFromSearchBacksToLanding() {
        GuideNav.openSection("powers");
        GuideNav.openFromLanding("lore", "rule:white_oak");
        assertTrue(GuideNav.back());
        assertEquals(Location.LANDING, GuideNav.at());
    }

    @Test
    void stepDoesNotPush() {
        GuideNav.openSection("start");
        GuideNav.openEntry("start", "hub");
        GuideNav.step("path");
        assertEquals(new Location("start", "path"), GuideNav.at());
        assertTrue(GuideNav.back());
        assertEquals(new Location("start", null), GuideNav.at());
    }

    @Test
    void depthCappedAt16DropsOldest() {
        for (int i = 0; i < 20; i++) {
            GuideNav.openSection("s" + i);
        }
        int pops = 0;
        while (GuideNav.back()) {
            pops++;
        }
        assertEquals(16, pops);
        assertEquals(new Location("s3", null), GuideNav.at(), "the four oldest (landing, s0, s1, s2) were dropped");
    }

    @Test
    void backOnEmptyIsFalse() {
        assertFalse(GuideNav.back());
        assertEquals(Location.LANDING, GuideNav.at());
    }

    @Test
    void neighbourNoWrap() {
        List<String> ids = List.of("a", "b", "c");
        assertEquals(Optional.of("b"), GuideNav.neighbour(ids, "a", 1));
        assertEquals(Optional.of("b"), GuideNav.neighbour(ids, "c", -1));
        assertEquals(Optional.empty(), GuideNav.neighbour(ids, "a", -1));
        assertEquals(Optional.empty(), GuideNav.neighbour(ids, "c", 1));
        assertEquals(Optional.empty(), GuideNav.neighbour(ids, "z", 1));
    }

    @Test
    void fallsBackWhenLocationGone() {
        GuideNav.openSection("powers");
        GuideNav.openEntry("powers", "pack");
        GuideNav.keepIn(List.of("hub", "pack"), Set.of("start", "powers"));
        assertEquals(new Location("powers", "pack"), GuideNav.at(), "still visible: kept");

        GuideNav.keepIn(List.of("hub"), Set.of("start", "powers"));
        assertEquals(Location.LANDING, GuideNav.at());
        assertFalse(GuideNav.back(), "the stack is cleared");

        GuideNav.openSection("bestiary");
        GuideNav.keepIn(List.of("hub"), Set.of("start"));
        assertEquals(Location.LANDING, GuideNav.at(), "a section that is gone");
    }

    @Test
    void queryKeptAcrossBack() {
        GuideNav.query("gev");
        GuideNav.openFromLanding("bestiary", "supernaturalbloodlines:beast_of_gevaudan");
        GuideNav.back();
        assertEquals("gev", GuideNav.query());
        assertEquals("||gev", GuideNav.key());
    }

    @Test
    void bookAndKey() {
        assertNull(GuideNav.book());
        GuideNav.openFromLanding("lore", "book:vampirism/hunterdiary1");
        assertEquals("book:vampirism/hunterdiary1", GuideNav.book());
        assertEquals("lore|book:vampirism/hunterdiary1|", GuideNav.key());
        GuideNav.step("rule:white_oak");
        assertNull(GuideNav.book());
    }

    @Test
    void resetClearsEverything() {
        GuideNav.query("x");
        GuideNav.openSection("start");
        GuideNav.reset();
        assertEquals(Location.LANDING, GuideNav.at());
        assertEquals("", GuideNav.query());
        assertFalse(GuideNav.back());
    }

    @Test
    void hubClosedLetsGoOfTheSearchFieldButKeepsThePlace() {
        GuideNav.query("gev");
        GuideNav.openSection("bestiary");
        GuideNav.typing(true);
        GuideNav.hubClosed();
        assertFalse(GuideNav.typing());
        assertEquals(new Location("bestiary", null), GuideNav.at());
        assertEquals("gev", GuideNav.query());
    }

    @Test
    void upPopsToTheCrumbOrGoesThereWhenTheStackRunsOut() {
        GuideNav.openSection("bestiary");
        GuideNav.openEntry("bestiary", "supernaturalbloodlines:klaus");
        GuideNav.up(new Location("bestiary", null));
        assertEquals(new Location("bestiary", null), GuideNav.at());
        GuideNav.up(Location.LANDING);
        assertEquals(Location.LANDING, GuideNav.at());
        assertFalse(GuideNav.back());
        // from search: Landing is under the entry, so the section crumb is reached by going there
        GuideNav.openFromLanding("lore", "rule:white_oak");
        GuideNav.up(new Location("lore", null));
        assertEquals(new Location("lore", null), GuideNav.at());
    }
}
