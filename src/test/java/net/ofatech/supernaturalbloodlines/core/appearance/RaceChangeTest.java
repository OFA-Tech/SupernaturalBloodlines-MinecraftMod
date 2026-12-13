package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import org.junit.jupiter.api.Test;

class RaceChangeTest {
    private static final List<String> LIZARD_TREE = List.of("tensura:lizardman", "tensura:dragonewt", "tensura:true_dragonewt", "mysticism:dragonoid");

    private static SlotChoice wear(String piece) {
        return new SlotChoice(Optional.of(List.of(piece)), -1, 0, 0, 100, false);
    }

    @Test
    void aRaceOutsideTheTreeWipes() {
        assertTrue(RaceChange.wipes("tensura:lizardman", "tensura:goblin", LIZARD_TREE));
    }

    @Test
    void anEvolutionInsideTheTreeKeepsEverything() {
        assertFalse(RaceChange.wipes("tensura:lizardman", "tensura:dragonewt", LIZARD_TREE));
        assertFalse(RaceChange.wipes("tensura:lizardman", "tensura:true_dragonewt", LIZARD_TREE));
        assertFalse(RaceChange.wipes("tensura:lizardman", "mysticism:dragonoid", LIZARD_TREE), "a merged race is in the tree");
    }

    @Test
    void sameRaceOrFirstRaceDoesNot() {
        assertFalse(RaceChange.wipes("tensura:elf", "tensura:elf", List.of()));
        assertFalse(RaceChange.wipes(null, "tensura:human", List.of()));
        assertFalse(RaceChange.wipes("tensura:human", null, List.of()));
    }

    @Test
    void aWipeKeepsOnlyWhatTheNewTreeOffers() {
        LookChoices now = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, wear("horns_large")).with(Form.HUMAN, Slot.WINGS, wear("wings_leather"))
                .with(Form.HUMAN, Slot.HAIR, wear("hair_crimson")).with(Form.TRUE, Slot.TAIL, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
        LookChoices kept = RaceChange.kept(now, List.of("horns_large", "ears_pointed"));
        assertEquals(wear("horns_large"), kept.of(Form.HUMAN).of(Slot.HORNS));
        assertEquals(wear("hair_crimson"), kept.of(Form.HUMAN).of(Slot.HAIR), "a hair colour is offered to every race");
        assertFalse(kept.of(Form.HUMAN).slots().containsKey(Slot.WINGS), "wings the new tree does not offer stayed");
        assertTrue(kept.of(Form.TRUE).slots().isEmpty(), "a None went with the old race");
        assertEquals(new HiddenPieces(Set.of("horns_large")), RaceChange.kept(new HiddenPieces(Set.of("horns_large", "tail_fox")), List.of("horns_large")));
    }

    @Test
    void keptChoicesLieOverTheNewDefaults() {
        LookChoices base = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, wear("horns_small")).with(Form.HUMAN, Slot.EARS, wear("ears_pointed"));
        LookChoices out = RaceChange.over(base, LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, wear("horns_large")));
        assertEquals(wear("horns_large"), out.of(Form.HUMAN).of(Slot.HORNS));
        assertEquals(wear("ears_pointed"), out.of(Form.HUMAN).of(Slot.EARS));
    }
}
