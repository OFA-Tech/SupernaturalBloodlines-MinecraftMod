package net.ofatech.supernaturalbloodlines.shared.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The badge art of the Other mods page is in the jar: a 24 x 24 colour texture for each entry, as {@code tools/gen_icons.py} draws it. */
class OtherModsArtTest {
    private static final String DIR = "/assets/supernaturalbloodlines/textures/gui/other_mods/";

    private static BufferedImage load(String id) throws IOException {
        try (InputStream in = OtherModsArtTest.class.getResourceAsStream(DIR + id + ".png")) {
            assertNotNull(in, id + ".png is missing: run tools/gen_icons.py");
            return ImageIO.read(in);
        }
    }

    @Test
    void everyEntryWithArtHasA24PixelColourTextureThatIsNotBlank() throws IOException {
        Set<Integer> hashes = new HashSet<>();
        for (String id : OtherMods.artIds()) {
            BufferedImage img = load(id);
            assertEquals(OtherModsGrid.ICON, img.getWidth(), id);
            assertEquals(OtherModsGrid.ICON, img.getHeight(), id);
            Set<Integer> colours = new HashSet<>();
            int opaque = 0;
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int argb = img.getRGB(x, y);
                    if ((argb >>> 24) != 0) {
                        opaque++;
                        colours.add(argb);
                    }
                }
            }
            assertTrue(opaque > 300, id + " is nearly empty: " + opaque + " pixels");
            assertTrue(colours.size() >= 6, id + " is flat: " + colours.size() + " colours");
            assertEquals(0, img.getRGB(0, 0) >>> 24, id + " is not round: the corner is drawn");
            hashes.add(java.util.Arrays.hashCode(img.getRGB(0, 0, 24, 24, null, 0, 24)));
        }
        assertEquals(OtherMods.artIds().size(), hashes.size(), "two entries share their art");
    }

    @Test
    void theGeneratorListsTheSameEntriesAsTheJavaSide() throws IOException {
        try (InputStream in = OtherModsArtTest.class.getResourceAsStream(DIR + "ids.txt")) {
            assertNotNull(in, "ids.txt is missing: run tools/gen_icons.py");
            List<String> ids = List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).trim().split("\\R"));
            assertEquals(OtherMods.artIds(), Set.copyOf(ids));
        }
    }
}
