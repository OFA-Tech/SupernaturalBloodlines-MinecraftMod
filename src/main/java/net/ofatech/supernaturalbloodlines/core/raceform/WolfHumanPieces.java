package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;

/**
 * What a werewolf wears in Werewolves' human form, drawn by us on the player's own bones (in place of Werewolves' ear-and-claw layer, which copies a vanilla pose and
 * misses every animation). The choices live in the wolf slots of Human Form ({@link Slot#wolf()}), picked on the Werewolves tab, so the race's own slots never change
 * them and they never change the race's look. The default is Werewolves' own ears and claws (their shapes, drawn by us) in the player's Werewolves preset or Ears colour
 * (rule 1869: nobody's look changes); our shapes and the Teen Wolf shift (docs/art/canon/teen-wolf-werewolf.md) are the other tiles. Pure.
 */
public final class WolfHumanPieces {
    public record Piece(String name, int tint) {
    }

    /** Werewolves' own ear and claw shapes (WerewolfEarsModel), drawn with its own textures: the default. */
    public static final String EARS = "werewolves_ears";
    public static final String CLAWS = "werewolves_claws";
    public static final String FANGS = "werewolf_fangs";
    public static final List<String> DEFAULTS = List.of(EARS, CLAWS);
    public static final Set<String> ORIGINALS = Set.of(EARS, CLAWS);

    /** The pieces each wolf slot offers, in tile order (None comes after them). */
    private static final Map<Slot, List<String>> OFFER = new EnumMap<>(Map.of(
            Slot.WOLF_EARS, List.of(EARS, "werewolf_ears", "werewolf_ears_pointed"),
            Slot.WOLF_CLAWS, List.of(CLAWS, "werewolf_claws", "werewolf_claws_long", "werewolf_claws_rough"),
            Slot.WOLF_MOUTH, List.of(FANGS),
            Slot.WOLF_HEAD, List.of("werewolf_brow"),
            Slot.WOLF_MARKS, List.of("werewolf_sideburns")));
    /** The Werewolves tab's slot tabs, in order. */
    public static final List<Slot> TABS = List.of(Slot.WOLF_EARS, Slot.WOLF_CLAWS, Slot.WOLF_MOUTH, Slot.WOLF_HEAD, Slot.WOLF_MARKS);
    public static final Set<String> ALL = OFFER.values().stream().flatMap(List::stream).collect(Collectors.toUnmodifiableSet());
    /** The slots the Ears colour (Werewolves' presets and Custom) recolours: ears, claws and the sideburns' fur. */
    public static final Set<Slot> COLOURED = Set.of(Slot.WOLF_EARS, Slot.WOLF_CLAWS, Slot.WOLF_MARKS);

    /** The brightest shade of the ears and of the claws on each of Werewolves' three ears-and-claws textures (werewolf/human/werewolf_ear_claws_N.png). */
    private static final int[] EAR = {0x301A10, 0x161A1A, 0x390202};
    private static final int[] CLAW = {0x131519, 0x0F1212, 0x131519};

    private WolfHumanPieces() {
    }

    public static int earColour(int skin) {
        return EAR[Math.max(0, Math.min(EAR.length - 1, skin))];
    }

    public static int clawColour(int skin) {
        return CLAW[Math.max(0, Math.min(CLAW.length - 1, skin))];
    }

    /** Werewolves' ears skin number as the texture index: an odd number is the nearest skin. */
    public static int skinIndex(int skin) {
        return Math.max(0, Math.min(EAR.length - 1, skin));
    }

    /** The Werewolves tab's slots for this player: no Fangs tab for a vampire kind, whose fangs are Vampirism's (one fang set). */
    public static List<Slot> tabs(boolean vampireKind) {
        return TABS.stream().filter(s -> !offered(s, vampireKind).isEmpty()).toList();
    }

    /** The pieces a wolf slot offers; a vampire kind's mouth has Vampirism's fangs instead (one fang set). */
    public static List<String> offered(Slot slot, boolean vampireKind) {
        List<String> out = OFFER.getOrDefault(slot, List.of());
        return vampireKind ? out.stream().filter(n -> !n.equals(FANGS)).toList() : out;
    }

