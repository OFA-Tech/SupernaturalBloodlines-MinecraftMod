package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ItemRampsTest {
    private static final String ASSETS = "/assets/supernaturalbloodlines/";

    private static com.google.gson.JsonObject json(String path) throws IOException {
        try (var reader = new InputStreamReader(ItemRampsTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static ItemRamps ramps() throws IOException {
        return ItemRamps.parse(json(ASSETS + "item_ramps.json"));
    }

    private static int[] pixels(String key) throws IOException {
        BufferedImage image = ImageIO.read(ItemRampsTest.class.getResource(ASSETS + "textures/" + key + ".png"));
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test void encodedTexturesDecodeToOriginals() throws Exception {
        var originals = json("/item_ramps/originals.json");
        assertEquals(143, originals.size());
        var textures = ramps().textures();
        for (String key : originals.keySet()) {
            int[] lookup = textures.get(key);
            var hash = MessageDigest.getInstance("SHA-256");
            for (int pixel : pixels(key)) {
                int argb = pixel >>> 24 == 0 ? 0 : PartRamps.decode(pixel, lookup);
                for (int shift : new int[]{16, 8, 0, 24}) hash.update((byte) (argb >>> shift));
            }
            assertEquals(originals.get(key).getAsString(), HexFormat.of().formatHex(hash.digest()), key);
        }
    }

    /** Plan task 9: every item texture of today ships grey (none was left in colour), and every shipped item PNG is a ramps key. */
    @Test void everyOriginalIsEncoded() throws Exception {
        var textures = ramps().textures();
        for (String key : json("/item_ramps/originals.json").keySet()) {
            assertNotNull(textures.get(key), key + " still ships in colour");
        }
        java.nio.file.Path root = java.nio.file.Path.of(ItemRampsTest.class.getResource(ASSETS + "textures/item").toURI());
        try (var files = java.nio.file.Files.walk(root)) {
            for (var png : files.filter(p -> p.toString().endsWith(".png")).toList()) {
                String key = "item/" + root.relativize(png).toString().replace('\\', '/').replaceAll("\\.png$", "");
                assertNotNull(textures.get(key), key + " is not in item_ramps.json");
            }
        }
    }

    @Test void paintedPackOverridesKeepEvenGreysThatAreRampCodes() throws IOException {
        int[] painted = {0xffcccccc, 0x80fcfcfc, 0xff1278ab};
        var data = ramps();
        var tables = new java.util.ArrayList<>(data.variants().get("item/sun_ring").values());
        tables.add(data.textures().get("item/sun_ring"));
        for (int[] table : tables) {
            var override = ItemRamps.forPack("file/painted.zip", table);
            assertArrayEquals(painted, java.util.Arrays.stream(painted).map(p -> PartRamps.decode(p, override)).toArray());
            assertNotEquals(painted[0], PartRamps.decode(painted[0], ItemRamps.forPack("mod/supernaturalbloodlines", table)));
        }
    }

    @Test void ourModPackDecodesButOthersDoNot() throws IOException {
        var data = ramps();
        int[] table = data.textures().get("item/sun_ring");
        // Our mod jar pack id starts with "mod/" and contains the mod id
        assertNotNull(ItemRamps.forPack("mod/supernaturalbloodlines", table));
        assertNotNull(ItemRamps.forPack("mod/anothermod,supernaturalbloodlines", table));
        // Other packs must not decode
        assertNull(ItemRamps.forPack("file/resourcepack.zip", table));
        assertNull(ItemRamps.forPack("mod/othermod", table));
        assertNull(ItemRamps.forPack(null, table));
    }

    @Test void everyEncodedPixelIsKnown() throws IOException {
        var data = ramps();
        for (var entry : data.textures().entrySet()) {
            String key = entry.getKey();
            for (int pixel : pixels(key)) {
                if (pixel >>> 24 == 0) {
                    assertEquals(0, pixel, key);
                    continue;
                }
                int grey = pixel & 255;
                assertEquals(grey * 0x010101, pixel & 0xffffff, key);
                assertNotEquals(0, entry.getValue()[grey], key);
                if (data.variants().containsKey(key)) {
                    data.variants().get(key).forEach((suffix, table) -> assertNotEquals(0, table[grey], key + "_" + suffix));
                }
            }
        }
    }

    @Test void dyeVariantsChangeOnlyTheSealOrLiquid() throws IOException {
        var data = ramps();
        for (String key : json("/item_ramps/originals.json").keySet()) {
            if (!key.matches("item/(3d/)?(spirit_contract_.*|(vampire|klaus|sires|doppelganger|dragon)_blood)")) continue;
            var dyes = data.variants().get(key);
            assertNotNull(dyes, key);
            assertEquals(16, dyes.size(), key);
            assertEquals(16, dyes.values().stream().map(t -> t[204]).distinct().count(), key);
            for (int pixel : pixels(key)) {
                int grey = pixel & 255;
                if ((252 - grey) % 48 != 0) {
                    for (var table : dyes.values()) assertEquals(data.textures().get(key)[grey], table[grey], key);
                }
            }
        }
    }

    @Test void metalSilverIsTheDefault() throws IOException {
        var data = ramps();
        var metals = data.variants().get("item/sun_ring");
        assertArrayEquals(data.textures().get("item/sun_ring"), metals.get("silver"));
        assertNotEquals(metals.get("silver")[252], metals.get("gold")[252]);
    }
}
