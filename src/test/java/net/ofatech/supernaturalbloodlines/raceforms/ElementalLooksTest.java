package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.*;
import net.ofatech.supernaturalbloodlines.core.raceform.*;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.GeometryModels;
import org.junit.jupiter.api.Test;

/** Batch 4E row 17: the elementals' looks (docs/art/canon/RECHECK.md, "Batch 4D-4E", Safe to build). */
class ElementalLooksTest {
    private static final List<String> SPIRIT_TREE = List.of("mysticism:lesser_elemental|spirit", "mysticism:medium_elemental|spirit", "mysticism:greater_elemental|spirit",
            "mysticism:elemental_lord|spirit", "mysticism:majin_lord|spirit", "mysticism:divine_elemental|spirit", "mysticism:divine_majin_elemental|spirit");

    @Test
    void aLesserElementalsTreeIsOfferedEveryElementalBodyAndTheGreatersPieces() {
        var line = SlotOffer.treePieces(SPIRIT_TREE, (id, family) -> List.of(), List.of());
        for (String body : List.of("motes", "motes_violet", "motes_cyan", "motes_ring", "motes_veil", "salamander", "salamander_lean", "salamander_broad", "war_gnome", "war_gnome_crowned",
                "war_gnome_bulwark")) {
            assertTrue(ShowLooks.bodyReached("spirit", "mysticism:lesser_elemental", SPIRIT_TREE, body), body);
        }
        for (Slot slot : List.of(Slot.HEAD, Slot.SKIN, Slot.LOWER, Slot.HORNS, Slot.EARS, Slot.MARKS, Slot.TAIL, Slot.CLAWS, Slot.WINGS)) {
            assertTrue(SlotOffer.variants(slot, line, List.of()).size() >= 3, slot + " has the canon look and two alternatives");
        }
    }

    @Test
    void aGreaterElementalIsOfferedOnlyTheWarGnomeAmongTheBodies() {
        List<String> tree = SPIRIT_TREE.subList(2, SPIRIT_TREE.size());
        assertTrue(ShowLooks.bodyReached("spirit", "mysticism:greater_elemental", tree, "war_gnome"));
        assertFalse(ShowLooks.bodyReached("spirit", "mysticism:greater_elemental", tree, "salamander"), "the Salamander is a medium elemental, below the greater");
        assertFalse(ShowLooks.bodyReached("spirit", "mysticism:greater_elemental", tree, "motes"));
        assertFalse(ShowLooks.bodyReached("dragon", "tensurahorizons:storm_dragon", List.of(), "salamander"), "a body of the spirits is no dragon's");
    }

    @Test
    void theLesserAndGreaterElementalsStartFromTheirRaceRowTheOthersSummonsAreOptions() {
        // the lights are every lesser elemental's and the crest, pale body and curling lower form every greater elemental's (canon); the Salamander, the War Gnome,
        // Ifrit, the Sylphide and Undine are particular summons
        assertEquals(List.of("motes"), SlotOffer.chosenIn(ShowLooks.reset(LookChoices.EMPTY, "mysticism:lesser_elemental", Form.TRUE).of(Form.TRUE), Slot.BODY));
        assertTrue(ShowLooks.reset(LookChoices.EMPTY, "mysticism:medium_elemental", Form.TRUE).isEmpty());
        var greater = ShowLooks.reset(LookChoices.EMPTY, "mysticism:greater_elemental", Form.TRUE).of(Form.TRUE);
        assertEquals(List.of("elemental_crest"), SlotOffer.chosenIn(greater, Slot.HEAD));
        assertEquals(List.of("elemental_body"), SlotOffer.chosenIn(greater, Slot.SKIN));
        assertEquals(List.of("elemental_trail"), SlotOffer.chosenIn(greater, Slot.LOWER));
        assertTrue(greater.of(Slot.AURA).pieces().isPresent() && SlotOffer.chosenIn(greater, Slot.AURA).isEmpty(), "the old flame aura is cleared, not kept");
        for (String piece : ShowLooks.pieces("mysticism:greater_elemental")) {
            assertEquals(!piece.startsWith("elemental_"), ShowLooks.starred(piece), piece + ": the race row is no character's, every summon is");
        }
        for (String body : List.of("salamander", "salamander_lean", "salamander_broad", "war_gnome")) {
            assertTrue(ShowLooks.starred(body), body);
        }
        assertFalse(ShowLooks.starred("motes") || ShowLooks.starred("motes_violet"), "the lesser elemental's lights are the race's, not a character's");
        // a saved look is untouched: only a new player or a Reset gets the defaults
        var saved = LookChoices.EMPTY.with(Form.TRUE, Slot.HORNS, ShowLooks.choice("horns_curved"));
        assertEquals(saved.of(Form.TRUE), ShowLooks.reset(saved, "mysticism:greater_elemental", Form.HUMAN).of(Form.TRUE));
    }

