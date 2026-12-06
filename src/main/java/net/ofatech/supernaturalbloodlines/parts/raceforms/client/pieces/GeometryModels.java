package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;

/**
 * Turns a {@link Geometry} (the JSON written from a Blockbench project) into a model: one {@code mount_<n>} part under the root for each mount, the bones
 * under it. The geometry is read from the mod's own jar, not from a resource pack, because layer definitions are registered before resources load.
 */
public final class GeometryModels {
    private GeometryModels() {
    }

    /** The geometry file of a piece ({@code pieces}) or a body ({@code models}), from the classpath. */
    public static Geometry load(String kind, String name) {
        String path = "/assets/supernaturalbloodlines/race_forms/geo/" + kind + "/" + name + ".json";
        try (InputStream in = GeometryModels.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("missing geometry " + path);
            }
            return Geometry.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static LayerDefinition layerDefinition(Geometry g) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int i = 0; i < g.mounts().size(); i++) {
            PartDefinition mount = root.addOrReplaceChild("mount_" + i, CubeListBuilder.create(), PartPose.ZERO);
            add(mount, g.mounts().get(i).bones());
        }
        return LayerDefinition.create(mesh, g.texWidth(), g.texHeight());
    }

    private static void add(PartDefinition parent, List<Geometry.Bone> bones) {
        for (Geometry.Bone b : bones) {
            CubeListBuilder cubes = CubeListBuilder.create();
            for (Geometry.Cube c : b.cubes()) {
                cubes.texOffs((int) c.u(), (int) c.v()).mirror(c.mirror()).addBox(c.origin().x(), c.origin().y(), c.origin().z(), c.size().x(), c.size().y(), c.size().z(),
                        new CubeDeformation(c.inflate()));
            }
            PartDefinition part = parent.addOrReplaceChild(b.name(), cubes,
                    PartPose.offsetAndRotation(b.pivot().x(), b.pivot().y(), b.pivot().z(), b.rotation().x(), b.rotation().y(), b.rotation().z()));
            add(part, b.children());
        }
    }

    /** The mount of a baked model. */
    public static ModelPart mount(ModelPart root, int index) {
        return root.getChild("mount_" + index);
    }

    /** Every bone of a baked model by name (names are unique in a geometry). */
    public static Map<String, ModelPart> bones(ModelPart root, Geometry g) {
        Map<String, ModelPart> out = new LinkedHashMap<>();
        for (int i = 0; i < g.mounts().size(); i++) {
            walk(mount(root, i), g.mounts().get(i).bones(), out);
        }
        return out;
    }

    private static void walk(ModelPart parent, List<Geometry.Bone> bones, Map<String, ModelPart> out) {
        for (Geometry.Bone b : bones) {
            ModelPart part = parent.getChild(b.name());
            out.put(b.name(), part);
            walk(part, b.children(), out);
        }
    }
}
