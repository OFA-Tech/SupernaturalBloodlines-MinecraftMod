package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind;
import org.junit.jupiter.api.Test;

class GalleryModelTest {
    private static final List<StudioTabs.Tab> ALL = List.of(new StudioTabs.Tab(Kind.HUMAN, ""), new StudioTabs.Tab(Kind.TRUE, ""), new StudioTabs.Tab(Kind.WEREWOLF, "BEAST"),
            new StudioTabs.Tab(Kind.WEREWOLF, "SURVIVALIST"), new StudioTabs.Tab(Kind.MIMICRY, ""), new StudioTabs.Tab(Kind.VAMPIRE, ""), new StudioTabs.Tab(Kind.FACE, ""));

    @Test
    void theFormsListHasEveryFormOwnedAndNotVampirism() {
        var rows = GalleryModel.formRows(ALL);
        assertEquals(List.of("human", "true", "werewolf_beast", "werewolf_survivalist", "mimicry", "face"), rows.stream().map(GalleryModel.FormRow::key).toList());
        assertEquals(new StudioTabs.Tab(Kind.WEREWOLF, "BEAST"), rows.get(2).tab());
    }

    @Test
    void aPlainHumanHasHumanTrueAndFaceFitOnlyWhenTheRaceFormsPartIsThere() {
        var rows = GalleryModel.formRows(List.of(new StudioTabs.Tab(Kind.FACE, "")));
        assertEquals(List.of("face"), rows.stream().map(GalleryModel.FormRow::key).toList());
    }

    @Test
    void groupTabsAreYourRaceAlwaysAndTheModsWhenTheyAreThere() {
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true), new GalleryModel.GroupTab(GalleryModel.Group.VAMPIRISM, true),
                new GalleryModel.GroupTab(GalleryModel.Group.WEREWOLVES, true)), GalleryModel.groups(ALL, true, true));
        var plain = List.of(new StudioTabs.Tab(Kind.HUMAN, ""), new StudioTabs.Tab(Kind.TRUE, ""), new StudioTabs.Tab(Kind.FACE, ""));
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true), new GalleryModel.GroupTab(GalleryModel.Group.VAMPIRISM, false),
                new GalleryModel.GroupTab(GalleryModel.Group.WEREWOLVES, false)), GalleryModel.groups(plain, true, true));
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true)), GalleryModel.groups(plain, false, false));
    }

    @Test
    void onlyTheRaceGroupHasSlotTabs() {
        assertEquals(List.of(Slot.HORNS, Slot.TAIL), GalleryModel.slotTabs(GalleryModel.Group.RACE, Set.of(Slot.TAIL, Slot.HORNS)));
        assertEquals(List.of(), GalleryModel.slotTabs(GalleryModel.Group.VAMPIRISM, Set.of(Slot.TAIL, Slot.HORNS)));
        assertEquals(List.of(), GalleryModel.slotTabs(GalleryModel.Group.WEREWOLVES, Set.of(Slot.TAIL)));
    }

    @Test
    void slotsFollowEnumOrder() {
        assertEquals(List.of(Slot.HORNS, Slot.TAIL), GalleryModel.slots(Set.of(Slot.TAIL, Slot.HORNS)));
    }

    @Test
    void valueLabels() {
        assertEquals("race", GalleryModel.valueLabel(SlotChoice.DEFAULT));
        assertEquals("none", GalleryModel.valueLabel(new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false)));
        assertEquals("piece", GalleryModel.valueLabel(new SlotChoice(Optional.of(List.of("tusks")), -1, 0, 0, 100, false)));
        assertEquals("mixed", GalleryModel.valueLabel(new SlotChoice(Optional.of(List.of("tusks", "mandibles")), -1, 0, 0, 100, false)));
    }

    @Test
    void everyPieceAndSlotHasAName() throws Exception {
        String lang;
        try (var in = GalleryModelTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (String piece : net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.ALL) {
            assertTrue(lang.contains("\"supernaturalbloodlines.raceform.piece." + piece + "\""), "no name for piece " + piece);
        }
        for (Slot slot : Slot.values()) {
            assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.slot." + slot.key() + "\""), "no name for slot " + slot);
        }
    }

    @Test
    void raceInSlotInHumanFormKeepsOnlyCatchesUnlessHumanBodied() {
        List<String> race = List.of("tusks", "mandibles", "horns_large");
        assertEquals(List.of("tusks"), GalleryModel.raceInSlot(Slot.MOUTH, race, true, false));
        assertEquals(List.of("tusks", "mandibles"), GalleryModel.raceInSlot(Slot.MOUTH, race, true, true));
        assertEquals(List.of("tusks", "mandibles"), GalleryModel.raceInSlot(Slot.MOUTH, race, false, false));
        assertTrue(GalleryModel.raceInSlot(Slot.HORNS, race, true, false).isEmpty());
        assertFalse(GalleryModel.raceInSlot(Slot.HORNS, race, false, false).isEmpty());
    }
}
