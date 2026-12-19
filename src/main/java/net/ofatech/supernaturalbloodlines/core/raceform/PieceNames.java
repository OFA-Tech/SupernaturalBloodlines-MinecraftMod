package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;
import java.util.Set;

/**
 * The shared parts a race is worn with, and the bodies of our own that stand in for a creature. Each piece has a geometry file
 * ({@code assets/.../race_forms/geo/pieces/<name>.json}) and a texture; each body has the same under {@code geo/models} and {@code textures/entity/race_forms/models}.
 * Both are made in Blockbench (tools/art/blockbench).
 */
public final class PieceNames {
    private static final net.ofatech.supernaturalbloodlines.core.appearance.ShowData SHOW = net.ofatech.supernaturalbloodlines.core.appearance.ShowData.get();

    private static final net.ofatech.supernaturalbloodlines.core.appearance.ShowData.Piece NO_PIECE = new net.ofatech.supernaturalbloodlines.core.appearance.ShowData.Piece(net.ofatech.supernaturalbloodlines.core.appearance.Slot.MARKS, false, false, false, false, List.of(), false, -1, false, false);

    private static final List<String> BASE = List.of(
            // head
            "horns_small", "horns_large", "horns_curved", "horn_single", "crown", "halo", "eye_stalk", "extra_eyes", "wolf_eyes", "kakugan", "gold_eyes", "ghoul_veins", "tusks", "mandibles", "antennae",
            "beast_ears", "fox_ears", "ears_pointed", "gill_fins", "skull_mask", "void_head", "tentacles_face", "leaf_crown",
            // back and tail
            "wings_feathered", "wings_leather", "wings_insect", "tail_fox", "tails_fox_three", "tails_fox_six", "tails_fox_nine", "tail_lizard", "tail_wolf", "tail_monkey",
            "tail_scorpion", "crystal_shards", "flame_aura", "ghost_lower", "serpent_lower", "spider_lower",
            // over the whole body
            "fur_overlay", "scale_overlay", "bone_overlay", "chitin_overlay", "stone_overlay", "bark", "oni_skin", "metal_overlay", "doll_joints");

    /** Every piece: the shared ones above, then the show pieces of {@code show_looks.json} in its order. */
    public static final List<String> ALL = java.util.stream.Stream.concat(BASE.stream(), SHOW.pieces().keySet().stream()).distinct().toList();

    /** The bodies of our own, drawn in place of the player. */
    public static final List<String> MODELS = java.util.stream.Stream.concat(
            java.util.stream.Stream.of("dragon", "beetle", "mantis", "scorpion", "phoenix", "chimera", "treant", "beholder", "wisp", "storm_drake", "golem", "automaton", "spider"),
            java.util.stream.Stream.concat(SHOW.bodies().values().stream().flatMap(b -> b.names().stream()), SHOW.oneFormBodies().keySet().stream())).distinct().toList();

