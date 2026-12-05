package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/**
 * The shared parts a family without a creature is worn with: plain boxes on the head or the body, one texture each. They are placeholders made of boxes
 * and flat colours (tools/art/race_form_pieces_placeholder.py) until the owner approves real art. Positions are in model units (sixteenths of a block) from
 * the pivot of the head or the body.
 */
public final class PieceModels {
    public enum Attach { HEAD, BODY }

    private record Box(float x, float y, float z, float w, float h, float d, float grow) {
        Box(float x, float y, float z, float w, float h, float d) {
            this(x, y, z, w, h, d, 0);
        }
    }

    private record Piece(Attach attach, List<Box> boxes) {
    }

    private static final Map<String, Piece> PIECES = new LinkedHashMap<>();

    static {
        PIECES.put("horns_small", new Piece(Attach.HEAD, List.of(new Box(-4, -11, -1, 1, 3, 1), new Box(3, -11, -1, 1, 3, 1))));
        PIECES.put("horns_large", new Piece(Attach.HEAD, List.of(new Box(-4.5f, -13, -1.5f, 2, 5, 2), new Box(2.5f, -13, -1.5f, 2, 5, 2))));
        PIECES.put("wings_feathered", new Piece(Attach.BODY, List.of(new Box(-14, -1, 2, 12, 16, 1), new Box(2, -1, 2, 12, 16, 1))));
        PIECES.put("wings_leather", new Piece(Attach.BODY, List.of(new Box(-14, 0, 2, 12, 12, 0.5f), new Box(2, 0, 2, 12, 12, 0.5f), new Box(-3, 0, 2, 6, 2, 1))));
        PIECES.put("tail_fox", new Piece(Attach.BODY, List.of(new Box(-2, 9, 2, 4, 4, 9))));
        PIECES.put("tail_lizard", new Piece(Attach.BODY, List.of(new Box(-1, 9, 2, 2, 2, 12))));
        PIECES.put("tail_wolf", new Piece(Attach.BODY, List.of(new Box(-1, 8, 2, 2, 3, 8))));
        PIECES.put("fur_overlay", new Piece(Attach.BODY, List.of(new Box(-4, 0, -2, 8, 12, 4, 0.3f))));
        PIECES.put("scale_overlay", new Piece(Attach.BODY, List.of(new Box(-4, 0, -2, 8, 12, 4, 0.3f))));
        PIECES.put("halo", new Piece(Attach.HEAD, List.of(new Box(-4, -12, -4, 8, 0.5f, 1), new Box(-4, -12, 3, 8, 0.5f, 1), new Box(-4, -12, -3, 1, 0.5f, 6), new Box(3, -12, -3, 1, 0.5f, 6))));
        PIECES.put("eye_stalk", new Piece(Attach.HEAD, List.of(new Box(-1, -13, -1, 2, 5, 2), new Box(-2, -16, -2, 4, 3, 4))));
        PIECES.put("wolf_eyes", new Piece(Attach.HEAD, List.of(new Box(-3, -4, -4.1f, 2, 1, 0.1f), new Box(1, -4, -4.1f, 2, 1, 0.1f))));
        PIECES.put("tusks", new Piece(Attach.HEAD, List.of(new Box(-3, -1, -4.5f, 1, 3, 1), new Box(2, -1, -4.5f, 1, 3, 1))));
        if (!PIECES.keySet().equals(new java.util.HashSet<>(PieceNames.ALL))) {
            throw new IllegalStateException("PieceModels and PieceNames name different pieces");
        }
    }

    private PieceModels() {
    }

    public static Attach attach(String name) {
        return PIECES.get(name).attach();
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_piece_" + name), "main");
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/pieces/" + name + ".png");
    }

    public static LayerDefinition layerDefinition(String name) {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder cubes = CubeListBuilder.create();
        for (Box b : PIECES.get(name).boxes()) {
            cubes.texOffs(0, 0).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d(), new CubeDeformation(b.grow()));
        }
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("piece", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }
}
