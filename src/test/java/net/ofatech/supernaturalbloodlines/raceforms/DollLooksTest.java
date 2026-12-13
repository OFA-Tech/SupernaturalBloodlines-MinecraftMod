package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import org.junit.jupiter.api.Test;

/** The magisteel dolls: each stage of the line is drawn differently, the chaos dolls are dark metal against the arch doll's bright magisteel, and the pieces keep to the style guide's ramp. */
class DollLooksTest {
    private static final String[] LINE = {"greater_doll", "arch_doll", "daemon_doll", "devil_doll", "chaos_doll", "chaos_metalloid"};
    private static final Path ASSETS = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines");

    private static List<PieceRef> pieces(String doll) throws Exception {
        return LookAssets.parse(LooksJsonTest.looks()).families().get("doll").of("mysticism:" + doll).pieces();
    }

    private static Geometry geometry(String piece) throws Exception {
        return Geometry.parse(Files.readString(ASSETS.resolve("race_forms/geo/pieces/" + piece + ".json"), StandardCharsets.UTF_8));
    }

    /** The colour a doll's piece is drawn in: the race's own tint, else the piece's. */
    private static int colour(String doll, String piece) throws Exception {
        PieceRef ref = pieces(doll).stream().filter(p -> p.name().equals(piece)).findFirst().orElseThrow(() -> new AssertionError(doll + " does not wear " + piece));
        return ref.tint() == Tint.NONE ? geometry(piece).tint() : ref.tint();
    }

    private static double brightness(int rgb) {
        return (0.299 * (rgb >> 16 & 0xff) + 0.587 * (rgb >> 8 & 0xff) + 0.114 * (rgb & 0xff)) / 255.0;
    }

    private static boolean wears(String doll, String piece) throws Exception {
        return pieces(doll).stream().anyMatch(p -> p.name().equals(piece));
    }

    @Test
    void everyDollNamesRealPiecesAndNoTwoDollsLookAlike() throws Exception {
        Set<List<String>> seen = new HashSet<>();
        for (String doll : LINE) {
            List<PieceRef> list = pieces(doll);
            assertTrue(PieceNames.ALL.containsAll(list.stream().map(PieceRef::name).toList()), doll + " names a piece that does not exist");
            assertEquals(list.size(), list.stream().map(PieceRef::name).distinct().count(), doll + " wears a piece twice");
            for (Slot slot : Slot.values()) {
                long inSlot = list.stream().filter(p -> SlotCatalog.slotOf(p.name()).orElse(null) == slot).count();
                assertTrue(inSlot <= SlotCatalog.MAX_PIECES, doll + " wears " + inSlot + " pieces in " + slot);
            }
            assertTrue(seen.add(list.stream().map(p -> p.name() + ":" + p.tint()).toList()), doll + " is drawn like another doll");
        }
    }

    @Test
    void theChaosDollsAreDarkMetalAndTheArchDollBrightMagisteel() throws Exception {
        double arch = brightness(colour("arch_doll", "metal_overlay"));
        double chaos = brightness(colour("chaos_doll", "metal_overlay"));
        double metalloid = brightness(colour("chaos_metalloid", "metal_overlay"));
        assertTrue(arch > 0.7, "the arch doll's magisteel is bright: " + arch);
        assertTrue(chaos < 0.45, "the chaos doll's metal is dark: " + chaos);
        assertTrue(arch - chaos > 0.3, "chaos and arch are far apart: " + (arch - chaos));
        assertTrue(metalloid < chaos, "the metalloid is darker than the chaos doll it came from");
        assertTrue(brightness(colour("chaos_metalloid", "doll_joints")) < brightness(colour("arch_doll", "doll_joints")));
    }

    @Test
    void theLineClimbsFromPlainMetalToInlayAndSpurs() throws Exception {
        assertFalse(wears("greater_doll", "doll_veins"), "the Greater Doll is plain");
        assertFalse(wears("greater_doll", "doll_spikes"));
        Set<Integer> inlays = new HashSet<>();
        for (String doll : List.of("arch_doll", "daemon_doll", "devil_doll", "chaos_doll", "chaos_metalloid")) {
            assertTrue(wears(doll, "doll_veins"), doll + " has the glowing seams");
            assertTrue(inlays.add(colour(doll, "doll_veins")), doll + " has the same inlay colour as another doll");
        }
        for (String doll : List.of("arch_doll", "daemon_doll", "devil_doll")) {
            assertFalse(wears(doll, "doll_spikes"), doll + " is smooth");
        }
        for (String doll : List.of("chaos_doll", "chaos_metalloid")) {
            assertTrue(wears(doll, "doll_spikes"), doll + " carries the chaos spurs");
        }
        Set<String> glowing = new HashSet<>();
        for (String piece : List.of("doll_veins", "doll_spikes", "doll_joints", "metal_overlay")) {
            if (geometry(piece).glow()) {
                glowing.add(piece);
            }
        }
        assertEquals(Set.of("doll_veins"), glowing, "only the inlay glows");
    }

    /** Every Skin tile that is a doll piece, picked alone, still draws the plating under it: the seams, spurs and joints never float over the bare player. */
    @Test
    void noSkinTileDrawsTheSeamsSpursOrJointsWithoutThePlating() {
        record P(String name, int tint) {
        }
        for (String piece : SlotCatalog.pieces(Slot.SKIN)) {
            var choices = net.ofatech.supernaturalbloodlines.core.appearance.FormChoices.EMPTY.with(Slot.SKIN, net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.choiceFor(
                    new net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.Tile(net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.Kind.PIECE, piece),
                    net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.DEFAULT));
            List<P> drawn = net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks.resolve(List.of(), List.of(new P("metal_overlay", 0x6a5880)), P::name, P::tint, P::new, choices, Set.of(Slot.SKIN));
            Set<String> names = new HashSet<>();
            drawn.forEach(d -> names.add(d.name()));
            if (names.contains("doll_veins") || names.contains("doll_spikes") || names.contains("doll_joints")) {
                assertTrue(names.contains("metal_overlay"), piece + " alone draws " + names + " without the plating");
                assertEquals(0x6a5880, drawn.stream().filter(d -> d.name().equals("metal_overlay")).findFirst().orElseThrow().tint(), piece + " does not keep the race's plating colour");
            }
        }
    }

    /** One ramp of four greys per piece (style guide rule 2): the joints, plating and spurs use exactly these, the inlay four light levels, and nothing is pure black. */
    @Test
    void thePiecesKeepToTheirRamps() throws Exception {
        Set<Integer> ramp = Set.of(98, 152, 205, 255);
        for (String piece : List.of("metal_overlay", "doll_joints", "doll_spikes")) {
            Set<Integer> used = greys(piece);
            assertTrue(ramp.containsAll(used), piece + " paints a grey outside the ramp: " + used);
            assertEquals(ramp, used, piece + " uses all four shades");
        }
        assertEquals(Set.of(140, 175, 225, 255), greys("doll_veins"), "the inlay is a core, its halo, the lines and the faded start of a line");
    }

    private static Set<Integer> greys(String piece) throws Exception {
        java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(ASSETS.resolve("textures/entity/race_forms/pieces/" + piece + ".png").toFile());
        Set<Integer> out = new HashSet<>();
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                if (argb >>> 24 == 0) {
                    continue;
                }
                int r = argb >> 16 & 0xff;
                assertEquals(r, argb >> 8 & 0xff, piece + " is grey");
                assertEquals(r, argb & 0xff, piece + " is grey");
                assertNotEquals(0, r, piece + " has pure black");
                out.add(r);
            }
        }
        return out;
    }
}
