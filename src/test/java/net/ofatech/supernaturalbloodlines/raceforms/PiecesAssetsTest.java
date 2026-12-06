package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

/** Every piece has its geometry and its texture of the size the geometry says, no file is left over, and the drawing code names the same pieces. */
class PiecesAssetsTest {
    private static final Path ASSETS = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines");
    private static final Path TEXTURES = ASSETS.resolve("textures/entity/race_forms/pieces");
    private static final Path GEO = ASSETS.resolve("race_forms/geo/pieces");

    static int[] pngSize(Path png) throws Exception {
        byte[] b = Files.readAllBytes(png);
        assertEquals(0x89, b[0] & 0xFF, png.toString());
        int w = ((b[16] & 0xFF) << 24) | ((b[17] & 0xFF) << 16) | ((b[18] & 0xFF) << 8) | (b[19] & 0xFF);
        int h = ((b[20] & 0xFF) << 24) | ((b[21] & 0xFF) << 16) | ((b[22] & 0xFF) << 8) | (b[23] & 0xFF);
        return new int[] {w, h};
    }

    /** The number of different opaque colours: shaded pixel art has many, a placeholder has one or two. */
    static int shades(Path png) throws Exception {
        java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(png.toFile());
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                if (argb >>> 24 > 0) {
                    colours.add(argb);
                }
            }
        }
        return colours.size();
    }

    private static Set<String> stems(Path dir, String ext) throws Exception {
        Set<String> files = new HashSet<>();
        try (var s = Files.list(dir)) {
            s.forEach(p -> files.add(p.getFileName().toString().replace(ext, "")));
        }
        return files;
    }

    @Test
    void everyPieceHasATextureAndNoTextureIsLeftOver() throws Exception {
        for (String name : PieceNames.ALL) {
            assertTrue(Files.isRegularFile(TEXTURES.resolve(name + ".png")), name + ".png is missing");
        }
        assertEquals(Set.copyOf(PieceNames.ALL), stems(TEXTURES, ".png"));
    }

    @Test
    void everyPieceHasGeometryThatParsesAndNoGeometryIsLeftOver() throws Exception {
        for (String name : PieceNames.GEOMETRY) {
            assertTrue(Files.isRegularFile(GEO.resolve(name + ".json")), name + ".json is missing");
        }
        assertEquals(Set.copyOf(PieceNames.GEOMETRY), stems(GEO, ".json"));
    }

    /** A face piece has no model: it is a mask in the skin's own layout, drawn over the player's head, so it can only sit on the face. */
    @Test
    void aFacePieceLightsOnlyPixelsOfTheHeadsFrontFaceInTheSkinLayout() throws Exception {
        assertTrue(PieceNames.ALL.containsAll(PieceNames.FACE));
        for (String name : PieceNames.FACE) {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
            assertEquals(64, img.getWidth(), name);
            assertEquals(64, img.getHeight(), name);
            int lit = 0;
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int argb = img.getRGB(x, y);
                    if ((argb & 0xFFFFFF) != 0) {
                        lit++;
                        assertTrue(x >= 8 && x < 16 && y >= 8 && y < 16, name + " lights (" + x + "," + y + "), outside the front face of the head");
                    }
                }
            }
            assertTrue(lit >= 4, name + " lights nothing");
        }
    }

    @Test
    void theTexturesAreTheSizeTheirGeometrySaysAndNotFlatColour() throws Exception {
        for (String name : PieceNames.GEOMETRY) {
            Geometry g = Geometry.parse(Files.readString(GEO.resolve(name + ".json"), StandardCharsets.UTF_8));
            int[] size = pngSize(TEXTURES.resolve(name + ".png"));
            assertEquals(g.texWidth(), size[0], name + " width");
            assertEquals(g.texHeight(), size[1], name + " height");
            assertTrue(shades(TEXTURES.resolve(name + ".png")) >= 4, name + " is a flat placeholder");
            assertTrue(g.mounts().stream().noneMatch(m -> m.attach().equals("root")), name + " is a piece, it cannot be mounted on the root");
        }
    }

    @Test
    void theBodiesHaveNoLeftOverFiles() throws Exception {
        assertEquals(Set.copyOf(PieceNames.MODELS), stems(ASSETS.resolve("race_forms/geo/models"), ".json"));
        assertEquals(Set.copyOf(PieceNames.MODELS), stems(ASSETS.resolve("textures/entity/race_forms/models"), ".png"));
        for (String name : PieceNames.MODELS) {
            assertTrue(shades(ASSETS.resolve("textures/entity/race_forms/models/" + name + ".png")) >= 12, name + " is a flat placeholder");
        }
    }

    @Test
    void thePieceListHasNoDuplicatesAndKeepsTheCatchesInIt() {
        assertEquals(PieceNames.ALL.size(), Set.copyOf(PieceNames.ALL).size());
        assertEquals(PieceNames.MODELS.size(), Set.copyOf(PieceNames.MODELS).size());
        assertTrue(PieceNames.ALL.containsAll(PieceNames.CATCH));
    }
}
