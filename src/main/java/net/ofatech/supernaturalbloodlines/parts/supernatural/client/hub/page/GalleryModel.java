package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeShapes;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/** What the gallery decides before it draws: the forms list, the group tabs, the slots of a group and how a slot's choice reads. Pure. */
public final class GalleryModel {
    /** The groups of options: the race's own pieces (with Vampirism's eyes, fangs and glow in its Eyes and Mouth slots) and Werewolves' wolf forms. */
    public enum Group { RACE, WEREWOLVES }

    /** One row of the Forms list: Human form, True form, a Werewolf form, Mimicry or Face fit. */
    public record FormRow(String key, StudioTabs.Kind kind, String arg) {
        public StudioTabs.Tab tab() {
            return new StudioTabs.Tab(kind, arg);
        }
    }

    /** One group tab; a group that is there but not the player's is greyed. */
    public record GroupTab(Group group, boolean available) {
    }

    private GalleryModel() {
    }

    /** Every tab the player has except Vampirism (that is a group, not a form). */
    public static List<FormRow> formRows(List<StudioTabs.Tab> studio) {
        return studio.stream().filter(t -> t.kind() != StudioTabs.Kind.VAMPIRE)
                .map(t -> new FormRow(t.kind().name().toLowerCase(Locale.ROOT) + (t.arg().isEmpty() ? "" : "_" + t.arg().toLowerCase(Locale.ROOT)), t.kind(), t.arg())).toList();
    }

