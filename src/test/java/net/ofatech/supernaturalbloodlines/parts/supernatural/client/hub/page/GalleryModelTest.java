package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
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
    void groupTabsAreYourRaceAlwaysAndWerewolvesWhenThere() {
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true), new GalleryModel.GroupTab(GalleryModel.Group.WEREWOLVES, true)), GalleryModel.groups(ALL, true));
        var plain = List.of(new StudioTabs.Tab(Kind.HUMAN, ""), new StudioTabs.Tab(Kind.TRUE, ""), new StudioTabs.Tab(Kind.FACE, ""));
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true), new GalleryModel.GroupTab(GalleryModel.Group.WEREWOLVES, false)), GalleryModel.groups(plain, true));
        assertEquals(List.of(new GalleryModel.GroupTab(GalleryModel.Group.RACE, true)), GalleryModel.groups(plain, false));
    }

    @Test
    void onlyTheRaceGroupHasSlotTabs() {
        assertEquals(List.of(Slot.HORNS, Slot.TAIL), GalleryModel.slotTabs(GalleryModel.Group.RACE, Set.of(Slot.TAIL, Slot.HORNS)));
        assertEquals(List.of(), GalleryModel.slotTabs(GalleryModel.Group.WEREWOLVES, Set.of(Slot.TAIL)));
    }

    /** Werewolves' human form is ours to draw: its slots, and one fang set (a vampire kind's Mouth stays Vampirism's fangs only). */
    @Test
    void theWolfHumanFormOpensItsSlotsWithOneFangSet() {
        assertEquals(Set.of(Slot.EARS, Slot.CLAWS, Slot.MOUTH, Slot.HEAD, Slot.MARKS), GalleryModel.wolfHumanSlots(false));
        assertEquals(Set.of(Slot.EARS, Slot.CLAWS, Slot.HEAD, Slot.MARKS), GalleryModel.wolfHumanSlots(true));
        for (Slot s : GalleryModel.wolfHumanSlots(false)) {
            List<String> tiles = net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.offered(s, false);
            assertEquals(tiles.size(), Set.copyOf(tiles).size(), "no duplicate tile in " + s);
        }
    }

    /** Owner rule: Vampirism's eye styles, glow and fangs live in Your race's Eyes and Mouth, only for a vampire kind; a werewolf gets Eyes for its rank glow. */
    @Test
    void theEyesAndMouthSlotsOpenOnlyForTheKindsThatHaveThem() {
        assertEquals(Set.of(Slot.EYES, Slot.MOUTH), GalleryModel.kindSlots(true, false));
        assertEquals(Set.of(Slot.EYES), GalleryModel.kindSlots(false, true));
        assertEquals(Set.of(), GalleryModel.kindSlots(false, false), "a plain human sees no Vampirism tiles");
        assertEquals(Optional.of(GalleryModel.VampireTab.EYES), GalleryModel.vampireTiles(Slot.EYES, false));
        assertEquals(Optional.of(GalleryModel.VampireTab.FANGS), GalleryModel.vampireTiles(Slot.MOUTH, false));
        assertEquals(Optional.empty(), GalleryModel.vampireTiles(Slot.HORNS, false));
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
    void vampirismHasSevenFangsSixEyeStylesAndOnOrOffGlow() {
        assertEquals(7, GalleryModel.VampireTab.FANGS.tiles());
        assertEquals(6, GalleryModel.VampireTab.EYES.tiles(), "iris, iris and white, iris and dark, white iris, full colour, slit");
        assertEquals(2, GalleryModel.VampireTab.GLOW.tiles());
    }

    /** Owner 2026-12-13: the eye styles encode colour, so Vampirism's eyes are one tile with an iris picker and a sclera picker. */
    @Test
    void vampireEyesAreOneTileWithAnIrisAndAScleraPicker() {
        assertEquals(1, GalleryModel.vampireTileCount(GalleryModel.VampireTab.EYES));
        assertEquals(7, GalleryModel.vampireTileCount(GalleryModel.VampireTab.FANGS));
        for (int stored = 0; stored < 12; stored++) {
            GalleryModel.EyeShade[] s = GalleryModel.vampireShades(stored);
            assertEquals(stored, GalleryModel.vampireStore(s[0], s[1]), "eye " + stored + " survives the pickers: " + s[0] + "/" + s[1]);
        }
        assertEquals(EyeStyleNumbers.IRIS_DARK_OWN, GalleryModel.vampireStore(GalleryModel.EyeShade.COLOUR, GalleryModel.EyeShade.BLACK));
        int whiteIris = GalleryModel.vampirePick(0, true, GalleryModel.EyeShade.WHITE);
        assertEquals(6, whiteIris, "a white iris puts the eye colour in the sclera");
        assertEquals(0, GalleryModel.vampirePick(whiteIris, false, GalleryModel.EyeShade.SKIN), "a skin sclera puts the colour back in the iris");
        assertEquals(8, GalleryModel.vampirePick(0, false, GalleryModel.EyeShade.COLOUR), "colour in both: full");
        assertEquals(9, GalleryModel.vampirePick(8, true, GalleryModel.EyeShade.DARK), "full stays full in the dark colour");
        assertEquals(11, GalleryModel.vampirePick(9, true, GalleryModel.EyeShade.BLACK), "a black iris on the dark colour: the slit");
        assertEquals(0, GalleryModel.vampirePick(0, true, GalleryModel.EyeShade.SKIN), "skin is no iris: nothing changes");
    }

    private static final class EyeStyleNumbers {
        static final int IRIS_DARK_OWN = 4;
    }

    @Test
    void choosingATileChangesOnlyItsOwnPartOfTheLook() {
        var now = new LookPreset.Vampire(2, 0, false);
        assertEquals(new LookPreset.Vampire(4, 0, false), GalleryModel.vampireWith(GalleryModel.VampireTab.FANGS, 4, now));
        assertEquals(new LookPreset.Vampire(2, 2, false), GalleryModel.vampireWith(GalleryModel.VampireTab.EYES, 1, now), "style 1 (iris, white sclera) in the own colour is eye number 2");
        assertEquals(new LookPreset.Vampire(2, 0, true), GalleryModel.vampireWith(GalleryModel.VampireTab.GLOW, 0, now), "tile 0 is On");
        assertEquals(new LookPreset.Vampire(2, 0, false), GalleryModel.vampireWith(GalleryModel.VampireTab.GLOW, 1, new LookPreset.Vampire(2, 0, true)), "tile 1 is Off");
        assertEquals(new LookPreset.Vampire(2, 10, false), GalleryModel.vampireWith(GalleryModel.VampireTab.EYES, 99, now), "a tile past the end is the last one (the slit)");
    }

    @Test
    void aStyleTileKeepsTheChosenColourAndTheColourKeepsTheStyle() {
        var dark = new LookPreset.Vampire(2, 5, false);
        assertEquals(new LookPreset.Vampire(2, 9, false), GalleryModel.vampireWith(GalleryModel.VampireTab.EYES, 4, dark), "full colour, still dark");
        assertEquals(new LookPreset.Vampire(2, 4, true), GalleryModel.vampireColour(false, new LookPreset.Vampire(2, 5, true)), "iris and dark sclera, own colour");
        assertEquals(new LookPreset.Vampire(2, 5, true), GalleryModel.vampireColour(true, new LookPreset.Vampire(2, 4, true)));
        assertEquals(new LookPreset.Vampire(2, 1, false), GalleryModel.vampireColour(true, new LookPreset.Vampire(2, 14, false)), "a number from before the styles is the first style");
    }

    @Test
    void theChosenTileIsTheOneTheVampireWearsNow() {
        var now = new LookPreset.Vampire(2, 5, true);
        assertTrue(GalleryModel.vampireChosen(GalleryModel.VampireTab.FANGS, 2, now));
        assertFalse(GalleryModel.vampireChosen(GalleryModel.VampireTab.FANGS, 3, now));
        assertTrue(GalleryModel.vampireChosen(GalleryModel.VampireTab.EYES, 2, now), "eye number 5 is style 2 in the dark colour");
        assertFalse(GalleryModel.vampireChosen(GalleryModel.VampireTab.EYES, 0, now));
        assertTrue(GalleryModel.vampireChosen(GalleryModel.VampireTab.EYES, 0, new LookPreset.Vampire(2, 15, true)), "a stored number past 11 is the first style");
        assertTrue(GalleryModel.vampireChosen(GalleryModel.VampireTab.GLOW, 0, now));
        assertFalse(GalleryModel.vampireChosen(GalleryModel.VampireTab.GLOW, 1, now));
        assertTrue(GalleryModel.vampireChosen(GalleryModel.VampireTab.GLOW, 1, new LookPreset.Vampire(0, 0, false)));
    }

    @Test
    void everyVampireTabHasAName() throws Exception {
        String lang;
        try (var in = GalleryModelTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (var tab : GalleryModel.VampireTab.values()) {
            assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.vampire." + tab.key() + "\""), "no name for tab " + tab);
        }
        for (var style : net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle.values()) {
            assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.vampire.style." + style.name().toLowerCase(java.util.Locale.ROOT) + "\""), "no name for eye style " + style);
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

    @Test
    void vampirismAndFaceFitPreviewTheHumanForm() {
        var human = net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN;
        var truth = net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE;
        assertEquals(Optional.of(human), GalleryModel.previewForm(true, false, GalleryModel.Group.RACE, truth));
        assertEquals(Optional.of(truth), GalleryModel.previewForm(false, true, GalleryModel.Group.RACE, truth));
        assertEquals(Optional.empty(), GalleryModel.previewForm(false, true, GalleryModel.Group.WEREWOLVES, truth));
        assertEquals(Optional.empty(), GalleryModel.previewForm(false, false, GalleryModel.Group.RACE, truth));
        // a pane with no slot (every slot of a body locked) is headed by the race, never by the Werewolves label it used to fall through to
        assertEquals(GalleryModel.Heading.RACE, GalleryModel.headingOf(false, false, GalleryModel.Group.RACE));
        assertEquals(GalleryModel.Heading.WEREWOLVES, GalleryModel.headingOf(false, false, GalleryModel.Group.WEREWOLVES));
        assertEquals(GalleryModel.Heading.FACE, GalleryModel.headingOf(true, true, GalleryModel.Group.RACE));
        assertEquals(GalleryModel.Heading.MIMICRY, GalleryModel.headingOf(false, true, GalleryModel.Group.WEREWOLVES));
    }

    @Test
    void theHumanFormHasSkinAndGlowAndEachWolfFormHasSkinAndTheShapeOfItsEyes() {
        assertEquals(List.of(GalleryModel.WolfTab.SKIN, GalleryModel.WolfTab.GLOW), GalleryModel.wolfTabs("HUMAN"));
        assertEquals(List.of(GalleryModel.WolfTab.SKIN, GalleryModel.WolfTab.EYES), GalleryModel.wolfTabs("BEAST"));
        assertEquals(GalleryModel.wolfTabs("BEAST"), GalleryModel.wolfTabs("SURVIVALIST"));
        assertEquals(3, GalleryModel.defaultWolfSkins("HUMAN"));
        assertEquals(11, GalleryModel.defaultWolfSkins("BEAST"));
        assertEquals(11, GalleryModel.wolfTiles(GalleryModel.WolfTab.SKIN, 11));
        assertEquals(3, GalleryModel.wolfTiles(GalleryModel.WolfTab.EYES, 11), "small, wide and large: the colour is the rank's");
        assertEquals(2, GalleryModel.wolfTiles(GalleryModel.WolfTab.GLOW, 11));
    }

    @Test
    void choosingAWolfTileChangesOnlyItsOwnThing() {
        var now = new LookPreset.Wolf(2, 5, false);
        assertEquals(new LookPreset.Wolf(7, 5, false), GalleryModel.wolfWith(GalleryModel.WolfTab.SKIN, 7, 11, now));
        assertEquals(new LookPreset.Wolf(2, 4, false), GalleryModel.wolfWith(GalleryModel.WolfTab.EYES, 1, 11, now), "a shape is stored as its gold eye type");
        assertEquals(new LookPreset.Wolf(2, 5, true), GalleryModel.wolfWith(GalleryModel.WolfTab.GLOW, 0, 11, now), "tile 0 is On");
        assertEquals(new LookPreset.Wolf(2, 5, false), GalleryModel.wolfWith(GalleryModel.WolfTab.GLOW, 1, 11, new LookPreset.Wolf(2, 5, true)), "tile 1 is Off");
        assertEquals(new LookPreset.Wolf(2, 2, false), GalleryModel.wolfWith(GalleryModel.WolfTab.EYES, 99, 11, now), "a tile past the end is the last one (large)");
        assertEquals(new LookPreset.Wolf(2, 5, false), GalleryModel.wolfWith(GalleryModel.WolfTab.SKIN, 2, 3, now));
        assertEquals(new LookPreset.Wolf(2, 5, false), GalleryModel.wolfWith(GalleryModel.WolfTab.SKIN, 9, 3, now), "the human form's last skin is 2");
    }

    @Test
    void theWolfTileThePlayerWearsIsTheStarredOne() {
        var now = new LookPreset.Wolf(2, 5, true);
        assertTrue(GalleryModel.wolfChosen(GalleryModel.WolfTab.SKIN, 2, now));
        assertFalse(GalleryModel.wolfChosen(GalleryModel.WolfTab.SKIN, 3, now));
        assertTrue(GalleryModel.wolfChosen(GalleryModel.WolfTab.EYES, 1, now), "eye type 5 is the wide shape (in red)");
        assertFalse(GalleryModel.wolfChosen(GalleryModel.WolfTab.EYES, 0, now));
        assertTrue(GalleryModel.wolfChosen(GalleryModel.WolfTab.GLOW, 0, now));
        assertFalse(GalleryModel.wolfChosen(GalleryModel.WolfTab.GLOW, 1, now));
        assertTrue(GalleryModel.wolfChosen(GalleryModel.WolfTab.GLOW, 1, new LookPreset.Wolf(0, 0, false)));
    }

    @Test
    void aCustomFurColourReplacesEveryNumberedSkinAndIsDrawnOnlyWhereNoPresetIsShown() {
        var now = new LookPreset.Wolf(2, 0, true);
        assertTrue(GalleryModel.wolfSkinChosen(2, now, -1));
        assertFalse(GalleryModel.wolfSkinChosen(3, now, -1));
        assertFalse(GalleryModel.wolfSkinChosen(2, now, 0x336699), "a custom colour is not the numbered skin");
        assertEquals(-1, GalleryModel.furDrawn(GalleryModel.WolfTab.SKIN, true, 0x336699), "a preset under the pointer is drawn as Werewolves draws it");
        assertEquals(0x336699, GalleryModel.furDrawn(GalleryModel.WolfTab.SKIN, false, 0x336699));
        assertEquals(0x336699, GalleryModel.furDrawn(GalleryModel.WolfTab.EYES, true, 0x336699), "the eye tiles keep the player's fur");
    }

    /** Owner 2026-12-13: the star is a badge in the tile's corner, not text before the name; a name wraps to two lines in the tile, else ends in an ellipsis. */
    @Test
    void aTileNameNeverCarriesTheStarAndNeverLeavesTheTile() {
        java.util.function.ToIntFunction<String> six = s -> s.length() * 6;
        var starred = GalleryModel.tileText("Draconic", true, 50, six);
        assertTrue(starred.badge());
        assertEquals(List.of("Draconic"), starred.lines(), "the star no longer pushes the name onto a second line");
        var plain = GalleryModel.tileText("Draconic", false, 50, six);
        assertEquals(starred.lines(), plain.lines(), "a starred and an unstarred tile lay out their name the same");
        var wrapped = GalleryModel.tileText("Green slit eyes", false, 60, six);
        assertEquals(2, wrapped.lines().size());
        var cut = GalleryModel.tileText("Raised violet wings of the dusk", false, 60, six);
        assertEquals(2, cut.lines().size());
        assertTrue(cut.cut(), "too long for two lines: cut, the whole name in the tooltip");
        assertTrue(cut.lines().getLast().endsWith("\u2026"));
        for (var t : List.of(starred, plain, wrapped, cut)) {
            t.lines().forEach(l -> {
                assertTrue(six.applyAsInt(l) <= 60, "line wider than the tile: " + l);
                assertFalse(l.contains("\u2605"), "a star in the name: " + l);
            });
        }
    }

    /** Owner 2026-12-13 (correcting the first "always rank"): a werewolf-like picks its eyes when calm; a hybrid kind has the Iris and Sclera rows, not Vampirism's eye tile. */
    @Test
    void aWerewolfLikeIsARankEyedKindWithoutTheVampireEyeTile() {
        assertTrue(GalleryModel.rankEyes(false, false, true), "a plain werewolf");
        assertTrue(GalleryModel.rankEyes(true, true, false), "a hybrid kind (hybrid, Original hybrid, tribrid)");
        assertFalse(GalleryModel.rankEyes(true, false, false), "a pure vampire chooses its eyes");
        assertFalse(GalleryModel.rankEyes(false, false, false));
        assertEquals(Optional.empty(), GalleryModel.vampireTiles(Slot.EYES, true), "no Vampirism eye tiles: their style and colour are the rank's");
        assertEquals(Optional.of(GalleryModel.VampireTab.FANGS), GalleryModel.vampireTiles(Slot.MOUTH, true), "the fangs stay");
        assertEquals(Optional.of(GalleryModel.VampireTab.EYES), GalleryModel.vampireTiles(Slot.EYES, false));
    }

    /** Owner 2026-12-13: a True Dragonewt wearing its draconic body was headed "Human form". A race with no forms has one form, named after the body it wears. */
    @Test
    void theOneFormOfARaceWithNoFormsIsNamedAfterItsBody() {
        assertEquals(Optional.empty(), GalleryModel.oneFormBody(false, Optional.of("dnewt_draconic")), "a race with forms keeps Human form");
        assertEquals(Optional.of("dnewt_draconic"), GalleryModel.oneFormBody(true, Optional.of("dnewt_draconic")));
        assertEquals(Optional.of(""), GalleryModel.oneFormBody(true, Optional.empty()), "no body picked: the race's own form");
    }

    @Test
    void everyWolfTabAndFormHasAName() throws Exception {
        String lang;
        try (var in = GalleryModelTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (var tab : GalleryModel.WolfTab.values()) {
            assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.wolf.tab." + tab.key() + "\""), "no name for wolf tab " + tab);
        }
        for (String form : List.of("human", "beast", "survivalist")) {
            assertTrue(lang.contains("\"supernaturalbloodlines.studio.gallery.wolf.form." + form + "\""), "no name for wolf form " + form);
        }
    }
}