    @Test
    void ranksWithNoConfirmedFeatureGetNothingOfTheirOwn() {
        for (String race : List.of("mysticism:scorchtail_salamander")) {
            assertTrue(ShowLooks.pieces(race).isEmpty(), race);
            assertTrue(ShowLooks.defaults(race, Form.TRUE).isEmpty(), race);
        }
    }

    @Test
    void theAddonLordsAndDjinnHaveTheirOwnDefaultsAndNeverAShowCharactersFeature() {
        // owner 2026-12-12: Mysticism's lords and phantom, Ascension's djinn and SlimeThrone's pixies and wisps have no show canon; the plan's descriptions and the addons' own names guide them
        List<String> races = List.of("mysticism:elemental_lord", "mysticism:majin_lord", "mysticism:divine_elemental", "mysticism:divine_majin_elemental", "mysticism:phantom",
                "ascension:whisper_djinn", "ascension:royal_djinn", "ascension:sovereign_djinn", "ascension:ascended_djinn", "ascension:infinite_djinn", "ascension:omniversal_djinn",
                "ascension:phantom_djinn", "ascension:primordial_djinn", "ascension:trickster_djinn", "ascension:wishbound_djinn",
                "stextras:pixie", "stextras:high_pixie", "stextras:gale_wisp", "stextras:zephyr_wisp", "stextras:divine_wisp", "stextras:wispfolk");
        for (String race : races) {
            assertFalse(ShowLooks.defaults(race, Form.TRUE).isEmpty(), race + " starts from a look of its own");
            assertFalse(ShowLooks.pieces(race).isEmpty(), race);
            for (String piece : ShowLooks.defaults(race, Form.TRUE)) {
                assertFalse(ShowLooks.starred(piece), race + " starts with " + piece + ", a character's feature");
                assertTrue(ShowLooks.pieces(race).contains(piece), race + " is not offered its own default " + piece);
            }
        }
        assertEquals(List.of("pixie"), ShowLooks.defaults("stextras:pixie", Form.TRUE));
        assertEquals(List.of("djinn_tail_whisper"), ShowLooks.defaults("ascension:whisper_djinn", Form.TRUE), "a Whisper djinn wears no crown");
        assertTrue(ShowLooks.defaults("ascension:sovereign_djinn", Form.TRUE).contains("djinn_crown_sovereign"));
        assertTrue(ShowLooks.defaults("ascension:royal_djinn", Form.TRUE).contains("djinn_crown_royal"));
    }

    @Test
    void everyDjinnRankAboveRoyalHasACrownOfItsOwn() {
        List<String> crowns = new java.util.ArrayList<>();
        for (String rank : List.of("royal", "sovereign", "ascended", "infinite", "omniversal", "primordial", "trickster", "wishbound")) {
            List<String> own = ShowLooks.defaults("ascension:" + rank + "_djinn", Form.TRUE).stream().filter(p -> p.startsWith("djinn_crown_")).toList();
            assertEquals(1, own.size(), rank);
            crowns.add(own.getFirst());
        }
        assertEquals(crowns.size(), new java.util.HashSet<>(crowns).size(), "two ranks share a crown: " + crowns);
        assertTrue(ShowLooks.defaults("ascension:whisper_djinn", Form.TRUE).stream().noneMatch(p -> p.startsWith("djinn_crown_")), "a Whisper wears no crown");
    }

    @Test
    void theMysticismPhantomStartsWithoutTheOldLeatherWingsOrCrown() {
        for (String race : List.of("mysticism:phantom", "ascension:phantom_djinn")) {
            var look = ShowLooks.reset(LookChoices.EMPTY, race, Form.TRUE).of(Form.TRUE);
            assertTrue(SlotOffer.chosenIn(look, Slot.WINGS).isEmpty(), race + " still wears wings");
            assertTrue(look.of(Slot.WINGS).pieces().isPresent(), race + ": the wings slot must be cleared, not left to the old look");
            assertTrue(look.of(Slot.HEAD).pieces().isPresent() && SlotOffer.chosenIn(look, Slot.HEAD).isEmpty(), race);
            assertEquals(List.of("phantom_lower"), SlotOffer.chosenIn(look, Slot.LOWER));
        }
    }

