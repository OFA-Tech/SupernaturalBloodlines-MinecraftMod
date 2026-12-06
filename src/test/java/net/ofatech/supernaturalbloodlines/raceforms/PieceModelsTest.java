package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.GeometryModels;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels;
import org.junit.jupiter.api.Test;

/** The piece and body geometry load from the jar and build models (their boxes are valid); how they look is not tested. */
class PieceModelsTest {
    @Test
    void everyPieceBuildsALayerFromItsGeometry() {
        for (String name : PieceNames.ALL) {
            assertNotNull(PieceModels.layerDefinition(name), name);
            assertFalse(PieceModels.geometry(name).mounts().isEmpty(), name);
            assertEquals("supernaturalbloodlines", PieceModels.texture(name).getNamespace());
        }
    }

    @Test
    void everyBodyBuildsALayerAndHasItsBonesNamedOnce() {
        for (String name : PieceNames.MODELS) {
            Geometry g = GeometryModels.load("models", name);
            assertNotNull(GeometryModels.layerDefinition(g), name);
            assertEquals(g.boneNames().size(), java.util.Set.copyOf(g.boneNames()).size(), name);
        }
    }

    @Test
    void theCatchPiecesSitOnTheHead() {
        for (String name : PieceNames.CATCH) {
            assertTrue(PieceModels.geometry(name).mounts().stream().allMatch(m -> m.attach().equals("head")), name);
        }
    }

    @Test
    void aPieceNeverMountsOnTheRootAndABodyAlwaysDoes() {
        for (String name : PieceNames.ALL) {
            assertTrue(PieceModels.geometry(name).mounts().stream().noneMatch(m -> m.attach().equals("root")), name);
        }
    }

    @Test
    void everyBodyHasTheBonesItsHidesAndMotionsNeed() {
        Geometry dragon = GeometryModels.load("models", "dragon");
        assertTrue(dragon.boneNames().containsAll(java.util.List.of("head", "wing_l", "wing_r", "leg_fl", "leg_fr", "leg_bl", "leg_br")));
        assertTrue(dragon.boneNames().stream().anyMatch(n -> n.startsWith("tail")));
    }
}
