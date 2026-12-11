package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;

/** What the gallery decides before it draws: the forms list, the group tabs, the slots of a group and how a slot's choice reads. Pure. */
public final class GalleryModel {
    /** The three groups of options: the race's own pieces, Vampirism's and Werewolves'. */
    public enum Group { RACE, VAMPIRISM, WEREWOLVES }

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

    /** Your race always; Vampirism and Werewolves where the mod is there, greyed when the player is neither a vampire nor owns a wolf form. */
    public static List<GroupTab> groups(List<StudioTabs.Tab> studio, boolean vampirismThere, boolean werewolvesThere) {
        List<GroupTab> out = new java.util.ArrayList<>();
        out.add(new GroupTab(Group.RACE, true));
        if (vampirismThere) {
            out.add(new GroupTab(Group.VAMPIRISM, studio.stream().anyMatch(t -> t.kind() == StudioTabs.Kind.VAMPIRE)));
        }
        if (werewolvesThere) {
            out.add(new GroupTab(Group.WEREWOLVES, studio.stream().anyMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF)));
        }
        return out;
    }

    /** The slot tabs of a group: the race's own slots; the other groups have options, not slots. */
    public static List<Slot> slotTabs(Group group, Set<Slot> offered) {
        return group == Group.RACE ? slots(offered) : List.of();
    }

    /** The slots the player can change, in the gallery's (enum) order. */
    public static List<Slot> slots(Set<Slot> offered) {
        return Arrays.stream(Slot.values()).filter(offered::contains).toList();
    }

    /** The lang key suffix of what a slot's choice reads as: {@code race}, {@code none}, {@code piece} or {@code mixed}. */
    public static String valueLabel(SlotChoice c) {
        return c.pieces().map(l -> l.isEmpty() ? "none" : l.size() == 1 ? "piece" : "mixed").orElse("race");
    }

    /** The race's own pieces in a slot as the form shows them: in a human form of a race with its own body only the catches. */
    public static List<String> raceInSlot(Slot slot, List<String> racePieces, boolean humanForm, boolean humanBodied) {
        return racePieces.stream().filter(n -> SlotCatalog.slotOf(n).filter(slot::equals).isPresent())
                .filter(n -> !humanForm || humanBodied || PieceNames.CATCH.contains(n)).toList();
    }
}
