package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;
import java.util.Set;

/**
 * The shared parts a race is worn with, and the bodies of our own that stand in for a creature. Each piece has a geometry file
 * ({@code assets/.../race_forms/geo/pieces/<name>.json}) and a texture; each body has the same under {@code geo/models} and {@code textures/entity/race_forms/models}.
 * Both are made in Blockbench (tools/art/blockbench).
 */
public final class PieceNames {
    public static final List<String> ALL = List.of(
            // head
            "horns_small", "horns_large", "horns_curved", "horn_single", "crown", "halo", "eye_stalk", "extra_eyes", "wolf_eyes", "tusks", "mandibles", "antennae",
            "beast_ears", "fox_ears", "ears_pointed", "gill_fins", "skull_mask", "void_head", "tentacles_face", "leaf_crown",
            // back and tail
            "wings_feathered", "wings_leather", "wings_insect", "tail_fox", "tails_fox_three", "tails_fox_six", "tails_fox_nine", "tail_lizard", "tail_wolf", "tail_monkey",
            "tail_scorpion", "crystal_shards", "flame_aura", "ghost_lower", "serpent_lower", "spider_lower",
            // over the whole body
            "fur_overlay", "scale_overlay", "bone_overlay", "chitin_overlay", "stone_overlay", "bark", "oni_skin", "metal_overlay", "doll_joints");

    /** The bodies of our own, drawn in place of the player. */
    public static final List<String> MODELS = List.of("dragon", "beetle", "mantis", "scorpion", "phoenix", "chimera", "treant", "beholder", "wisp");

    /** Drawn in human form too. */
    public static final Set<String> CATCH = Set.of("wolf_eyes", "tusks");

    private PieceNames() {
    }
}
