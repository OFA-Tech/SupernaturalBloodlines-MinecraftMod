package net.ofatech.supernaturalbloodlines.parts.artifacts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class SlotViewsTest {
    @Test
    void theLayerMakesCuriosAViewOfAccessories() {
        // Curios' storage is Accessories' and Curios' own render layer is cancelled: read once, draw once (through the mirrored Curios renderer)
        assertEquals(new SlotViews(true, false, true, false), SlotViews.plan(true, true, true));
    }

    @Test
    void twoInventoriesWithoutTheLayerAreBothReadAndDrawn() {
        assertEquals(new SlotViews(true, true, true, true), SlotViews.plan(true, true, false));
    }

    @Test
    void oneModAloneIsUnchanged() {
        assertEquals(new SlotViews(false, true, true, false), SlotViews.plan(true, false, false));
        assertEquals(new SlotViews(true, false, false, true), SlotViews.plan(false, true, false));
        assertEquals(new SlotViews(true, false, false, true), SlotViews.plan(false, true, true));
        assertEquals(new SlotViews(false, false, false, false), SlotViews.plan(false, false, false));
    }

    @Test
    void oneListenerDrawsTheFirstPersonRingOnce() {
        String src = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/client/FirstPersonRings.java");
        assertEquals(1, src.split("addListener\\(EventPriority.LOWEST", -1).length - 1);
        assertTrue(!src.contains("onArm(e, source)"), "one listener per source draws a ring once per source");
    }

    @Test
    void theSlotListsAndTheRendererChoiceAskThePlan() {
        assertTrue(SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/ArtifactSlots.java").contains("SlotViews.current()"));
        assertTrue(SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/artifacts/ArtifactsClient.java").contains("SlotViews.current()"));
    }
}
