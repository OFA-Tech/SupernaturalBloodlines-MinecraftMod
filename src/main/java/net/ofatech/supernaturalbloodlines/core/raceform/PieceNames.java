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
            "gold_rim", "gold_bright", "storm_lines", "storm_short", "storm_wide",
            // head
            "horns_small", "horns_large", "horns_curved", "horn_single", "crown", "halo", "eye_stalk", "extra_eyes", "wolf_eyes", "kakugan", "gold_eyes", "ghoul_veins", "tusks", "mandibles", "antennae",
            "beast_ears", "fox_ears", "ears_pointed", "gill_fins", "skull_mask", "void_head", "tentacles_face", "leaf_crown",
            // back and tail
            "ogre_pair", "ogre_single", "ogre_short", "oni_pair", "oni_single", "oni_short",
            "crimson_eyes", "violet_eyes", "rose_eyes", "azure_eyes", "tear_lines", "tear_short", "tear_long",
            "milim_eyes_blue", "milim_eyes_slit", "milim_eyes_pale", "milim_horn_facet", "milim_horn_spire", "milim_horn_blade",
            "milim_wing_violet_bat", "milim_wing_violet_arch", "milim_wing_violet_fold",
            "wings_feathered", "wings_leather", "wings_insect", "tail_fox", "tails_fox_three", "tails_fox_six", "tails_fox_nine", "tail_lizard", "tail_wolf", "tail_monkey",
            "tail_scorpion", "crystal_shards", "flame_aura", "ghost_lower", "serpent_lower", "spider_lower",
            // over the whole body
            "fur_overlay", "scale_overlay", "bone_overlay", "chitin_overlay", "stone_overlay", "bark", "oni_skin", "metal_overlay", "doll_joints");

    /** The bodies of our own, drawn in place of the player. */
    public static final List<String> MODELS = List.of("dragon", "beetle", "mantis", "scorpion", "phoenix", "chimera", "treant", "beholder", "wisp",
            "slime_droplet", "slime_round", "slime_puddle", "slime_metal", "slime_demon", "slime_god", "storm_drake");

    /**
     * The bodies of ours a family offers as variants of its true form, by family id (the Body slot of the gallery). The family's own look (a creature of Tensura's, a
     * body) stays the default; a player picks one of these instead, and nobody's current look changes.
     */
    public static final java.util.Map<String, List<String>> BODY_VARIANTS = java.util.Map.of("slime",
            List.of("slime_droplet", "slime_round", "slime_puddle", "slime_metal", "slime_demon", "slime_god"));

    /** Every body of ours that is a gallery variant of some family. */
    public static final List<String> BODY_NAMES = BODY_VARIANTS.values().stream().flatMap(List::stream).distinct().toList();

    /**
     * The Hair slot's choices, one per colour of the slot palette in its order ({@code SlotCatalog.PALETTE}): they recolour the player's own hair and are never a piece
     * to draw. No race or character has one by default.
     */
    public static final List<String> HAIR_NAMES = List.of("hair_gold", "hair_cream", "hair_black", "hair_crimson", "hair_blue", "hair_green", "hair_silver", "hair_violet");

    /** Choices of a slot that are not pieces with geometry: bodies and hair colours. */
    public static final List<String> DRAKE = net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.DRAKE.values().stream().flatMap(List::stream).toList();
    public static final java.util.Set<String> VIRTUAL = java.util.stream.Stream.of(BODY_NAMES, HAIR_NAMES, DRAKE).flatMap(List::stream).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Drawn in human form too. */
    public static final Set<String> CATCH = Set.of("wolf_eyes", "tusks", "gold_eyes", "milim_eyes_blue", "milim_eyes_slit", "milim_eyes_pale");

    /**
     * Marks on the face with no model of their own: the texture is a mask in the skin's layout, drawn over the player's own head, so it sits on the
     * face whatever the head is made of and follows it wherever an animation moves it.
     */
    public static final Set<String> FACE = Set.of("wolf_eyes", "kakugan", "ghoul_veins", "gold_eyes",
            "crimson_eyes", "violet_eyes", "rose_eyes", "azure_eyes", "tear_lines", "tear_short", "tear_long",
            "milim_eyes_blue", "milim_eyes_slit", "milim_eyes_pale", "gold_rim", "gold_bright", "storm_lines", "storm_short", "storm_wide");

    /** Face marks painted over the skin in their own colours (a kakugan's black eyes, the veins); the others only add light. */
    public static final Set<String> FACE_PAINTED = FACE.stream().filter(n -> !n.equals("wolf_eyes")).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Face marks that glow: drawn once more with the additive eyes render type. */
    public static final Set<String> FACE_GLOW = Set.of("wolf_eyes", "kakugan");

    /** Worn on the top of the head: raised when the skin's hat layer carries hair over the head ({@link FaceOffsets#lift()}). */
    public static final Set<String> ON_TOP = Set.of("horns_small", "horns_large", "horns_curved", "horn_single", "milim_horn_facet", "milim_horn_spire", "milim_horn_blade", "ogre_pair", "ogre_single", "ogre_short", "oni_pair", "oni_single", "oni_short", "crown", "halo", "beast_ears", "fox_ears", "leaf_crown", "antennae");

    /** Worn at the eyes: moved to the rows the skin's eyes are on. */
    public static final Set<String> AT_EYES = Set.of("extra_eyes");

    /** Worn at the mouth: moved to the row the skin's mouth is on. */
    public static final Set<String> AT_MOUTH = Set.of("tusks", "mandibles", "tentacles_face");

    /** The right and left bones of a mouth piece, moved outward or inward with the width of the skin's mouth (tusks stand at its corners). */
    public static final java.util.Map<String, List<String>> MOUTH_CORNERS = java.util.Map.of("tusks", List.of("tusk_r", "tusk_l"), "mandibles", List.of("mandible_r", "mandible_l"));

    /** The pieces that have a geometry file and a model. */
    public static final List<String> GEOMETRY = ALL.stream().filter(n -> !FACE.contains(n)).toList();

    /** A body from the hips down that stands in for the player's legs. */
    public static final Set<String> LOWER = Set.of("ghost_lower", "serpent_lower", "spider_lower");

    /** The colour of a face piece unless a race asks for another. */
    public static final int FACE_TINT = 0xFFD060;

    /** True when one of these pieces is a lower body: the player's legs (and what is drawn on them) are left out. */
    public static boolean replacesLegs(java.util.Collection<String> pieces) {
        return pieces.stream().anyMatch(LOWER::contains);
    }

    private PieceNames() {
    }
}
