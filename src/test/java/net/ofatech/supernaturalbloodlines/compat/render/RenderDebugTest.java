package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RenderDebugTest {
    @Test
    void namesTheLoadedStackMods() {
        assertEquals(List.of("entity_model_features", "playeranimator", "skinlayers3d"),
                RenderDebug.stackMods(Set.of("playeranimator", "skinlayers3d", "entity_model_features", "curios")::contains));
    }

    @Test
    void namesNothingWithoutThem() {
        assertEquals(List.of(), RenderDebug.stackMods(id -> false));
    }

    @Test
    void theFlagIsAJvmProperty() {
        assertEquals("supernaturalbloodlines.debugRender", RenderDebug.PROPERTY);
    }
}
