package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import org.junit.jupiter.api.Test;

/**
 * Owner rule #1925 (2026-12-14): the Natural tile (the skin's own eyes, iris and sclera from the palette) replaces Round eyes, Coloured iris and Lined eyes; the
 * Supernatural tile wears the flare look always. Saved looks move to Natural in the same colours, so nobody's look changes (#1869).
 */
class NaturalEyesTest {
    private static SlotChoice eyes(String... pieces) {
        return new SlotChoice(Optional.of(List.of(pieces)), -1, 0, 0, 100, false, -1);
    }

    private static int rgb(int argb) {
        return argb & 0xFFFFFF;
    }

    /** Owner 2026-12-14: Lined eyes and Diablo's eyes stay their own pieces, so their looks stay exact (#1869). */
    @Test
    void theOldColourTypesAreReplacedButLinedAndDiabloStay() {
        for (String old : ColourGroups.of("crimson_eyes").orElseThrow().members()) {
            assertEquals(!old.startsWith("diablo_"), NaturalEyes.replaced(old), old);
        }
        assertTrue(NaturalEyes.replaced("gold_eyes"));
        for (String kept : List.of("gold_rim", "diablo_eyes", "diablo_slit", "gold_bright", "milim_eyes_slit", "extra_eyes", "wolf_eyes", "kakugan", NaturalEyes.NATURAL, NaturalEyes.SUPERNATURAL)) {
            assertFalse(NaturalEyes.replaced(kept), kept);
        }
    }

    @Test
    void aSavedOldTypeBecomesNaturalInItsOwnColours() {
        SlotChoice crimson = NaturalEyes.migrate(eyes("crimson_eyes"));
        assertEquals(Optional.of(List.of(NaturalEyes.NATURAL)), crimson.pieces());
        assertEquals(SlotChoice.custom(0xce1837), crimson.tint());
        assertEquals(SlotChoice.custom(0xf7f0ed), crimson.sclera());
        // Coloured iris paints no sclera: the sclera stays the skin's own
        SlotChoice gold = NaturalEyes.migrate(eyes("gold_eyes"));
        assertEquals(SlotChoice.custom(0xE6B422), gold.tint());
        assertEquals(SlotChoice.SKIN_COLOUR, gold.sclera());
        assertEquals(eyes("gold_rim"), NaturalEyes.migrate(eyes("gold_rim")));
        assertEquals(eyes("diablo_slit"), NaturalEyes.migrate(eyes("diablo_slit")));
        // the player's own colours are kept; a palette index (which an eye piece never drew) becomes the piece's colour
        SlotChoice own = NaturalEyes.migrate(eyes("souka_eyes").withTint(SlotChoice.custom(0x123456)).withSclera(SlotChoice.SKIN_COLOUR));
        assertEquals(SlotChoice.custom(0x123456), own.tint());
        assertEquals(SlotChoice.SKIN_COLOUR, own.sclera());
        assertEquals(SlotChoice.custom(0x3fae4c), NaturalEyes.migrate(eyes("souka_eyes").withTint(2)).tint());
        // the other pieces of the slot stay, in their places
        assertEquals(Optional.of(List.of(NaturalEyes.NATURAL, "extra_eyes")), NaturalEyes.migrate(eyes("violet_eyes", "extra_eyes", "rose_eyes")).pieces());
    }

    @Test
    void anythingElseIsLeftAlone() {
        for (SlotChoice c : List.of(SlotChoice.DEFAULT, eyes(), eyes("wolf_eyes"), eyes("extra_eyes", "kakugan"), eyes(NaturalEyes.NATURAL).withTint(SlotChoice.custom(1)),
                eyes(NaturalEyes.SUPERNATURAL))) {
            assertEquals(c, NaturalEyes.migrate(c));
        }
    }

    /** The faces the scan paints on: Steve's, eyes two rows tall, one-pixel eyes, a sclera inside, eyes high. (An iris that fills its eye is listed apart below.) */
    private static final List<FaceMap> FACES = List.of(FaceMap.STEVE,
            face(new FaceMap.Eyes(true, 4, 1, 5, 2, -1, 1, 5, -1, 1)),
            face(new FaceMap.Eyes(true, 4, 1, 5, 1, -1, 1, 5, -1, 1)),
            face(new FaceMap.Eyes(true, 4, 1, 5, 2, 2, 1, 5, 6, 1)),
            face(new FaceMap.Eyes(true, 1, 0, 6, 2, 0, 1, 6, 7, 2)));

    private static FaceMap face(FaceMap.Eyes eyes) {
        return new FaceMap(eyes, new FaceMap.Mouth(true, 6, 3, 4), Optional.empty(), 1, 0xFFC69679, false, false, 0L);
    }

