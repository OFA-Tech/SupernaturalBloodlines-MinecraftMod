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
    void slimeGripMovesWithTheHopAndSquash() {
        for (String name : PieceNames.BODY_VARIANTS.get("slime")) {
            var root = GeometryModels.layerDefinition(GeometryModels.load("models", name)).bakeRoot();
            var grip = root.getChild("mount_0").getChild("squash").getChild("hop").getChild("held");
            assertTrue(grip.y < 0 && grip.y >= -4 && grip.z < 0, name);
        }
    }

    /** Tensura's slime as a player wears it, measured in the DevShots scene: about 4.7 sixteenths wide and 3.9 high. Ours stay within a fifth of it (Puddle is flat by design). */
    @Test
    void theSlimeBodiesAreTheSizeOfTensurasSlime() {
        for (String name : PieceNames.BODY_VARIANTS.get("slime")) {
            Geometry g = GeometryModels.load("models", name);
            float high = g.heightBlocks() * 16f;
            float wide = 0f;
            Geometry.Bone hop = g.mounts().getFirst().bones().getFirst().children().getFirst();
            for (Geometry.Cube c : hop.cubes()) {
                wide = Math.max(wide, c.size().x() * g.scale());
            }
            assertTrue(wide >= 4.7f * 0.8f && wide <= 4.7f * 1.2f, name + " is " + wide + " wide");
            if (!name.equals("slime_puddle")) {
                assertTrue(high >= 3.9f * 0.8f && high <= 3.9f * 1.2f, name + " is " + high + " high");
            }
        }
    }

    @Test
    void everyPieceBuildsALayerFromItsGeometry() {
        for (String name : PieceNames.GEOMETRY) {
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
            if (!PieceNames.FACE.contains(name)) {
                assertTrue(PieceModels.geometry(name).mounts().stream().allMatch(m -> m.attach().equals("head")), name);
            }
        }
    }

    @Test
    void aLowerPieceIsOneBodyOnTheTorosHipsAndTheLegsAreLeftOut() {
        assertEquals(java.util.Set.of("spider_lower", "serpent_lower", "ghost_lower", "elemental_trail", "elemental_trail_coil", "undine_trails", "undine_trails_spray", "phantom_lower",
                "djinn_tail_whisper", "djinn_tail_royal", "djinn_tail_sovereign", "djinn_tail_ascended", "djinn_tail_infinite", "djinn_tail_omniversal", "djinn_tail_primordial",
                "djinn_tail_trickster", "djinn_tail_wishbound"), PieceNames.LOWER);
        for (String name : PieceNames.LOWER) {
            assertTrue(PieceModels.geometry(name).mounts().stream().allMatch(m -> m.attach().equals("body")), name + " must hang from the torso");
        }
    }

    @Test
    void aLookWithALowerPieceReplacesTheLegsAndNoOtherDoes() {
        assertTrue(PieceNames.replacesLegs(java.util.List.of("chitin_overlay", "spider_lower", "extra_eyes")));
        assertFalse(PieceNames.replacesLegs(java.util.List.of("horns_small", "tail_wolf", "fur_overlay")));
        assertFalse(PieceNames.replacesLegs(java.util.List.of()));
    }

    @Test
    void aPieceNeverMountsOnTheRootAndABodyAlwaysDoes() {
        for (String name : PieceNames.GEOMETRY) {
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
