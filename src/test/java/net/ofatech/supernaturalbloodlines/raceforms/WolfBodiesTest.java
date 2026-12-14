package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

/** Ranga's wolf bodies, the daemons' claws and the Dragonewt's reset, as data. */
class WolfBodiesTest {
    private static final String STAR = "mysticism:tempest_star_wolf";

    private static int bones(List<Geometry.Bone> list) {
        int n = 0;
        for (Geometry.Bone b : list) {
            n += 1 + bones(b.children());
        }
        return n;
    }

    @Test
    void theWolfBodiesHaveAtMostThirtyBonesAndTheBonesTheMotionAndTheGripNeed() throws Exception {
        for (String body : List.of("wolf_tempest", "wolf_star")) {
            try (var in = WolfBodiesTest.class.getResourceAsStream("/assets/supernaturalbloodlines/race_forms/geo/models/" + body + ".json")) {
                Geometry g = Geometry.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                assertTrue(bones(g.mounts().get(0).bones()) <= 30, body + " has too many bones");
                List<String> names = new ArrayList<>();
                collect(g.mounts().get(0).bones(), names);
                assertEquals(names.size(), new java.util.HashSet<>(names).size(), body + " has two bones with one name (the game refuses it)");
                for (String need : List.of("body", "strike", "howl", "neck", "head", "howl_jaw", "ear_l", "ear_r", "held", "leg_fl", "leg_fl_low", "leg_br", "leg_br_low", "tail1", "tail2", "tail3")) {
                    assertTrue(names.contains(need), body + " lacks the bone " + need);
                }
            }
        }
    }

    private static void collect(List<Geometry.Bone> list, List<String> out) {
        for (Geometry.Bone b : list) {
            out.add(b.name());
            collect(b.children(), out);
        }
    }

    @Test
    void theWolfBodiesAreOfferedOnlyToATreeThatReachesTheStarWolfAndDrawnOnlyThen() {
        assertEquals(List.of("wolf_tempest", "wolf_star"), PieceNames.BODY_VARIANTS.get("wolf").subList(0, 2), "Ranga's bodies stay first");
        assertFalse(PieceNames.BODY_FAMILIES_OFFERED.contains("wolf"));
        List<String> direwolf = SlotOffer.treePieces(List.of("mysticism:direwolf|wolf"), (r, f) -> List.of(), List.of());
        assertFalse(direwolf.contains("wolf_star") || direwolf.contains("wolf_tempest"), "a plain direwolf is offered neither");
        List<String> reaching = SlotOffer.treePieces(List.of("mysticism:direwolf|wolf", STAR + "|wolf"), (r, f) -> List.of(), List.of());
        assertEquals(List.of("wolf_tempest", "wolf_star"), SlotOffer.variants(Slot.BODY, reaching, List.of()));
        assertTrue(ShowLooks.bodyReached("wolf", STAR, List.of(), "wolf_star"));
        assertTrue(ShowLooks.bodyReached("wolf", "mysticism:direwolf", List.of("mysticism:direwolf|wolf", STAR + "|wolf"), "wolf_tempest"));
        assertFalse(ShowLooks.bodyReached("wolf", "mysticism:direwolf", List.of(), "wolf_star"), "a left-over choice on a plain direwolf draws the direwolf");
        assertFalse(ShowLooks.bodyReached("wolf", "mysticism:red_fang", List.of("mysticism:red_fang|wolf"), "wolf_star"));
        assertTrue(ShowLooks.bodyReached("slime", "tensura:slime", List.of(), "slime_metal"), "a slime may wear any of its bodies");
    }

    @Test
    void theStarWolfStartsOnItsStarBodyForNewPlayersAndAResetAndNoOtherWolfChanges() {
        assertEquals(List.of("wolf_star"), ShowLooks.defaults(STAR, Form.TRUE));
        assertEquals(List.of(), ShowLooks.defaults(STAR, Form.HUMAN));
        LookChoices reset = ShowLooks.reset(LookChoices.EMPTY, STAR, Form.TRUE);
        assertEquals(List.of("wolf_star"), SlotOffer.chosenIn(reset.of(Form.TRUE), Slot.BODY));
        for (String other : List.of("mysticism:direwolf", "tensura:direwolf")) {
            assertEquals(List.of(), ShowLooks.defaults(other, Form.TRUE), other);
            assertEquals(LookChoices.EMPTY, ShowLooks.reset(LookChoices.EMPTY, other, Form.TRUE), other + " keeps its look");
        }
    }

    @Test
    void theDaemonClawsAreTheClawsSlotHiddenByDefaultAndWithNoArmourSlotToHideUnder() {
        for (String claws : List.of("daemon_claws", "daemon_claws_long", "daemon_claws_hooked")) {
            assertEquals(Slot.CLAWS, SlotCatalog.slotOf(claws).orElseThrow(), claws);
        }
        assertTrue(Slot.CLAWS.armour().isEmpty(), "nothing to hide the claws under");
        for (String race : List.of("tensura:lesser_daemon", "tensura:greater_daemon", "tensura:arch_daemon", "tensura:daemon_lord", "tensura:devil_lord")) {
            assertEquals(List.of(), ShowLooks.defaults(race, Form.HUMAN), race + " starts with the claws hidden");
            assertEquals(List.of(), ShowLooks.defaults(race, Form.TRUE), race);
            assertEquals(List.of("diablo_claws", "diablo_gauntlet", "daemon_claws", "daemon_claws_long", "daemon_claws_hooked"), ShowLooks.show("daemon", Slot.CLAWS));
            var tree = SlotOffer.treePieces(List.of(race + "|daemon"), (r, f) -> List.of(), List.of());
            assertEquals(ShowLooks.show("daemon", Slot.CLAWS), SlotOffer.variants(Slot.CLAWS, tree, List.of()));
            assertEquals(List.of("diablo_eyes", "diablo_slit", "diablo_glow"), SlotOffer.variants(Slot.EYES, tree, List.of()));
            assertEquals(List.of("diablo_wings", "diablo_wings_violet", "diablo_wings_swept"), SlotOffer.variants(Slot.WINGS, tree, List.of()));
            assertTrue(SlotOffer.variants(Slot.HORNS, tree, List.of()).isEmpty());
        }
        assertEquals(List.of(), SlotOffer.variants(Slot.CLAWS, SlotOffer.treePieces(List.of("tensura:human|"), (r, f) -> List.of(), List.of()), List.of()), "nobody else is offered them");
    }

