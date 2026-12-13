package net.ofatech.supernaturalbloodlines.compat.skinlayers;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.SkinShell;

/**
 * Where Skin Layers 3D's voxel shell is on a player being drawn (reached by name only, behind {@code isLoaded("skinlayers3d")}). In its default compatibility mode it
 * injects the shell into the player model's hat, jacket, sleeve and trouser parts before the model is drawn ({@code ModelPartInjector.setInjectedMesh}), and that part's
 * own {@code render} then draws the voxels instead of its flat cube, with whatever texture it is given. So our layers, drawn after the model, see the shell still on the
 * part: drawing our mask through it paints the voxels. With the mod's compatibility mode off it draws the shell from a layer of its own and these parts carry none: our
 * paint then stays on the skin, under the shell ({@code docs/compat/skin-mods.md}). Client only.
 */
public final class SkinLayers3D {
    private static boolean resolved;
    private static Method mesh;
    private static Field config;
    private static Field head;
    private static Field bodyWidth;
    private static Field base;

    private SkinLayers3D() {
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!ModList.get().isLoaded("skinlayers3d")) {
            return;
        }
        try {
            mesh = Class.forName(SkinLayersGuard.INJECTOR).getMethod("getInjectedMesh");
        } catch (ReflectiveOperationException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: its mesh cannot be read ({}); our paint stays under its 3D layer", e.toString());
        }
        try {
            config = Class.forName("dev.tr7zw.skinlayers.SkinLayersModBase").getField("config");
            Class<?> c = config.getType();
            head = c.getField("headVoxelSize");
            bodyWidth = c.getField("bodyVoxelWidthSize");
            base = c.getField("baseVoxelSize");
        } catch (ReflectiveOperationException | LinkageError e) {
            config = null;
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: its voxel sizes cannot be read ({}); the default sizes are used", e.toString());
        }
    }

    /** Whether this part of the player being drawn carries Skin Layers' voxels now (so drawing through it draws them). */
    public static boolean hasShell(ModelPart part) {
        resolve();
        if (mesh == null || part == null || !part.visible) {
            return false;
        }
        try {
            return mesh.invoke(part) != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** The shell's scales from Skin Layers' config, or the defaults. */
    public static SkinShell.Sizes sizes() {
        resolve();
        if (config == null) {
            return SkinShell.Sizes.DEFAULT;
        }
        try {
            Object c = config.get(null);
            return new SkinShell.Sizes(head.getFloat(c), bodyWidth.getFloat(c), base.getFloat(c), SkinShell.Sizes.DEFAULT.height());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return SkinShell.Sizes.DEFAULT;
        }
    }

    /**
     * The parts a face mask is drawn through: the head, or the hat when the hat covers the eyes; with the shell on the hat, both (the mask carries its paint on both,
     * {@link SkinShell#withOuterCopy}): the voxels in front of the face take the paint, and the face shows it where the hat has no voxel.
     */
    public static List<ModelPart> faceParts(PlayerModel<?> model, boolean onHat) {
        if (hasShell(model.hat)) {
            return List.of(model.head, model.hat);
        }
        return List.of(onHat ? model.hat : model.head);
    }

    /** The outer-layer part over a base part (hat, jacket, sleeves, trousers), or null. */
    public static ModelPart outerPart(PlayerModel<?> model, String attach) {
        return switch (attach) {
            case "head" -> model.hat;
            case "body" -> model.jacket;
            case "right_arm" -> model.rightSleeve;
            case "left_arm" -> model.leftSleeve;
            case "right_leg" -> model.rightPants;
            case "left_leg" -> model.leftPants;
            default -> null;
        };
    }
}
