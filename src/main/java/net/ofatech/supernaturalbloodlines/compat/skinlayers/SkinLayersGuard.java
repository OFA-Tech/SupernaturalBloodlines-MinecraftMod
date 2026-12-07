package net.ofatech.supernaturalbloodlines.compat.skinlayers;

import java.lang.reflect.Method;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Skin Layers 3D (tr7zw, Protective licence: reached by name only, behind {@code isLoaded("skinlayers3d")}). It injects a sleeve/jacket voxel mesh into the parts of the
 * shared player model ({@code ModelPartInjector.setInjectedMesh}), and the part's own {@code render(PoseStack, VertexConsumer, int, int, int)} draws that mesh with
 * whatever consumer it is given. Our flat-colour first-person arm calls that render with a white texture, so the mesh left on the part (the last drawn player's sleeve)
 * would come out as a coloured box over the creature's arm. Skin Layers sets the mesh again on every player draw and every hand draw, so taking it off here is safe.
 * Client only.
 */
public final class SkinLayersGuard {
    static final String INJECTOR = "dev.tr7zw.skinlayers.accessor.ModelPartInjector";
    private static Class<?> injector;
    private static boolean resolved;

    private SkinLayersGuard() {
    }

    /** Takes the injected mesh off a model part, when Skin Layers 3D is loaded. */
    public static void strip(Object part) {
        if (!resolved) {
            resolved = true;
            if (ModList.get().isLoaded("skinlayers3d")) {
                try {
                    injector = Class.forName(INJECTOR);
                } catch (ClassNotFoundException | LinkageError e) {
                    SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: not available ({}); a flat-colour creature arm may show its sleeve mesh", e.toString());
                }
            }
        }
        if (injector != null) {
            strip(part, injector);
        }
    }

    /** @return whether the part had the injector interface and its mesh was taken off */
    public static boolean strip(Object part, Class<?> injector) {
        if (injector == null || !injector.isInstance(part)) {
            return false;
        }
        try {
            for (Method m : injector.getMethods()) {
                if (m.getName().equals("setInjectedMesh") && m.getParameterCount() == 2) {
                    m.invoke(part, null, null);
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: taking the mesh off failed ({})", e.toString());
        }
        return false;
    }
}