    @Test
    void dragonewtBodiesAreOptInForOldLooksAndKeepSeparateParts() {
        for (String race : List.of("tensura:dragonewt", "tensura:true_dragonewt")) {
            LookChoices saved = LookChoices.EMPTY.with(Form.HUMAN, Slot.TAIL, ShowLooks.choice("tail_lizard")).with(Form.HUMAN, Slot.SKIN, SlotChoiceNone.NONE);
            LookChoices reset = ShowLooks.reset(saved, race, Form.HUMAN);
            assertTrue(ShowLooks.oneFormBody(race, SlotOffer.chosenIn(saved.of(Form.HUMAN), Slot.BODY)).isEmpty());
            assertEquals(List.of("souka_horns"), SlotOffer.chosenIn(ShowLooks.pickBody(saved, race, ShowLooks.choice("dnewt_humanoid")).of(Form.HUMAN), Slot.HORNS));
            assertEquals("dnewt_draconic", ShowLooks.oneFormBody(race, SlotOffer.chosenIn(reset.of(Form.HUMAN), Slot.BODY)).orElseThrow());
            assertEquals("dnewt_horns_swept", ShowLooks.oneFormPart("dnewt_draconic", reset.of(Form.TRUE), Slot.HORNS));
            assertTrue(ShowLooks.oneFormVisible("dnewt_draconic", "wing_dnewt_bat_l", reset.of(Form.TRUE)));
            assertFalse(ShowLooks.oneFormVisible("dnewt_draconic", "wing_dnewt_small_l", reset.of(Form.TRUE)));
            var human = reset.with(Form.TRUE, Slot.WINGS, ShowLooks.choice("wing_dnewt_small"))
                    .with(Form.HUMAN, Slot.BODY, ShowLooks.choice("dnewt_humanoid"));
            assertTrue(ShowLooks.oneFormBody(race, SlotOffer.chosenIn(human.of(Form.HUMAN), Slot.BODY)).isEmpty());
            for (Slot clear : List.of(Slot.TAIL, Slot.SKIN, Slot.HEAD)) {
                assertEquals(java.util.Optional.of(List.of()), human.of(Form.HUMAN).of(clear).pieces());
            }
            assertEquals(List.of("souka_horns"), SlotOffer.chosenIn(human.of(Form.HUMAN), Slot.HORNS));
            assertEquals(List.of("souka_wings"), SlotOffer.chosenIn(human.of(Form.HUMAN), Slot.WINGS));
            // #1925: Souka's green eyes are the Natural tile in her green
            assertEquals(List.of(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL), SlotOffer.chosenIn(human.of(Form.HUMAN), Slot.EYES));
            assertEquals(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0x3fae4c), human.of(Form.HUMAN).of(Slot.EYES).tint());
            assertTrue(ShowLooks.oneFormVisible("dnewt_draconic", "wing_dnewt_small_l", human.of(Form.TRUE)));
            for (String body : List.of("dnewt_draconic", "dnewt_humanoid")) {
                assertTrue(ShowLooks.bodyReached("evolved", race, List.of(), body));
                assertFalse(ShowLooks.bodyReached("lizardman", "tensura:lizardman", List.of(race + "|evolved"), body));
            }
        }
    }

    @Test
    void anotherClientDrawsTheBodyFromOnlyTheSyncedRaceFamilyAndAppearanceSoItAgreesWithTheOwner() {
        // the owner's gallery offers the body from their evolution tree (which only they receive); the server saves it only when the same rule passes
        List<String> tree = List.of("mysticism:direwolf|wolf", "mysticism:star_wolf|wolf", STAR + "|wolf");
        assertTrue(ShowLooks.bodyReached("wolf", "mysticism:star_wolf", tree, "wolf_tempest"), "the owner is offered Ranga's wolf");
        assertFalse(ShowLooks.bodyReached("wolf", "mysticism:star_wolf", List.of(), "wolf_tempest"), "a tree the server does not know offers nothing");
        // an observer has the family and the synced look and nothing else (no tree): the saved choice is all they need
        List<String> synced = SlotOffer.chosenIn(LookChoices.EMPTY.with(Form.TRUE, Slot.BODY, ShowLooks.choice("wolf_tempest")).of(Form.TRUE), Slot.BODY);
        assertEquals(java.util.Optional.of("wolf_tempest"), ShowLooks.drawnBody("wolf", synced), "the observer draws Ranga's wolf, like the owner");
        assertEquals(java.util.Optional.empty(), ShowLooks.drawnBody("lizardman", synced), "another family has no such body");
        assertEquals(java.util.Optional.empty(), ShowLooks.drawnBody("wolf", List.of()), "nothing chosen is the race's own wolf");
    }
    /** A choice of "None" for a slot: an empty piece list. */
    private static final class SlotChoiceNone {
        static final net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice NONE = new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(java.util.Optional.of(List.of()), 0, 0, 0, 100, false);
    }
}