    /** Your race always; Werewolves where the mod is there, greyed when the player owns no wolf form. Vampirism has no group: its tiles are in the race's Eyes and Mouth. */
    public static List<GroupTab> groups(List<StudioTabs.Tab> studio, boolean werewolvesThere) {
        List<GroupTab> out = new java.util.ArrayList<>();
        out.add(new GroupTab(Group.RACE, true));
        if (werewolvesThere) {
            out.add(new GroupTab(Group.WEREWOLVES, studio.stream().anyMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF)));
        }
        return out;
    }

    /** The slot tabs of a group: the race's own slots; the other groups have options, not slots. */
    public static List<Slot> slotTabs(Group group, Set<Slot> offered) {
        return group == Group.RACE ? slots(offered) : List.of();
    }

    /**
     * The race's slots that open for the player's kind even when the race's tree has nothing for them: a vampire kind (a Vampirism vampire, a hybrid, an Original hybrid,
     * a tribrid) gets Eyes (the eye styles, their colour and the glow) and Mouth (the fangs); a werewolf gets Eyes for its rank glow. A plain human gets neither.
     */
    public static Set<Slot> kindSlots(boolean vampire, boolean werewolf) {
        return vampire ? Set.of(Slot.EYES, Slot.MOUTH) : werewolf ? Set.of(Slot.EYES) : Set.of();
    }

    /**
     * The Human Form slots a player with Werewolves' human form gets for it (we draw that form): ears, claws, the Teen Wolf brow and sideburns, and the fangs unless the
     * player is a vampire kind, whose fangs are Vampirism's (one fang set).
     */
    public static Set<Slot> wolfHumanSlots(boolean vampire) {
        return net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.SLOTS.stream()
                .filter(s -> !net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.offered(s, vampire).isEmpty())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    /**
     * The Vampirism tiles a race slot shows a vampire kind: the eye styles in Eyes, the fangs in Mouth, none elsewhere. {@code rankEyes}: a hybrid kind, whose eyes are
     * always its rank's (a dark sclera round the rank iris), has no eye style tiles.
     */
    public static java.util.Optional<VampireTab> vampireTiles(Slot slot, boolean rankEyes) {
        return slot == Slot.EYES && !rankEyes ? java.util.Optional.of(VampireTab.EYES) : slot == Slot.MOUTH ? java.util.Optional.of(VampireTab.FANGS) : java.util.Optional.empty();
    }

    /**
     * Whether the player is a werewolf-like (owner 2026-12-13): a plain werewolf, or a hybrid kind (a hybrid, an Original hybrid, a tribrid). Calm, they pick eye type,
     * iris and sclera like anyone (the Rank swatch is their default iris); angry, transformed or flaring their iris takes the rank's colour. A hybrid kind has no Vampire
     * eyes tile: its eyes are the Iris and Sclera rows, the dark sclera its default.
     */
    public static boolean rankEyes(boolean vampire, boolean hybrid, boolean werewolf) {
        return werewolf || vampire && hybrid;
    }

    /** The slots the player can change, in the gallery's (enum) order. */
    public static List<Slot> slots(Set<Slot> offered) {
        return Arrays.stream(Slot.values()).filter(offered::contains).toList();
    }

    /** What a pane that is not about one slot is headed by: every section and group names itself, the race's own (all its slots locked) too. */
    public enum Heading { FACE, MIMICRY, WEREWOLVES, RACE }

    public static Heading headingOf(boolean face, boolean mimicry, Group group) {
        if (face) {
            return Heading.FACE;
        }
        if (mimicry) {
            return Heading.MIMICRY;
        }
        return switch (group) {
            case RACE -> Heading.RACE;
            case WEREWOLVES -> Heading.WEREWOLVES;
        };
    }

    /**
     * The form the big preview and the thumbnails are drawn in: the chosen form for the race's slots; the human form for the Face fit (a face is the player's own);
     * nothing (the player's real look) for Werewolves, whose wolf form is the real one when worn, and for Mimicry.
     */
    public static java.util.Optional<Form> previewForm(boolean face, boolean gallery, Group group, Form chosen) {
        if (face) {
            return java.util.Optional.of(Form.HUMAN);
        }
        if (!gallery) {
            return java.util.Optional.empty();
        }
        return switch (group) {
            case RACE -> java.util.Optional.of(chosen);
            case WEREWOLVES -> java.util.Optional.empty();
        };
    }

    /**
     * The three things a vampire changes: the fangs (Vampirism has 7 types), the eyes (one of the {@link EyeStyle}s, in the skin's own colour or a dark version of it:
     * stored together as Vampirism's eye number, {@code style * 2 + dark}) and whether the eyes glow.
     */
    public enum VampireTab {
        FANGS(7), EYES(EyeStyle.COUNT), GLOW(2);

        private final int tiles;

        VampireTab(int tiles) {
            this.tiles = tiles;
        }

        public int tiles() {
            return tiles;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How many tiles a Vampirism tab shows: the eyes are one tile (owner 2026-12-13: a tile is a type, the colour is the iris and sclera pickers under it). */
    public static int vampireTileCount(VampireTab tab) {
        return tab == VampireTab.EYES ? 1 : tab.tiles();
    }

    /** What one part of a vampire's eye is painted in: the skin's eye colour, the dark version of it, white, black, or (a sclera only) the skin left as it is. */
    public enum EyeShade {
        COLOUR, DARK, WHITE, BLACK, SKIN;

        boolean colour() {
            return this == COLOUR || this == DARK;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The shades an iris picker offers, and a sclera picker's. */
    public static final List<EyeShade> IRIS_SHADES = List.of(EyeShade.COLOUR, EyeShade.DARK, EyeShade.WHITE, EyeShade.BLACK);
    public static final List<EyeShade> SCLERA_SHADES = List.of(EyeShade.SKIN, EyeShade.WHITE, EyeShade.BLACK, EyeShade.COLOUR, EyeShade.DARK);

    /** A stored Vampirism eye number ({@code style * 2 + dark}) as {iris, sclera}. */
    public static EyeShade[] vampireShades(int stored) {
        EyeShade c = EyeStyle.dark(stored) ? EyeShade.DARK : EyeShade.COLOUR;
        return switch (EyeStyle.of(stored)) {
            case IRIS -> new EyeShade[] {c, EyeShade.SKIN};
            case IRIS_WHITE -> new EyeShade[] {c, EyeShade.WHITE};
            case IRIS_DARK -> new EyeShade[] {c, EyeShade.BLACK};
            case WHITE_IRIS -> new EyeShade[] {EyeShade.WHITE, c};
            case FULL -> new EyeShade[] {c, c};
            case SLIT -> new EyeShade[] {EyeShade.BLACK, c};
        };
    }

    /** The eye number of an iris and a sclera: each pair is exactly one of Vampirism's styles (a pair with no colour in it keeps the colour in the sclera). */
    public static int vampireStore(EyeShade iris, EyeShade sclera) {
        if (iris.colour()) {
            boolean dark = iris == EyeShade.DARK;
            EyeStyle style = switch (sclera) {
                case SKIN -> EyeStyle.IRIS;
                case WHITE -> EyeStyle.IRIS_WHITE;
                case BLACK -> EyeStyle.IRIS_DARK;
                default -> EyeStyle.FULL;
            };
            return style.store(dark);
        }
        return (iris == EyeShade.BLACK ? EyeStyle.SLIT : EyeStyle.WHITE_IRIS).store(sclera == EyeShade.DARK);
    }

    /**
     * The eye number after picking {@code shade} for the iris ({@code iris} true) or the sclera: a white or black iris moves the colour into the sclera, a skin, white
     * or black sclera moves it back into the iris, and colour in both stays one colour (full). Skin is no iris: picking it changes nothing.
     */
    public static int vampirePick(int stored, boolean iris, EyeShade shade) {
        EyeShade[] now = vampireShades(stored);
        EyeShade colour = EyeStyle.dark(stored) ? EyeShade.DARK : EyeShade.COLOUR;
        EyeShade i = now[0];
        EyeShade s = now[1];
        if (iris) {
            if (shade == EyeShade.SKIN) {
                return EyeStyle.normalise(stored);
            }
            if (shade.colour()) {
                s = s.colour() ? shade : s;
            } else if (!s.colour()) {
                s = colour;
            }
            i = shade;
        } else {
            if (shade.colour()) {
                i = i.colour() ? shade : i;
            } else if (!i.colour()) {
                i = colour;
            }
            s = shade;
        }
        return vampireStore(i, s);
    }

    /** Vampirism's own blank fang type: no fangs drawn (fang type 6). */
    public static final int BLANK_FANGS = 6;

    /** What a vampire wears when tile {@code index} of {@code tab} is chosen: the other two things stay as they are. Glow tile 0 is "On", 1 is "Off". */
    public static LookPreset.Vampire vampireWith(VampireTab tab, int index, LookPreset.Vampire now) {
        int i = Math.max(0, Math.min(tab.tiles() - 1, index));
        return switch (tab) {
            case FANGS -> new LookPreset.Vampire(i, now.eye(), now.glowing());
            case EYES -> new LookPreset.Vampire(now.fang(), EyeStyle.values()[i].store(EyeStyle.dark(now.eye())), now.glowing());
            case GLOW -> new LookPreset.Vampire(now.fang(), now.eye(), i == 0);
        };
    }

    /** What the vampire wears when the eye colour is changed to the skin's own ({@code dark} false) or the dark version: the style, the fangs and the glow stay. */
    public static LookPreset.Vampire vampireColour(boolean dark, LookPreset.Vampire now) {
        return new LookPreset.Vampire(now.fang(), EyeStyle.of(now.eye()).store(dark), now.glowing());
    }

    /** Whether tile {@code index} of {@code tab} is what the vampire wears now. */
    public static boolean vampireChosen(VampireTab tab, int index, LookPreset.Vampire now) {
        return switch (tab) {
            case FANGS -> now.fang() == index;
            case EYES -> EyeStyle.of(now.eye()).ordinal() == index;
            case GLOW -> now.glowing() == (index == 0);
        };
    }

    /** The three things a werewolf changes in a form: the skin (Werewolves' own number of them), the eyes (9) and whether the eyes glow. */
    public enum WolfTab {
        SKIN, EYES, GLOW;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Werewolves has nine eye types; every wolf form shares them. */
    public static final int WOLF_EYES = 9;

    /**
     * The eye colour is the rank's, never chosen, and a wolf form always glows: a wolf form has its skin and the shape of its eyes. The human form has its ears and claws
     * and whether its eyes glow (they show the rank's colour while the wolf is angry or when this is on).
     */
    public static List<WolfTab> wolfTabs(String form) {
        return "HUMAN".equals(form) ? List.of(WolfTab.SKIN, WolfTab.GLOW) : List.of(WolfTab.SKIN, WolfTab.EYES);
    }

    /** What Werewolves 2.0 has when it cannot be asked: three ears-and-claws skins for the human form, eleven for each wolf. */
    public static int defaultWolfSkins(String form) {
        return "HUMAN".equals(form) ? 3 : 11;
    }

    /** How many tiles a wolf tab has: one per skin, one per eye shape, and On and Off. */
    public static int wolfTiles(WolfTab tab, int skins) {
        return switch (tab) {
            case SKIN -> skins;
            case EYES -> WolfEyeShapes.COUNT;
            case GLOW -> 2;
        };
    }

    /** What the werewolf wears in this form when tile {@code index} of {@code tab} is chosen: the other two things stay. Glow tile 0 is "On", 1 is "Off". */
    public static LookPreset.Wolf wolfWith(WolfTab tab, int index, int skins, LookPreset.Wolf now) {
        int i = Math.max(0, Math.min(wolfTiles(tab, skins) - 1, index));
        return switch (tab) {
            case SKIN -> new LookPreset.Wolf(i, now.eye(), now.glowing());
            case EYES -> new LookPreset.Wolf(now.skin(), WolfEyeShapes.typeOf(i), now.glowing());
            case GLOW -> new LookPreset.Wolf(now.skin(), now.eye(), i == 0);
        };
    }

    /** Whether tile {@code index} of {@code tab} is what the werewolf wears now. */
    public static boolean wolfChosen(WolfTab tab, int index, LookPreset.Wolf now) {
        return switch (tab) {
            case SKIN -> now.skin() == index;
            case EYES -> WolfEyeShapes.shape(now.eye()) == index;
            case GLOW -> now.glowing() == (index == 0);
        };
    }

    /** Whether skin tile {@code index} is what the werewolf wears: a custom fur colour ({@code fur} 0 or more) replaces every numbered skin. */
    public static boolean wolfSkinChosen(int index, LookPreset.Wolf now, int fur) {
        return fur < 0 && now.skin() == index;
    }

    /** The custom fur colour a picture shows: none while it shows one of the numbered skins (a skin tile, or the Skin tab's hover), else the one the player has. */
    public static int furDrawn(WolfTab tab, boolean presetShown, int stored) {
        return tab == WolfTab.SKIN && presetShown ? -1 : stored;
    }

    /**
     * What the human-form row of a race with no forms stands for (the True Dragonewt): its one form, worn as the body picked there ({@code "dnewt_draconic"}), or the race's
     * own look ({@code ""}); empty for a race with forms, whose row is its human form.
     */
    public static java.util.Optional<String> oneFormBody(boolean oneForm, java.util.Optional<String> worn) {
        return oneForm ? java.util.Optional.of(worn.orElse("")) : java.util.Optional.empty();
    }

    /** A tile's name as drawn: at most two lines inside the tile, cut with an ellipsis when it does not fit ({@code cut}: the tooltip has it whole), and the star badge. */
    public record TileText(List<String> lines, boolean cut, boolean badge) {
    }

    /** Owner 2026-12-13: the star is a badge in the tile's top-right corner, never text before the name, so a starred name lays out as an unstarred one. */
    public static TileText tileText(String name, boolean starred, int width, java.util.function.ToIntFunction<String> measure) {
        List<String> lines = net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit.wrap(name, width, 2, measure);
        return new TileText(lines, net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit.isCut(lines), starred);
    }

    /** The lang key suffix of what a slot's choice reads as: {@code race}, {@code none}, {@code piece} or {@code mixed}. */
    public static String valueLabel(SlotChoice c) {
        return c.pieces().map(l -> l.isEmpty() ? "none" : l.size() == 1 ? "piece" : "mixed").orElse("race");
    }

    /** The race's own pieces in a slot as the form shows them: in a human form of a race with its own body only the catches. */
    public static List<String> raceInSlot(Slot slot, List<String> racePieces, boolean humanForm, boolean humanBodied) {
        if (slot == Slot.HAIR) {
            return List.of();
        }
        if (slot == Slot.BODY) {
            // the race's own body (a creature of Tensura's, a body of ours) is the first tile of the true form's Body slot; a human form has no body to change
            return humanForm ? List.of() : List.of("default_body");
        }
        return racePieces.stream().filter(n -> SlotCatalog.slotOf(n).filter(slot::equals).isPresent())
                .filter(n -> !humanForm || humanBodied || PieceNames.CATCH.contains(n)).toList();
    }
}
