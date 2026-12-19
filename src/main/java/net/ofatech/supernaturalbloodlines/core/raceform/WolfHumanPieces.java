package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;

/**
 * What a werewolf wears in Werewolves' human form, drawn by us on the player's own bones (in place of Werewolves' ear-and-claw layer, which copies a vanilla pose and
 * misses every animation). The default is ears and claws in the colours of the Werewolves texture the player had, or their Ears colour (rule 1869: nobody's look
 * changes). The player's Human Form choices pick other shapes and the Teen Wolf shift (docs/art/canon/teen-wolf-werewolf.md); the pieces are werewolf-only names, so a
 * choice here never changes the race's own look out of the wolf form, and a race's choice in a shared slot never shows on the wolf. Pure.
 */
public final class WolfHumanPieces {
    public record Piece(String name, int tint) {
    }

    public static final String EARS = "werewolf_ears";
    public static final String CLAWS = "werewolf_claws";
    public static final String FANGS = "werewolf_fangs";
    public static final List<String> DEFAULTS = List.of(EARS, CLAWS);

    /** The pieces each slot offers, in tile order. */
    private static final Map<Slot, List<String>> OFFER = new EnumMap<>(Map.of(
            Slot.EARS, List.of(EARS, "werewolf_ears_pointed"),
            Slot.CLAWS, List.of(CLAWS, "werewolf_claws_long", "werewolf_claws_rough"),
            Slot.MOUTH, List.of(FANGS),
            Slot.HEAD, List.of("werewolf_brow"),
            Slot.MARKS, List.of("werewolf_sideburns")));
    public static final Set<Slot> SLOTS = Set.copyOf(OFFER.keySet());
    public static final Set<String> ALL = OFFER.values().stream().flatMap(List::stream).collect(Collectors.toUnmodifiableSet());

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

    /** The werewolf pieces a slot offers; a vampire kind's mouth has Vampirism's fangs instead (one fang set). */
    public static List<String> offered(Slot slot, boolean vampireKind) {
        List<String> out = OFFER.getOrDefault(slot, List.of());
        return vampireKind ? out.stream().filter(n -> !n.equals(FANGS)).toList() : out;
    }

    /** The werewolf default worn in a slot (the ears, the claws), or empty for a slot whose default is nothing. */
    public static String defaultIn(Slot slot) {
        return slot == Slot.EARS ? EARS : slot == Slot.CLAWS ? CLAWS : "";
    }

    /** Whether a choice names a werewolf piece: a thumbnail of it shows the wolf's human form. */
    public static boolean namesWolf(SlotChoice c) {
        return c.pieces().filter(l -> l.stream().anyMatch(ALL::contains)).isPresent();
    }

    /**
     * The pieces to draw. {@code skin} is Werewolves' ears skin number, {@code earsRgb} the Ears colour ({@link WolfFur#UNSET}: none), {@code human} the Human Form
     * choices; a slot whose choice names no werewolf piece is the werewolf default.
     */
    public static List<Piece> pieces(int skin, int earsRgb, FormChoices human, boolean vampireKind) {
        boolean custom = earsRgb != WolfFur.UNSET;
        int ear = custom ? Tint.CUSTOM | earsRgb : earColour(skin);
        int claw = custom ? Tint.CUSTOM | earsRgb : clawColour(skin);
        List<Piece> today = List.of(new Piece(EARS, ear), new Piece(CLAWS, claw));
        List<Piece> all = ALL.stream().map(n -> new Piece(n, OFFER.get(Slot.CLAWS).contains(n) ? claw : furred(n) ? ear : Tint.NONE)).toList();
        Map<Slot, SlotChoice> kept = new EnumMap<>(Slot.class);
        for (Slot slot : SLOTS) {
            SlotChoice c = human.of(slot);
            boolean raceOwn = c.pieces().filter(l -> !l.isEmpty() && l.stream().noneMatch(ALL::contains)).isPresent();
            kept.put(slot, raceOwn ? SlotChoice.DEFAULT : c);
        }
        return SlotLooks.resolve(today, all, Piece::name, Piece::tint, Piece::new, new FormChoices(kept), SLOTS).stream()
                .filter(p -> ALL.contains(p.name()) && !(vampireKind && p.name().equals(FANGS))).toList();
    }

    /** The wolf ears and the sideburns are fur: they take the ears' colour (the Teen Wolf ears and brow are skin, drawn in the skin's colour). */
    private static boolean furred(String piece) {
        return piece.equals(EARS) || piece.equals("werewolf_sideburns");
    }

    /** Only Werewolves' human form draws these pieces. A wolf-only choice becomes the race's default. */
    public static FormChoices withoutWolf(FormChoices human) {
        if (human.slots().values().stream().noneMatch(WolfHumanPieces::namesWolf)) {
            return human;
        }
        Map<Slot, SlotChoice> out = new EnumMap<>(Slot.class);
        human.slots().forEach((slot, c) -> {
            if (!namesWolf(c)) {
                out.put(slot, c);
            } else {
                List<String> race = c.pieces().orElseThrow().stream().filter(n -> !ALL.contains(n)).toList();
                if (!race.isEmpty()) {
                    out.put(slot, new SlotChoice(Optional.of(race), c.tint(), c.up(), c.forward(), c.size(), c.hideArmour(), c.sclera()));
                }
            }
        });
        return new FormChoices(out);
    }
}