    @Test
    void everyNewGreyPieceStartsInItsOwnColourAndNothingRendersGreyByDefault() {
        // grey ramps with a default tint wired (style guide rule 2); the crowns are painted in real colours, so they stay white and have no Colour row
        for (String piece : List.of("phantom_lower", "djinn_aura", "djinn_aura_dense", "elemental_lord_crest", "majin_lord_crest", "divine_elemental_aura", "divine_majin_aura",
                "djinn_tail_whisper", "djinn_tail_royal", "djinn_tail_sovereign", "djinn_tail_ascended", "djinn_tail_infinite", "djinn_tail_omniversal", "djinn_tail_primordial",
                "djinn_tail_trickster", "djinn_tail_wishbound")) {
            int tint = net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels.defaultTint(piece);
            int r = tint >> 16 & 255, g = tint >> 8 & 255, b = tint & 255;
            assertTrue(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) >= 24, piece + " would render grey: tint " + Integer.toHexString(tint));
            assertEquals(tint & 0xFFFFFF, ShowData.get().pieces().get(piece).palette().getFirst() & 0xFFFFFF, piece + ": the first swatch is not its default tint");
            assertFalse(PieceNames.PAINTED_PIECES.contains(piece), piece);
        }
        for (String crown : List.of("djinn_crown_royal", "djinn_crown_sovereign", "djinn_crown_ascended", "djinn_crown_infinite", "djinn_crown_omniversal", "djinn_crown_primordial", "djinn_crown_trickster", "djinn_crown_wishbound")) {
            assertTrue(PieceNames.PAINTED_PIECES.contains(crown), crown);
            assertEquals(0xFFFFFF, net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels.defaultTint(crown) & 0xFFFFFF, crown);
        }
    }

    @Test
    void theNewLowerFormsReplaceTheLegsAndTheBodiesKeepTheirOwnColours() {
        for (String lower : List.of("elemental_trail", "elemental_trail_coil", "undine_trails", "undine_trails_spray")) {
            assertTrue(PieceNames.replacesLegs(List.of(lower)), lower);
            assertEquals(Slot.LOWER, SlotCatalog.slotOf(lower).orElseThrow());
        }
        assertTrue(PieceNames.OWN_COLOUR_BODIES.containsAll(List.of("motes", "salamander", "war_gnome")));
        assertFalse(PieceNames.OWN_COLOUR_BODIES.contains("wolf_star"), "Ranga's wolf keeps taking its race's tint as before");
        assertTrue(PieceNames.SKIN_TONED.contains("ifrit_ears") && PieceNames.GLOW_PASS.contains("ifrit_embers") && !PieceNames.PAINTED_PIECES.contains("ifrit_embers"),
                "the embers are a grey ramp with a tint (the Colour row stays), drawn once more full bright");
    }

    @Test
    void theBodiesAreWithinTheBoneBudgetAndMoveByName() {
        for (String body : List.of("motes", "motes_ring", "motes_veil", "salamander", "salamander_lean", "salamander_broad", "war_gnome", "war_gnome_crowned", "war_gnome_bulwark")) {
            Geometry g = GeometryModels.load("models", body);
            assertTrue(g.boneNames().size() <= 30, body);
            assertEquals(g.boneNames().size(), java.util.Set.copyOf(g.boneNames()).size(), body + " bone names are unique");
            assertTrue(g.boneNames().contains("held"), body + " has a grip");
        }
        assertTrue(GeometryModels.load("models", "motes").boneNames().containsAll(List.of("hover", "spin")));
        assertTrue(GeometryModels.load("models", "salamander").boneNames().containsAll(List.of("head", "jaw", "strike", "wing_l", "wing_r", "leg_fl", "leg_br", "tail1")));
        assertTrue(GeometryModels.load("models", "war_gnome").boneNames().containsAll(List.of("head", "strike", "leg_fl", "leg_fr", "leg_bl", "leg_br", "leg_fl_low")));
    }

    @Test
    void ifritsMarksFollowTheEyesAndStayOffTheMouth() {
        var fit = FaceMap.STEVE;
        int[] mask = FaceMask.paint("ifrit_marks", fit, false);
        int red = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int p = mask[y * 64 + x];
                if (p == 0) {
                    continue;
                }
                assertTrue(x >= 8 && x < 16 && y >= 8 && y < 16, "on the face");
                var m = fit.mouth();
                assertFalse(y - 8 >= m.row() && x - 8 >= m.x0() && x - 8 <= m.x1(), "never on the mouth");
                if ((p >> 16 & 0xff) > 0xc0) {
                    red++;
                }
            }
        }
        assertEquals(fit.eyes().irisColumns().length * fit.eyes().height(), red, "the eye centres are red");
        int[] lower = FaceMask.paint("ifrit_marks", fit.fitted(new FaceFit(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)), false);
        int top = java.util.stream.IntStream.range(0, mask.length).filter(i -> mask[i] != 0).min().orElseThrow() / 64;
        int lowerTop = java.util.stream.IntStream.range(0, lower.length).filter(i -> lower[i] != 0).min().orElseThrow() / 64;
        assertEquals(top + 1, lowerTop, "an eye-row nudge moves the marks with the eyes");
    }
}
