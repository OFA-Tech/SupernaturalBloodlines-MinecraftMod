package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

/** Every piece has its placeholder texture, no texture is left over, and the drawing code names the same pieces. */
class PiecesAssetsTest {
    private static final Path DIR = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/textures/entity/race_forms/pieces");

    @Test
    void everyPieceHasATexture() {
        for (String name : PieceNames.ALL) {
            assertTrue(Files.isRegularFile(DIR.resolve(name + ".png")), name + ".png is missing");
        }
    }

    @Test
    void everyTextureIsUsed() throws Exception {
        Set<String> files = new HashSet<>();
        try (var s = Files.list(DIR)) {
            s.forEach(p -> files.add(p.getFileName().toString().replace(".png", "")));
        }
        assertEquals(Set.copyOf(PieceNames.ALL), files);
    }

    @Test
    void theTexturesArePngsOf32By32() throws Exception {
        for (String name : PieceNames.ALL) {
            byte[] png = Files.readAllBytes(DIR.resolve(name + ".png"));
            assertEquals(0x89, png[0] & 0xFF, name);
            int width = ((png[16] & 0xFF) << 24) | ((png[17] & 0xFF) << 16) | ((png[18] & 0xFF) << 8) | (png[19] & 0xFF);
            int height = ((png[20] & 0xFF) << 24) | ((png[21] & 0xFF) << 16) | ((png[22] & 0xFF) << 8) | (png[23] & 0xFF);
            assertEquals(32, width, name);
            assertEquals(32, height, name);
        }
    }

    @Test
    void thePieceListHasNoDuplicatesAndKeepsTheCatchesInIt() {
        assertEquals(PieceNames.ALL.size(), Set.copyOf(PieceNames.ALL).size());
        assertTrue(PieceNames.ALL.containsAll(PieceNames.CATCH));
    }
}
