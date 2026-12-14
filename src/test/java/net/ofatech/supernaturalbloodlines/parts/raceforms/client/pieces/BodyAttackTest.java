package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import org.junit.jupiter.api.Test;

class BodyAttackTest {
    @Test
    void onlyFrontClawGripsUseTheClawSwing() throws Exception {
        var expected = Set.of("storm_drake", "dnewt_draconic", "salamander", "salamander_broad", "salamander_lean");
        for (String name : PieceNames.MODELS) {
            try (var model = getClass().getResourceAsStream("/assets/supernaturalbloodlines/race_forms/geo/models/" + name + ".json")) {
                var geometry = Geometry.parse(new String(model.readAllBytes(), StandardCharsets.UTF_8));
                assertEquals(expected.contains(name), ModelBodies.usesClawSwing(geometry), name);
            }
        }
    }
}
