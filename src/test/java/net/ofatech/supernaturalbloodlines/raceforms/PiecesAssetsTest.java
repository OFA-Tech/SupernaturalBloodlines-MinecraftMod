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

    /** The slimes are see-through like Tensura's (its jelly is alpha 133): the jelly between 90 and 160, only the eyes and the shine opaque. */
    @Test
    void theSlimeBodiesAreSeeThroughWithOpaqueEyes() throws Exception {
        for (String name : PieceNames.BODY_VARIANTS.get("slime")) {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(ASSETS.resolve("textures/entity/race_forms/models/" + name + ".png").toFile());
            int jelly = 0;
            int opaque = 0;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int a = img.getRGB(x, y) >>> 24;
                    if (a == 255) {
                        opaque++;
                    } else if (a > 0) {
                        assertTrue(a >= 90 && a <= 160, name + " jelly alpha " + a);
                        jelly++;
                    }
                }
            }
            assertTrue(opaque > 0 && opaque < jelly / 20, name + ": " + opaque + " opaque pixels (eyes and shine) against " + jelly + " of jelly");
        }
    }

    @Test
    void allPartRampMasksAreGreyAndResolveToTheirMaterialColours() throws Exception {
        for (String name : java.util.stream.Stream.concat(PieceNames.ALL.stream(), PieceNames.MODELS.stream()).toList()) {
            if (!net.ofatech.supernaturalbloodlines.core.raceform.PartRamps.has(name)) {
                continue;
            }
            var img = javax.imageio.ImageIO.read(TEXTURES.resolve(PieceNames.MODELS.contains(name) ? "../models" : ".").resolve(name + ".png").toFile());
            for (int pixel : img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth())) {
                if (pixel >>> 24 != 0) {
                    assertEquals((pixel & 255) * 0x010101, pixel & 0xffffff, name);
                    assertTrue(net.ofatech.supernaturalbloodlines.core.raceform.PartRamps.tint(name, pixel) != pixel, name);
                }
            }
        }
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
                    if (argb >>> 24 > 0) {
                        lit++;
                        assertTrue(x >= 8 && x < 16 && y >= 8 && y < 16, name + " marks (" + x + "," + y + "), outside the front face of the head");
                    }
                }
            }
            // the Natural tile and the Glow (flare) box paint nothing of their own (#1925): the skin's eyes, recoloured or lit by the eye draws
            assertTrue(lit >= 4 || java.util.Set.of(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL, net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.FLARE).contains(name) && lit == 0,
                    name + " marks nothing");
        }
    }

    @Test
    void theFaceKindsAreNamedAndNestedRight() {
        assertTrue(PieceNames.FACE.containsAll(Set.of("wolf_eyes", "kakugan", "ghoul_veins", "gold_eyes")));
        // FACE_PAINTED = FACE minus wolf_eyes minus the apex grey masks, which are drawn through their tint instead; no older mark may leave it
        assertEquals(net.ofatech.supernaturalbloodlines.core.raceform.ApexMasks.names(), PieceNames.FACE_TINTED, "only the apex masks are tinted");
        Set<String> painted = new HashSet<>(PieceNames.FACE);
        painted.remove("wolf_eyes");
        painted.removeAll(PieceNames.FACE_TINTED);
        assertEquals(painted, PieceNames.FACE_PAINTED);
        assertTrue(PieceNames.FACE_GLOW.containsAll(Set.of("wolf_eyes", "kakugan", "diablo_glow")), "the older glowing marks still glow");
        assertTrue(PieceNames.FACE.containsAll(PieceNames.FACE_PAINTED) && PieceNames.FACE.containsAll(PieceNames.FACE_GLOW));
        assertTrue(!PieceNames.CATCH.contains("kakugan") && !PieceNames.CATCH.contains("ghoul_veins"), "the kakugan is a true-form mark only");
    }

    /** The eyes of the skin sit at y 12, x 9-10 and 13-14; a kakugan is black round a red iris, and glows red where the iris is. */
    @Test
    void theKakuganIsBlackEyesWithRedIrisesAndTheVeinsAreDarkAndFaint() throws Exception {
        java.awt.image.BufferedImage kakugan = javax.imageio.ImageIO.read(TEXTURES.resolve("kakugan.png").toFile());
        int blacks = 0;
        int reds = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int argb = kakugan.getRGB(x, y);
                if (argb >>> 24 == 0) {
                    continue;
                }
                assertEquals(12, y, "the kakugan paints only the eye row, (" + x + "," + y + ")");
                int r = argb >> 16 & 0xff;
                int g = argb >> 8 & 0xff;
                int b = argb & 0xff;
                if (r == 0 && g == 0 && b == 0) {
                    blacks++;
                } else {
                    reds++;
                    assertTrue(r >= 0xc0 && g <= 0x20 && b <= 0x20, "an iris is red: " + Integer.toHexString(argb));
                }
            }
        }
        assertEquals(4, blacks + reds, "four eye pixels");
        assertEquals(2, reds, "one iris per eye");
        java.awt.image.BufferedImage veins = javax.imageio.ImageIO.read(TEXTURES.resolve("ghoul_veins.png").toFile());
        int marks = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int argb = veins.getRGB(x, y);
                if (argb >>> 24 > 0) {
                    marks++;
                    assertTrue(argb >>> 24 < 255, "a vein is faint");
                    assertTrue((argb >> 16 & 0xff) < 0x80 && (argb >> 8 & 0xff) < 0x40, "a vein is dark: " + Integer.toHexString(argb));
                    assertTrue(x == 8 || x == 9 || x == 14 || x == 15, "veins run round the outside of the eyes: " + x);
                }
            }
        }
        assertTrue(marks >= 6, "the veins mark " + marks);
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
            assertTrue(shades(ASSETS.resolve("textures/entity/race_forms/models/" + name + ".png")) >= (PieceNames.BODY_NAMES.contains(name) ? 5 : 12), name + " is a flat placeholder");
        }
    }

    @Test
    void thePieceListHasNoDuplicatesAndKeepsTheCatchesInIt() {
        assertEquals(PieceNames.ALL.size(), Set.copyOf(PieceNames.ALL).size());
        assertEquals(PieceNames.MODELS.size(), Set.copyOf(PieceNames.MODELS).size());
        assertTrue(PieceNames.ALL.containsAll(PieceNames.CATCH));
    }

    /** A bat wing's membrane is one flat plate: its four one-pixel edge faces must be empty, or they draw a straight box frame round the wing. */
    @Test
    void aWingPlatesEdgeFacesAreTransparent() throws Exception {
        for (String name : PieceNames.GEOMETRY) {
            if (!name.startsWith("gabiru_wings") && !name.startsWith("milim_wing_violet") && !name.startsWith("diablo_wings") && !name.startsWith("souka_wings")) {
                continue;
            }
            var json = com.google.gson.JsonParser.parseString(Files.readString(GEO.resolve(name + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            var cube = json.getAsJsonArray("mounts").get(0).getAsJsonObject().getAsJsonArray("bones").get(0).getAsJsonObject().getAsJsonArray("cubes").get(0).getAsJsonObject();
            int w = cube.getAsJsonArray("size").get(0).getAsInt();
            int h = cube.getAsJsonArray("size").get(1).getAsInt();
            int u = cube.getAsJsonArray("uv").get(0).getAsInt();
            int v = cube.getAsJsonArray("uv").get(1).getAsInt();
            assertEquals(1, cube.getAsJsonArray("size").get(2).getAsInt(), name + " plate is one pixel thick");
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
            int[][] faces = {{u + 1, v, w, 1}, {u + 1 + w, v, w, 1}, {u, v + 1, 1, h}, {u + 1 + w, v + 1, 1, h}};
            for (int[] f : faces) {
                for (int y = f[1]; y < f[1] + f[3]; y++) {
                    for (int x = f[0]; x < f[0] + f[2]; x++) {
                        assertEquals(0, img.getRGB(x, y) >>> 24, name + " edge face pixel (" + x + "," + y + ") is opaque");
                    }
                }
            }
        }
    }}
