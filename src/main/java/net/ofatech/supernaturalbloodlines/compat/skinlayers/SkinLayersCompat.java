package net.ofatech.supernaturalbloodlines.compat.skinlayers;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Skin Layers 3D (tr7zw) compatibility. Reaches the mod by name only, behind {@code isLoaded("skinlayers3d")}.
 * <p>
 * Route D: our paint masks now cover both the base layer and the matching outer-layer regions.
 * The injected voxel mesh is kept during our overlay passes so the paint lands on the voxels.
 * A tiny polygon offset prevents z-fighting. 3D piece anchors are pushed out by the voxel thickness when Skin Layers is loaded.
 */
public final class SkinLayersCompat {
    private static final String INJECTOR = "dev.tr7zw.skinlayers.accessor.ModelPartInjector";
    private static Class<?> injectorClass;
    private static boolean resolved;
    private static boolean available;

    /** Approximate voxel thickness Skin Layers uses for its shell (in model units). */
    public static final float VOXEL_THICKNESS = 0.01f;

    private SkinLayersCompat() {
    }

    /** Resolves the injector class once. */
    private static void resolve() {
        if (!resolved) {
            resolved = true;
            if (ModList.get().isLoaded("skinlayers3d")) {
                try {
                    injectorClass = Class.forName(INJECTOR);
                    available = true;
                } catch (ClassNotFoundException | LinkageError e) {
                    SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: not available ({})", e.toString());
                }
            }
        }
    }

    /** @return whether Skin Layers 3D is loaded and its injector is accessible. */
    public static boolean isAvailable() {
        resolve();
        return available;
    }

    /**
     * Pushes the given ModelPart's translation out along its normal by the voxel thickness, so 3D pieces (horns, wings, etc.)
     * sit outside the Skin Layers shell. Only applies when Skin Layers is loaded.
     */
    public static void pushOut(ModelPart part) {
        if (!isAvailable() || part == null) {
            return;
        }
        // Skin Layers' shell sits just outside the base model; pushing by its thickness keeps pieces visible.
        float push = VOXEL_THICKNESS * 1.5f;
        part.x += push;
        part.y += push;
        part.z += push;
    }

    /**
     * Applies a tiny polygon offset to the pose stack so overlay renders don't z-fight the voxel mesh.
     * Call before rendering an overlay pass, restore after.
     */
    public static void applyOffset(PoseStack pose) {
        if (!isAvailable()) {
            return;
        }
        pose.pushPose();
        // Small offset toward the camera to ensure overlays draw on top of voxels.
        pose.translate(0, 0, -VOXEL_THICKNESS * 2);
    }

    /** Restores the pose stack after {@link #applyOffset}. */
    public static void restoreOffset(PoseStack pose) {
        if (!isAvailable()) {
            return;
        }
        pose.popPose();
    }

    /**
     * Strips the injected mesh from a model part when needed (e.g., emissive eye passes that can't take the mesh,
     * or first-person creature arms). Returns true if the mesh was stripped.
     */
    public static boolean stripMesh(Object part) {
        if (!isAvailable() || injectorClass == null || !injectorClass.isInstance(part)) {
            return false;
        }
        try {
            for (Method m : injectorClass.getMethods()) {
                if (m.getName().equals("setInjectedMesh") && m.getParameterCount() == 2) {
                    m.invoke(part, null, null);
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: stripping mesh failed ({})", e.toString());
        }
        return false;
    }
}