    /** #1869: Natural in a migrated type's colours paints the pixels that type painted, on every face. */
    @Test
    void naturalInTheOldColoursPaintsWhatTheOldTypePainted() {
        List<String> differ = new ArrayList<>();
        List<String> old = new ArrayList<>(ColourGroups.of("crimson_eyes").orElseThrow().members());
        old.removeIf(p -> !NaturalEyes.replaced(p));
        old.add("gold_eyes");
        for (String piece : old) {
            SlotChoice moved = NaturalEyes.migrate(eyes(piece));
            for (FaceMap map : FACES) {
                int[] want = FaceMask.paint(piece, map, false);
                int[] have = FaceMask.recolour(NaturalEyes.NATURAL, map, false, colour(moved.tint()), colour(moved.sclera()), -1);
                if (!java.util.Arrays.equals(want, have)) {
                    differ.add(piece);
                    break;
                }
            }
        }
        assertEquals(List.of(), differ, "old types Natural does not redraw pixel for pixel");
    }

    private static int colour(int value) {
        return SlotChoice.isCustom(value) ? value & 0xFFFFFF : value;
    }

    @Test
    void naturalInTheSkinsColoursPaintsNothing() {
        for (int value : new int[] {-1, SlotChoice.SKIN_COLOUR}) {
            assertArrayEquals(new int[64 * 64], FaceMask.recolour(NaturalEyes.NATURAL, FaceMap.STEVE, false, value, value, -1));
        }
        assertArrayEquals(new int[64 * 64], FaceMask.paint(NaturalEyes.SUPERNATURAL, FaceMap.STEVE, false));
    }

    /** The migration runs where every look is read (disk, presets and the wire clean what they read), and a second read changes nothing. */
    @Test
    void aSavedLookRoundTripsToNatural() {
        LookChoices saved = LookChoices.EMPTY.with(Form.HUMAN, Slot.EYES, eyes("rose_eyes", "extra_eyes")).with(Form.TRUE, Slot.EYES, eyes("gold_eyes"))
                .with(Form.TRUE, Slot.HORNS, eyes("horns_small"));
        var json = LookChoices.CODEC.encodeStart(JsonOps.INSTANCE, saved).getOrThrow();
        LookChoices read = LookChoices.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(Optional.of(List.of(NaturalEyes.NATURAL, "extra_eyes")), read.of(Form.HUMAN).of(Slot.EYES).pieces());
        assertEquals(SlotChoice.custom(0xef6e94), read.of(Form.HUMAN).of(Slot.EYES).tint());
        assertEquals(Optional.of(List.of(NaturalEyes.NATURAL)), read.of(Form.TRUE).of(Slot.EYES).pieces());
        assertEquals(Optional.of(List.of("horns_small")), read.of(Form.TRUE).of(Slot.HORNS).pieces());
        var again = LookChoices.CODEC.parse(JsonOps.INSTANCE, LookChoices.CODEC.encodeStart(JsonOps.INSTANCE, read).getOrThrow()).getOrThrow();
        assertEquals(read, again);
        // a preset carries its looks through the same codec
        var preset = new LookPreset("Old", java.util.Set.of(), Optional.empty(), java.util.Map.of(), Optional.empty(), FaceFit.AUTO, saved, Optional.empty());
        var back = LookPreset.CODEC.parse(JsonOps.INSTANCE, LookPreset.CODEC.encodeStart(JsonOps.INSTANCE, preset).getOrThrow()).getOrThrow();
        assertEquals(read, back.looks());
    }

    /** A race whose default is an old type (the Ogre's crimson eyes) resets to Natural in that colour, and its starred tile is Natural. */
    @Test
    void aRaceDefaultOfAnOldTypeIsNatural() {
        SlotChoice reset = ShowLooks.reset(LookChoices.EMPTY, "tensura:ogre", Form.TRUE).of(Form.TRUE).of(Slot.EYES);
        assertEquals(Optional.of(List.of(NaturalEyes.NATURAL)), reset.pieces());
        assertEquals(SlotChoice.custom(0xce1837), reset.tint());
        assertEquals(NaturalEyes.NATURAL, ShowLooks.star("tensura:ogre", Form.TRUE, Slot.EYES));
    }

