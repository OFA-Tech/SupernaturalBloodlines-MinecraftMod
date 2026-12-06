package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import org.junit.jupiter.api.Test;

class NpcFacesTest {
    @Test
    void anNpcOriginalIsDrawnAsItsBoss() {
        assertEquals(Optional.of("klaus_human"), NpcFaces.textureOf("npc:klaus"));
        assertEquals(Optional.of("elijah"), NpcFaces.textureOf("npc:elijah"));
        assertEquals(Optional.of("kol"), NpcFaces.textureOf("npc:kol"));
    }

    @Test
    void everyNpcOriginalHasAPortraitThatShipsInTheJar() {
        for (NpcOriginal o : NpcOriginal.values()) {
            String texture = NpcFaces.textureOf("npc:" + o.id()).orElse(null);
            assertNotNull(texture, o + " has no portrait");
            assertNotNull(NpcFacesTest.class.getResource("/assets/supernaturalbloodlines/textures/gui/boss/" + texture + ".png"), texture + ".png is not in the jar");
        }
        assertTrue(NpcFaces.textures().stream().allMatch(t -> NpcFacesTest.class.getResource("/assets/supernaturalbloodlines/textures/gui/boss/" + t + ".png") != null));
    }

    @Test
    void playersCreaturesAndTheHiddenKeepThePlayerFace() {
        for (String raw : new String[] {"Caio_MBA", "", "?", "npc:", "npc:esther", "npc:nobody", "klaus", "NPC:klaus", null}) {
            assertEquals(Optional.empty(), NpcFaces.textureOf(raw), String.valueOf(raw));
        }
    }
}
