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

    /**
     * Owner 2026-12-13: a werewolf-like colours its own eyes (no eye piece, a Custom iris and sclera). Those colours belong to no race, so a race change keeps them,
     * as it keeps a hair colour; the dev shot of a werewolf entering Werewolves' human form (human, then beastfolk) lost them here.
     */
    /**
     * Natural (#1925) and Supernatural belong to no race: offered to everyone with Eyes (Supernatural to a kind, not a race), so a race change keeps them with their
     * colours and Rank. The werewolf's calm Natural+Rank shot lost it entering Werewolves' human form (a race change).
     */
    @Test
    void aWipeKeepsNaturalAndTheGlowBox() {
        SlotChoice boxed = new SlotChoice(Optional.of(List.of(NaturalEyes.NATURAL, NaturalEyes.FLARE)), SlotChoice.RANK, 0, 0, 100, false);
        SlotChoice noneBoxed = new SlotChoice(Optional.of(List.of(NaturalEyes.FLARE)), -1, 0, 0, 100, false);
        for (SlotChoice eyes : List.of(wear(NaturalEyes.NATURAL).withTint(SlotChoice.RANK).withSclera(SlotChoice.custom(0xF0A0C0)), boxed, noneBoxed)) {
            LookChoices kept = RaceChange.kept(LookChoices.EMPTY.with(Form.HUMAN, Slot.EYES, eyes).with(Form.HUMAN, Slot.HORNS, wear("horns_large")), List.of());
            assertEquals(eyes, kept.of(Form.HUMAN).of(Slot.EYES));
            assertTrue(kept.of(Form.HUMAN).of(Slot.HORNS).isDefault(), "a piece the new tree lacks still goes");
        }
    }

    @Test
    void aWipeKeepsTheColoursOfTheOwnEyes() {
        SlotChoice own = new SlotChoice(Optional.empty(), SlotChoice.custom(0x2FA8A0), 0, 0, 100, false, SlotChoice.custom(0xF0A0C0));
        LookChoices kept = RaceChange.kept(LookChoices.EMPTY.with(Form.HUMAN, Slot.EYES, own), List.of("horns_large"));
        assertEquals(own, kept.of(Form.HUMAN).of(Slot.EYES));
        SlotChoice palette = new SlotChoice(Optional.empty(), 2, 0, 0, 100, false);
        assertTrue(RaceChange.kept(LookChoices.EMPTY.with(Form.HUMAN, Slot.EYES, palette), List.of()).of(Form.HUMAN).slots().isEmpty(),
                "a palette index colours a race's own piece: it goes with the race");
        SlotChoice none = new SlotChoice(Optional.of(List.of()), SlotChoice.custom(0x2FA8A0), 0, 0, 100, false);
        assertTrue(RaceChange.kept(LookChoices.EMPTY.with(Form.HUMAN, Slot.EYES, none), List.of()).of(Form.HUMAN).slots().isEmpty(), "None still goes with the old race");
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
    void theWerewolfFormsPicksSurviveARaceChange() {
        // Werewolves switches the player's race on entering or leaving a form: the Werewolves tab's picks (a None too) stay, the race's own go
        SlotChoice ears = wear("werewolf_ears_pointed");
        SlotChoice none = new SlotChoice(java.util.Optional.of(List.of()), -1, 0, 0, 100, false, -1);
        LookChoices now = LookChoices.EMPTY.with(Form.HUMAN, Slot.WOLF_EARS, ears).with(Form.HUMAN, Slot.WOLF_CLAWS, none).with(Form.HUMAN, Slot.HORNS, wear("horns_large"));
        LookChoices kept = RaceChange.kept(now, List.of());
        assertEquals(ears, kept.of(Form.HUMAN).of(Slot.WOLF_EARS));
        assertEquals(none, kept.of(Form.HUMAN).of(Slot.WOLF_CLAWS));
        assertTrue(kept.of(Form.HUMAN).of(Slot.HORNS).isDefault());
        for (String race : List.of("tensura:human", "tensura:beastfolk")) {
            LookChoices reset = ShowLooks.reset(now, race, Form.HUMAN);
            assertEquals(ears, reset.of(Form.HUMAN).of(Slot.WOLF_EARS));
            assertEquals(none, reset.of(Form.HUMAN).of(Slot.WOLF_CLAWS));
        }
    }

    @Test
    void keptChoicesLieOverTheNewDefaults() {
        LookChoices base = LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, wear("horns_small")).with(Form.HUMAN, Slot.EARS, wear("ears_pointed"));
        LookChoices out = RaceChange.over(base, LookChoices.EMPTY.with(Form.HUMAN, Slot.HORNS, wear("horns_large")));
        assertEquals(wear("horns_large"), out.of(Form.HUMAN).of(Slot.HORNS));
        assertEquals(wear("ears_pointed"), out.of(Form.HUMAN).of(Slot.EARS));
    }
}
