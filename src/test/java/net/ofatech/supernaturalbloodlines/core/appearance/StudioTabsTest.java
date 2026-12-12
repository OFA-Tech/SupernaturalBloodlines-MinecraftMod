package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Gates;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Owned;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab;
import org.junit.jupiter.api.Test;

class StudioTabsTest {
    private static final Gates ALL = new Gates(true, true, true, true);
    private static final Gates NONE = new Gates(false, false, false, false);
    private static final Tab FACE = new Tab(Kind.FACE, "");

    @Test
    void aRaceWithNoFormsGetsOneHumanTabOnlyWhenItsTreeWearsSomething() {
        var base = StudioTabs.of(new Owned(false, Set.of(), false, false), ALL);
        assertEquals(List.of(FACE), base);
        var with = StudioTabs.withHumanIfFormless(base, false, true);
        assertEquals(List.of(new Tab(Kind.HUMAN, ""), FACE), with);
        assertEquals(base, StudioTabs.withHumanIfFormless(base, false, false), "no pieces in the tree: no tab");
        var forms = StudioTabs.of(new Owned(true, Set.of(), false, false), ALL);
        assertEquals(forms, StudioTabs.withHumanIfFormless(forms, true, true), "a race with forms already has the tab");
        assertEquals(with, StudioTabs.withHumanIfFormless(with, false, true), "never twice");
    }

    @Test
    void theWerewolfHumanTabIsHiddenOnlyForARaceThatNeedsOurHumanFormAndLacksIt() {
        org.junit.jupiter.api.Assertions.assertTrue(StudioTabs.wolfHumanLocked(true, false, "rite:second_shape", ""));
        org.junit.jupiter.api.Assertions.assertTrue(StudioTabs.wolfHumanLocked(true, false, "evolution:a", "rite_x"), "a slower rite counts");
        org.junit.jupiter.api.Assertions.assertFalse(StudioTabs.wolfHumanLocked(true, true, "rite:second_shape", ""));
        org.junit.jupiter.api.Assertions.assertFalse(StudioTabs.wolfHumanLocked(false, false, "none", ""), "a race with no forms (human-like) is never locked");
        org.junit.jupiter.api.Assertions.assertFalse(StudioTabs.wolfHumanLocked(true, false, "none", ""));
    }

    @Test
    void ownedOnlyShow() {
        assertEquals(List.of(new Tab(Kind.HUMAN, ""), new Tab(Kind.TRUE, ""), FACE), StudioTabs.of(new Owned(true, Set.of(), false, false), ALL));
        assertEquals(List.of(new Tab(Kind.MIMICRY, ""), FACE), StudioTabs.of(new Owned(false, Set.of(), true, false), ALL));
        assertEquals(List.of(new Tab(Kind.VAMPIRE, ""), FACE), StudioTabs.of(new Owned(false, Set.of(), false, true), ALL));
    }

    @Test
    void aPlainHumanStillHasTheFaceFitAndThePresets() {
        assertEquals(List.of(FACE), StudioTabs.of(new Owned(false, Set.of(), false, false), ALL));
        assertTrue(StudioTabs.hasStudio(new Owned(false, Set.of(), false, false), ALL));
    }

    @Test
    void werewolfFormsFollowWhatIsOwnedInOrder() {
        List<Tab> tabs = StudioTabs.of(new Owned(false, Set.of("SURVIVALIST", "HUMAN", "BEAST"), false, false), ALL);
        assertEquals(List.of(new Tab(Kind.WEREWOLF, "HUMAN"), new Tab(Kind.WEREWOLF, "BEAST"), new Tab(Kind.WEREWOLF, "SURVIVALIST"), FACE), tabs);
    }

    @Test
    void anUnknownWerewolfFormNeverMakesATab() {
        assertEquals(List.of(FACE), StudioTabs.of(new Owned(false, Set.of("NONE", "DRAGON"), false, false), ALL));
    }

    @Test
    void aSectionWhoseModOrPartIsAbsentIsAbsent() {
        Owned everything = new Owned(true, Set.of("HUMAN", "BEAST"), true, true);
        assertEquals(List.of(), StudioTabs.of(everything, NONE));
        List<Tab> noVampirism = StudioTabs.of(everything, new Gates(true, true, false, true));
        assertTrue(noVampirism.stream().noneMatch(t -> t.kind() == Kind.VAMPIRE));
        List<Tab> noWolves = StudioTabs.of(everything, new Gates(true, true, true, false));
        assertTrue(noWolves.stream().noneMatch(t -> t.kind() == Kind.WEREWOLF));
        List<Tab> noRaceForms = StudioTabs.of(everything, new Gates(false, true, true, true));
        assertTrue(noRaceForms.stream().noneMatch(t -> t.kind() == Kind.HUMAN || t.kind() == Kind.TRUE || t.kind() == Kind.FACE), "the face fit is the race forms part's");
        List<Tab> noMimicry = StudioTabs.of(everything, new Gates(true, false, true, true));
        assertTrue(noMimicry.stream().noneMatch(t -> t.kind() == Kind.MIMICRY));
    }

    @Test
    void everythingInOrder() {
        List<Kind> kinds = StudioTabs.of(new Owned(true, Set.of("HUMAN"), true, true), ALL).stream().map(Tab::kind).toList();
        assertEquals(List.of(Kind.HUMAN, Kind.TRUE, Kind.WEREWOLF, Kind.MIMICRY, Kind.VAMPIRE, Kind.FACE), kinds);
    }

    @Test
    void noPartNoStudio() {
        assertEquals(true, StudioTabs.hasStudio(new Owned(true, Set.of(), false, false), ALL));
        assertEquals(false, StudioTabs.hasStudio(new Owned(true, Set.of("HUMAN"), true, true), NONE));
    }
}