    /** Owner 2026-12-14: a werewolf-like's Natural has a Rank swatch: Natural stays, the iris is the rank's colour while calm; the flare is as before. */
    @Test
    void naturalWithTheRankSwatch() {
        SlotChoice rank = eyes(NaturalEyes.NATURAL).withTint(SlotChoice.RANK).withSclera(SlotChoice.custom(0xF0A0C0));
        assertEquals(rank, rank.cleaned(Slot.EYES), "the server keeps Rank in Eyes");
        assertEquals(-1, new SlotChoice(Optional.empty(), SlotChoice.RANK, 0, 0, 100, false).cleaned(Slot.HORNS).tint(), "Rank is an Eyes value only");
        assertTrue(NaturalEyes.rank(rank));
        assertFalse(NaturalEyes.rank(eyes(NaturalEyes.NATURAL)) || NaturalEyes.rank(eyes("milim_eyes_slit").withTint(SlotChoice.RANK)));
        // calm: the hybrid's own eye draw paints the rank iris (not the tile's bare skin), the sclera as picked
        assertFalse(EyeLight.hybridUsesGalleryEyes(rank, false));
        assertTrue(EyeLight.hybridUsesGalleryEyes(eyes(NaturalEyes.NATURAL), false));
        assertEquals(new EyeLight.Eyes(-1, 0xF0A0C0, false), EyeLight.now(EyeLight.Kind.HYBRID, NaturalEyes.calmIris(rank), 0xF0A0C0, false, false, false, NaturalEyes.out(rank, false)));
        assertEquals(new EyeLight.Eyes(-1, -1, true), EyeLight.now(EyeLight.Kind.HYBRID, NaturalEyes.calmIris(rank), 0xF0A0C0, false, false, false, NaturalEyes.out(rank, true)), "the flare as before");
        // only a werewolf-like is offered Rank: a werewolf, a hybrid kind; not a pure vampire
        assertTrue(NaturalEyes.rankSwatch(EyeLight.Kind.WOLF) && NaturalEyes.rankSwatch(EyeLight.Kind.HYBRID));
        assertFalse(NaturalEyes.rankSwatch(EyeLight.Kind.VAMPIRE) || NaturalEyes.rankSwatch(EyeLight.Kind.NONE));
    }

    @Test
    void theEyesTilesOfferNaturalToAllAndSupernaturalOnlyToASupernaturalKind() {
        List<String> line = List.of("crimson_eyes", "souka_eyes", "milim_eyes_slit", "gold_eyes", "extra_eyes");
        assertEquals(List.of(NaturalEyes.NATURAL, NaturalEyes.SUPERNATURAL, "milim_eyes_slit", "extra_eyes"), NaturalEyes.offer(line, true));
        assertEquals(List.of(NaturalEyes.NATURAL, "milim_eyes_slit", "extra_eyes"), NaturalEyes.offer(line, false));
        assertEquals(List.of(NaturalEyes.NATURAL), NaturalEyes.offer(List.of(), false));
        // Lined eyes and Diablo's eyes stay tiles where the tree offers them; Diablo's carry the show character's star
        assertEquals(List.of(NaturalEyes.NATURAL, "diablo_eyes", "gold_rim"), NaturalEyes.offer(List.of("crimson_eyes", "diablo_eyes", "gold_rim"), false));
        assertTrue(ShowLooks.starred("diablo_eyes") && ShowLooks.starred("diablo_slit"));
        assertFalse(ShowLooks.starred("gold_rim") || ShowLooks.starred(NaturalEyes.NATURAL));
    }

    /** The Supernatural tile is the flare's look worn always (#1925); the flare overrides every tile (#1883), and calm gives the tile back. */
    @Test
    void supernaturalIsTheFlareLookWornAlways() {
        SlotChoice worn = eyes(NaturalEyes.SUPERNATURAL).withTint(SlotChoice.custom(0x2FA8A0)).withSclera(SlotChoice.custom(0xF0A0C0));
        assertTrue(NaturalEyes.supernatural(worn));
        assertFalse(NaturalEyes.supernatural(eyes(NaturalEyes.NATURAL)) || NaturalEyes.supernatural(SlotChoice.DEFAULT));
        EyeLight.Eyes hybrid = EyeLight.now(EyeLight.Kind.HYBRID, 0x2FA8A0, 0xF0A0C0, false, false, false, NaturalEyes.out(worn, false));
        assertEquals(new EyeLight.Eyes(-1, -1, true), hybrid, "a hybrid: rank iris, dark sclera, glowing");
        EyeLight.Eyes wolf = EyeLight.now(EyeLight.Kind.WOLF, 0x2FA8A0, 0xF0A0C0, false, false, false, NaturalEyes.out(worn, false));
        assertEquals(new EyeLight.Eyes(-1, 0xF0A0C0, true), wolf, "a pure werewolf keeps its sclera");
        EyeLight.Eyes vampire = EyeLight.now(EyeLight.Kind.VAMPIRE, 0x2FA8A0, 0xF0A0C0, false, false, false, NaturalEyes.out(worn, false));
        assertEquals(new EyeLight.Eyes(0x2FA8A0, 0xF0A0C0, true), vampire, "a pure vampire glows in its own colour");
        // Natural: calm shows the picks, a flare overrides it
        SlotChoice natural = eyes(NaturalEyes.NATURAL);
        assertEquals(new EyeLight.Eyes(0x2FA8A0, 0xF0A0C0, false), EyeLight.now(EyeLight.Kind.HYBRID, 0x2FA8A0, 0xF0A0C0, false, false, false, NaturalEyes.out(natural, false)));
        assertEquals(hybrid, EyeLight.now(EyeLight.Kind.HYBRID, 0x2FA8A0, 0xF0A0C0, false, false, false, NaturalEyes.out(natural, true)));
        // a plain human or a hunter: no eye change
        assertEquals(new EyeLight.Eyes(-1, -1, false), EyeLight.now(EyeLight.Kind.NONE, -1, -1, false, false, false, NaturalEyes.out(worn, false)));
    }
}
