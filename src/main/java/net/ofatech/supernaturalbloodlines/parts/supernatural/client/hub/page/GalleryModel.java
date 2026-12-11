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

/** What the gallery decides before it draws: which tab rows it owns, which slots it lists and how a slot's choice reads. Pure. */
public final class GalleryModel {
    /** One form tab; {@code inGallery} rows are drawn here, the others open the Appearance Studio on {@code tab}. */
    public record TabRow(String key, boolean inGallery, StudioTabs.Tab tab) {
    }

    private GalleryModel() {
    }

    public static List<TabRow> tabs(List<StudioTabs.Tab> studio) {
        return studio.stream().map(t -> new TabRow(t.kind().name().toLowerCase(Locale.ROOT) + (t.arg().isEmpty() ? "" : "_" + t.arg().toLowerCase(Locale.ROOT)),
                t.kind() == StudioTabs.Kind.HUMAN || t.kind() == StudioTabs.Kind.TRUE, t)).toList();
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