    /** The werewolf default worn in a wolf slot (Werewolves' ears, its claws), or empty for a slot whose default is nothing. */
    public static String defaultIn(Slot slot) {
        return slot == Slot.WOLF_EARS ? EARS : slot == Slot.WOLF_CLAWS ? CLAWS : "";
    }

    /** The piece a wolf slot wears for this choice: its pick, the slot's default when there is none, empty for None. */
    public static Optional<String> worn(Slot slot, SlotChoice c, boolean vampireKind) {
        List<String> offer = offered(slot, vampireKind);
        Optional<String> picked = c.pieces().map(l -> l.stream().filter(offer::contains).findFirst().orElse(""));
        return picked.or(() -> Optional.of(defaultIn(slot))).filter(n -> !n.isEmpty() && offer.contains(n));
    }

    /**
     * The pieces to draw. {@code skin} is Werewolves' ears skin number, {@code earsRgb} the Ears colour ({@link WolfFur#UNSET}: none), {@code human} the Human Form
     * choices (only the wolf slots are read). Werewolves' own pieces carry no tint for a preset (their texture is that preset's), a Custom tint otherwise.
     */
    public static List<Piece> pieces(int skin, int earsRgb, FormChoices human, boolean vampireKind) {
        boolean custom = earsRgb != WolfFur.UNSET;
        List<Piece> out = new ArrayList<>();
        for (Slot slot : TABS) {
            SlotChoice choice = human.of(slot);
            worn(slot, choice, vampireKind).ifPresent(n -> {
                int colour = SlotChoice.isCustom(choice.tint()) ? choice.tint()
                        : SlotChoice.colourOf(choice.tint(), SlotCatalog.palette(n)).orElseGet(() -> tint(n, slot, skin, custom, earsRgb));
                out.add(new Piece(n, colour));
            });
        }
        return out;
    }

    private static int tint(String piece, Slot slot, int skin, boolean custom, int rgb) {
        if (ORIGINALS.contains(piece)) {
            return custom ? Tint.CUSTOM | rgb : Tint.NONE;
        }
        if (slot == Slot.WOLF_CLAWS) {
            return custom ? Tint.CUSTOM | rgb : clawColour(skin);
        }
        // our beast ears and the sideburns are fur in the ears' colour; the Teen Wolf ears, the brow and the fangs keep the skin's or their own
        return piece.equals("werewolf_ears") || piece.equals("werewolf_sideburns") ? custom ? Tint.CUSTOM | rgb : earColour(skin) : Tint.NONE;
    }

    /**
     * Saved data from before the wolf slots (this branch's first build kept werewolf pieces in the race's Ears, Claws, Mouth, Head and Marks): each werewolf piece moves
     * to its wolf slot, and a race slot that held nothing else goes back to the race's own look, as it was drawn then. Keys are the saved slot keys.
     */
    public static Map<String, SlotChoice> migrate(Map<String, SlotChoice> raw) {
        Map<String, SlotChoice> out = new HashMap<>(raw);
        for (Slot wolf : TABS) {
            String key = wolf.base().key();
            SlotChoice c = raw.get(key);
            if (c == null || c.pieces().isEmpty() || c.pieces().get().stream().noneMatch(ALL::contains)) {
                continue;
            }
            List<String> race = c.pieces().get().stream().filter(n -> !ALL.contains(n)).toList();
            out.putIfAbsent(wolf.key(), new SlotChoice(Optional.of(c.pieces().get().stream().filter(ALL::contains).toList()), c.tint(), c.up(), c.forward(),
                    c.size(), c.hideArmour(), -1));
            if (race.isEmpty()) {
                out.remove(key);
            } else {
                out.put(key, new SlotChoice(Optional.of(race), c.tint(), c.up(), c.forward(), c.size(), c.hideArmour(), c.sclera()));
            }
        }
        return out;
    }
}