    /**
     * The bodies of ours a family offers as variants of its true form, by family id (the Body slot of the gallery). The family's own look (a creature of Tensura's, a
     * body) stays the default; a player picks one of these instead, and nobody's current look changes.
     */
    public static final java.util.Map<String, List<String>> BODY_VARIANTS = SHOW.bodies().entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(java.util.Map.Entry::getKey, e -> e.getValue().names()));

    /** The families whose own race is offered all their bodies; for the others only a tree that reaches a show race listing them is. */
    public static final java.util.Set<String> BODY_FAMILIES_OFFERED = SHOW.bodies().entrySet().stream().filter(e -> e.getValue().offerWithFamily())
            .map(java.util.Map.Entry::getKey).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Every body of ours that is a gallery variant of some family. */
    public static final List<String> BODY_NAMES = BODY_VARIANTS.values().stream().flatMap(List::stream).distinct().toList();

    /**
     * The Hair slot's choices, one per colour of the slot palette in its order ({@code SlotCatalog.PALETTE}): they recolour the player's own hair and are never a piece
     * to draw. No race or character has one by default.
     */
    public static final List<String> HAIR_NAMES = List.of("hair_gold", "hair_cream", "hair_black", "hair_crimson", "hair_blue", "hair_green", "hair_silver", "hair_violet");

    /** Choices of a slot that are not pieces with geometry: bodies and hair colours. */
    public static final List<String> DRAKE = net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.DRAKE.values().stream().flatMap(List::stream).toList();
    /** The parts of the bodies worn on a formless race's one form (eye styles, colour slots): painted on the body, never drawn as pieces. */
    public static final List<String> ONE_FORM_PARTS = SHOW.oneFormBodies().values().stream().flatMap(b -> b.parts().values().stream()).flatMap(List::stream).toList();
    public static final java.util.Set<String> VIRTUAL = java.util.stream.Stream.of(BODY_NAMES, HAIR_NAMES, DRAKE, ONE_FORM_PARTS).flatMap(List::stream).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Drawn in human form too. */
    public static final Set<String> CATCH = with(Set.of("wolf_eyes", "tusks", "gold_eyes"), p -> p.catches());

    /**
     * Marks on the face with no model of their own: the texture is a mask in the skin's layout, drawn over the player's own head, so it sits on the
     * face whatever the head is made of and follows it wherever an animation moves it.
     */
    public static final Set<String> FACE = with(Set.of("wolf_eyes", "kakugan", "ghoul_veins", "gold_eyes", "carrion_stripes", "carrion_stripes_thin"), p -> p.face());

    /** Face marks painted over the skin in their own colours (a kakugan's black eyes, the veins); the others only add light. */
    public static final Set<String> FACE_PAINTED = FACE.stream().filter(n -> !n.equals("wolf_eyes") && !SHOW.pieces().getOrDefault(n, NO_PIECE).tinted()).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** Face marks painted in grey and drawn through a tint (the apex races): they take a Colour swatch like any grey piece, and the tint is the piece's own unless the player picks one. */
    public static final Set<String> FACE_TINTED = FACE.stream().filter(n -> SHOW.pieces().getOrDefault(n, NO_PIECE).tinted()).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** The colour a face piece is drawn in unless the player picks another: its own tint when the data gives one, else the gold of the older glowing marks. */
    public static int faceTint(String piece) {
        var p = SHOW.pieces().get(piece);
        return p != null && p.tinted() ? p.tint() : FACE_TINT;
    }

    /** Face marks that glow: drawn once more with the additive eyes render type. */
    public static final Set<String> FACE_GLOW = with(Set.of("wolf_eyes", "kakugan", "diablo_glow"), p -> p.glow());

    /** The glowing face pieces whose mask carries its own colours (a socket light is cyan): they glow in those, not in the gold tint of the older glowing marks. */
    public static final Set<String> FACE_GLOW_OWN_COLOUR = with(Set.of(), p -> p.glow() && !p.tinted());

    /** Worn on the top of the head: raised when the skin's hat layer carries hair over the head ({@link FaceOffsets#lift()}). */
    public static final Set<String> ON_TOP = with(Set.of("horns_small", "horns_large", "horns_curved", "horn_single", "crown", "halo", "beast_ears", "fox_ears", "leaf_crown", "antennae", "carrion_circlet", "carrion_band"), p -> p.onTop());

    /** Worn at the eyes: moved to the rows the skin's eyes are on. */
    public static final Set<String> AT_EYES = Set.of("extra_eyes", "werewolf_brow");

    /** Worn at the mouth: moved to the row the skin's mouth is on. */
    /** Pieces drawn in the colour of the player's own skin unless the player picks a colour: a goblin's ears on a skin that is not green. */
    /** Human-form pieces drawn in the Scales colour chosen for the race's draconic body (the Dragonewt's ear fins and scale skirt), their own tint without one. */
    public static final Set<String> SCALED_BY_CHOICE = Set.of("dnewt_fins_swept", "dnewt_fins_frilled", "dnewt_fins_short", "dnewt_skirt");

    public static final Set<String> SKIN_TONED = Set.of("goblin_ears", "goblin_ears_long", "goblin_ears_short", "elf_ears", "elf_ears_swept", "elf_ears_long",
            "ifrit_ears", "ifrit_ears_long", "ifrit_ears_small", "werewolf_brow", "werewolf_ears_pointed");

    /** Pieces painted in several real colours (a harpy's white and pink feathers with gold tips): a Colour swatch would multiply over all of them, so the row is not offered. */
    public static final Set<String> PAINTED_PIECES = with(Set.of("harpy_wings", "harpy_wings_folded", "harpy_wings_raised", "carrion_wings", "carrion_wings_folded", "carrion_wings_raised",
            "carrion_circlet", "djinn_crown_royal", "djinn_crown_sovereign", "djinn_crown_ascended", "djinn_crown_infinite", "djinn_crown_omniversal", "djinn_crown_primordial",
            "djinn_crown_trickster", "djinn_crown_wishbound"), p -> p.painted());

    /** Pieces drawn once more with the additive eyes render type, full bright (what the eyes of a spider use): the dark of the texture adds nothing, so only its bright lines glow. */
    public static final Set<String> GLOW_PASS = Set.of("ifrit_embers", "ifrit_embers_bright", "ifrit_embers_few");

    /** Bodies of ours painted in their own colours (an elemental's lights, the Salamander, the War Gnome): the race's tint, a spirit's pale glow, is not laid over them. */
    public static final Set<String> OWN_COLOUR_BODIES = Set.copyOf(BODY_VARIANTS.getOrDefault("spirit", List.of()));

    public static final Set<String> AT_MOUTH = Set.of("tusks", "mandibles", "tentacles_face", "orc_tusks", "orc_tusks_long", "orc_tusks_boar", "werewolf_fangs");

    /** The right and left bones of a mouth piece, moved outward or inward with the width of the skin's mouth (tusks stand at its corners). */
    public static final java.util.Map<String, List<String>> MOUTH_CORNERS = java.util.Map.of("tusks", List.of("tusk_r", "tusk_l"), "mandibles", List.of("mandible_r", "mandible_l"), "orc_tusks", List.of("tusk_r", "tusk_l"),
            "orc_tusks_long", List.of("tusk_r", "tusk_l"), "orc_tusks_boar", List.of("tusk_r", "tusk_l"));

    /** The pieces that have a geometry file and a model. */
    public static final List<String> GEOMETRY = ALL.stream().filter(n -> !FACE.contains(n)).toList();

    /** A body from the hips down that stands in for the player's legs. */
    public static final Set<String> LOWER = Set.of("ghost_lower", "serpent_lower", "spider_lower",
            "elemental_trail", "elemental_trail_coil", "undine_trails", "undine_trails_spray", "phantom_lower",
            "djinn_tail_whisper", "djinn_tail_royal", "djinn_tail_sovereign", "djinn_tail_ascended", "djinn_tail_infinite", "djinn_tail_omniversal", "djinn_tail_primordial",
            "djinn_tail_trickster", "djinn_tail_wishbound");

    /** The colour of a face piece unless a race asks for another. */
    public static final int FACE_TINT = 0xFFD060;

    /** True when one of these pieces is a lower body: the player's legs (and what is drawn on them) are left out. */
    public static boolean replacesLegs(java.util.Collection<String> pieces) {
        return pieces.stream().anyMatch(LOWER::contains);
    }

    /** The shared names plus the show pieces that have the flag. */
    private static Set<String> with(Set<String> shared, java.util.function.Predicate<net.ofatech.supernaturalbloodlines.core.appearance.ShowData.Piece> flag) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>(shared);
        SHOW.pieces().forEach((name, piece) -> {
            if (flag.test(piece)) {
                out.add(name);
            }
        });
        return java.util.Collections.unmodifiableSet(out);
    }

    private PieceNames() {
    }
}
