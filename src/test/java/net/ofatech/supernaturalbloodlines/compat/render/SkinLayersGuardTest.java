package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayersGuard;
import org.junit.jupiter.api.Test;

class SkinLayersGuardTest {
    /** Same shape as Skin Layers 3D's {@code ModelPartInjector}: the real parameter types are its own Mesh and OffsetProvider. */
    public interface Injector {
        void setInjectedMesh(Object mesh, Object offsets);
    }

    private static final class Part implements Injector {
        Object mesh = "sleeve";
        Object offsets = "offsets";

        @Override
        public void setInjectedMesh(Object mesh, Object offsets) {
            this.mesh = mesh;
            this.offsets = offsets;
        }
    }

    @Test
    void stripsAnInjectedMeshByInterface() {
        Part part = new Part();
        assertTrue(SkinLayersGuard.strip(part, Injector.class));
        assertEquals(null, part.mesh);
        assertEquals(null, part.offsets);
    }

    @Test
    void leavesAPartWithoutTheInterface() {
        assertFalse(SkinLayersGuard.strip(new Object(), Injector.class));
    }

    @Test
    void doesNothingWithoutTheInterface() {
        assertFalse(SkinLayersGuard.strip(new Part(), null));
    }

    @Test
    void theFlatColourArmStripsBeforeItDraws() throws Exception {
        String src = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/FirstPersonHand.java");
        int strip = src.indexOf("SkinLayersGuard.strip(arm)");
        int draw = src.indexOf("arm.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(WHITE))");
        assertTrue(strip > 0 && draw > strip, "the flat arm must strip Skin Layers 3D's mesh before arm.render");
    }
}
