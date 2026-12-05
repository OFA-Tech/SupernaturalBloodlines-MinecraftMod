package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels;
import org.junit.jupiter.api.Test;

/** The piece models build (their boxes are valid) and name the same pieces as the texture list; how they look is not tested. */
class PieceModelsTest {
    @Test
    void everyPieceBuildsALayerWithItsPart() {
        for (String name : PieceNames.ALL) {
            assertNotNull(PieceModels.layerDefinition(name), name);
            assertNotNull(PieceModels.attach(name), name);
            assertEquals("supernaturalbloodlines", PieceModels.texture(name).getNamespace());
        }
    }

    @Test
    void theCatchPiecesSitOnTheHead() {
        for (String name : PieceNames.CATCH) {
            assertEquals(PieceModels.Attach.HEAD, PieceModels.attach(name), name);
        }
    }
}
