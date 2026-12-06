package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/**
 * The shared parts a race is worn with: horns, wings, tails, overlays, a halo and the rest, each a model made in Blockbench (tools/art/blockbench) and read from
 * {@code race_forms/geo/pieces/<name>.json}, with one texture. A piece has one or more mounts, each on a part of the player (head, body, an arm or a leg),
 * its bones placed from that part's pivot. Every piece's texture is light and neutral; its tint (the geometry's own, or the one a race asks for) gives the colour.
 */
public final class PieceModels {
    /** One mount of a baked piece: where on the player it is worn and the part to draw there. */
    public record Mounted(String attach, ModelPart part) {
        public ModelPart on(PlayerModel<AbstractClientPlayer> player) {
            return switch (attach) {
                case "head" -> player.head;
                case "right_arm" -> player.rightArm;
                case "left_arm" -> player.leftArm;
                case "right_leg" -> player.rightLeg;
                case "left_leg" -> player.leftLeg;
                default -> player.body;
            };
        }
    }

    private static final Map<String, Geometry> GEOMETRY = new LinkedHashMap<>();

    private PieceModels() {
    }

    public static synchronized Geometry geometry(String name) {
        return GEOMETRY.computeIfAbsent(name, n -> GeometryModels.load("pieces", n));
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_piece_" + name), "main");
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/pieces/" + name + ".png");
    }

    public static LayerDefinition layerDefinition(String name) {
        return GeometryModels.layerDefinition(geometry(name));
    }

    /** The mounts of a baked piece, in geometry order. */
    public static List<Mounted> mounts(String name, ModelPart root) {
        Geometry g = geometry(name);
        List<Mounted> out = new ArrayList<>();
        for (int i = 0; i < g.mounts().size(); i++) {
            out.add(new Mounted(g.mounts().get(i).attach(), GeometryModels.mount(root, i)));
        }
        return out;
    }

    /** The colour a piece is drawn in unless a race asks for another. */
    public static int defaultTint(String name) {
        return geometry(name).tint();
    }

    public static List<String> names() {
        return PieceNames.GEOMETRY;
    }
}
