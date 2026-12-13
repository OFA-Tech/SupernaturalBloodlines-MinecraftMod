package net.ofatech.supernaturalbloodlines.core.raceform;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ItemRampsTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/supernaturalbloodlines");

    private static ItemRamps ramps() throws IOException {
        return ItemRamps.parse(JsonParser.parseString(Files.readString(ASSETS.resolve("item_ramps.json"))).getAsJsonObject());
    }

    private static int[] pixels(String key) throws IOException {
        BufferedImage image = ImageIO.read(ASSETS.resolve("textures/" + key + ".png").toFile());
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test void encodedTexturesDecodeToOriginals() throws Exception {
        var originals = JsonParser.parseString(Files.readString(Path.of("src/test/resources/item_ramps/originals.json"))).getAsJsonObject();
        assertEquals(143, originals.size());
        for (var entry : ramps().textures().entrySet()) {
            String key = entry.getKey();
            if (!originals.has(key)) continue;
            var hash = MessageDigest.getInstance("SHA-256");
            for (int pixel : pixels(key)) {
                int argb = pixel >>> 24 == 0 ? 0 : PartRamps.decode(pixel, entry.getValue());
                for (int shift : new int[]{16, 8, 0, 24}) hash.update((byte) (argb >>> shift));
            }
            assertEquals(originals.get(key).getAsString(), HexFormat.of().formatHex(hash.digest()), key);
        }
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

    @Test void metalSilverIsTheDefault() throws IOException {
        var data = ramps();
        var metals = data.variants().get("item/sun_ring");
        assertArrayEquals(data.textures().get("item/sun_ring"), metals.get("silver"));
        assertNotEquals(metals.get("silver")[252], metals.get("gold")[252]);
    }
}
