package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.HiddenPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PieceHide;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * The server's side of the Appearance Studio: every request is judged here, nothing is trusted from the client. Cosmetic only: none of it touches the race, the
 * perception or a rule. A section whose mod or part is absent refuses (returns false) and changes nothing.
 */
public final class AppearanceService {
    private static volatile BiConsumer<ServerPlayer, String> mimic = (p, text) -> { };

    private AppearanceService() {
    }

    /** The mimicry part installs how a preset takes a form (its text, empty to return to the own shape). */
    public static void installMimic(BiConsumer<ServerPlayer, String> assume) {
        mimic = assume == null ? (p, t) -> { } : assume;
    }

    public static boolean piecesOn() {
        return EnabledParts.isEnabled("raceForms");
    }

    public static boolean mimicryOn() {
        return EnabledParts.isEnabled("mimicry");
    }

    /** Hides or shows one piece; false for an unknown piece or with the race forms part off. */
    public static boolean toggle(ServerPlayer p, String piece, boolean hide) {
        if (!piecesOn() || piece == null || !PieceHide.sanitize(java.util.List.of(piece)).contains(piece)) {
            return false;
        }
        HiddenPieces now = p.getData(AppearanceSaved.HIDDEN);
        HiddenPieces next = now.with(piece, hide);
        if (!next.equals(now)) {
            p.setData(AppearanceSaved.HIDDEN, next);
        }
        return true;
    }

    /** Shows ({@code show}) or stops showing a true-form piece in Human Form; false for an unknown piece or with the race forms part off. */
    public static boolean show(ServerPlayer p, String piece, boolean show) {
        if (!piecesOn() || piece == null || !PieceHide.sanitize(java.util.List.of(piece)).contains(piece)) {
            return false;
        }
        HiddenPieces now = p.getData(AppearanceSaved.SHOWN);
        HiddenPieces next = now.with(piece, show);
        if (!next.equals(now)) {
            p.setData(AppearanceSaved.SHOWN, next);
        }
        return true;
    }

    /** Sets the Face fit nudges (cleaned); false with the race forms part off. The face marks and pieces that use them are that part's. */
    public static boolean setFace(ServerPlayer p, FaceFit fit) {
        if (!piecesOn() || fit == null) {
            return false;
        }
        FaceFit clean = fit.sanitized();
        if (!clean.equals(p.getData(AppearanceSaved.FACE_FIT))) {
            p.setData(AppearanceSaved.FACE_FIT, clean);
        }
        return true;
    }

    /**
     * The race the player has right now, read from the race mod (race forms installs it): the tree sent to the client can lag a race change by a tick, and a reset
     * must not write the old race's defaults. Empty until installed.
     */
    public static volatile java.util.function.Function<ServerPlayer, Optional<String>> raceOf = p -> Optional.empty();

    /** Told when a player's gallery choices change (race forms installs it): a picked body can change the true form's box. */
    public static volatile java.util.function.Consumer<ServerPlayer> looksChanged = p -> { };

    private static void setLooks(ServerPlayer p, LookChoices looks) {
        p.setData(AppearanceSaved.LOOKS, looks);
        looksChanged.accept(p);
    }

    /** The player's whole evolution tree as the server works it out from their race now (race forms installs it); empty until installed. */
    public static volatile java.util.function.Function<ServerPlayer, List<String>> treeOf = p -> p.getData(AppearanceSaved.TREE);

    /** Whether the server lets this player wear this body of ours: the same rule the gallery offers it by, read from the tree the server knows, not what a client says. */
    public static boolean bodyAllowed(ServerPlayer p, String body) {
        List<String> tree = treeOf.apply(p);
        String race = raceOf.apply(p).orElseGet(() -> tree.isEmpty() ? "" : SlotOffer.raceOf(tree.getFirst()));
        String family = tree.stream().filter(e -> SlotOffer.raceOf(e).equals(race)).map(SlotOffer::familyOf).findFirst().orElse("");
        return ShowLooks.bodyReached(family, race, tree, body);
    }

    /** Stores what the player chose for one slot of one form, cleaned against that slot; false for a missing choice, a body their tree does not reach, or with the race forms part off. */
    public static boolean choose(ServerPlayer p, Form form, Slot slot, SlotChoice choice) {
        if (!piecesOn() || form == null || slot == null || choice == null) {
            return false;
        }
        if (slot.wolf() && (form != Form.HUMAN || !WolfLook.isWerewolf(p) || slot == Slot.WOLF_MOUTH && VampireLook.wearsFace(p))) {
            return false;
        }
        if (slot == Slot.BODY && choice.pieces().orElse(List.of()).stream().anyMatch(n -> !bodyAllowed(p, n))) {
            return false;
        }
        LookChoices now = p.getData(AppearanceSaved.LOOKS);
        LookChoices next = form == Form.HUMAN && slot == Slot.BODY
                ? ShowLooks.pickBody(now, raceOf.apply(p).orElse(""), choice.cleaned(slot)) : now.with(form, slot, choice.cleaned(slot));
        if (!next.equals(now)) {
            setLooks(p, next);
        }
        return true;
    }

    /** Back to the race's own look in one form; in Human Form the old hidden and shown sets go too, so "race default" is what is drawn. False with the race forms part off. */
    public static boolean reset(ServerPlayer p, Form form) {
        if (!piecesOn() || form == null) {
            return false;
        }
        LookChoices now = p.getData(AppearanceSaved.LOOKS);
        var tree = p.getData(AppearanceSaved.TREE);
        String race = raceOf.apply(p).orElseGet(() -> tree.isEmpty() ? "" : SlotOffer.raceOf(tree.getFirst()));
        LookChoices next = ShowLooks.reset(now, race, form);
        if (!next.equals(now)) {
            setLooks(p, next);
        }
        if (form == Form.HUMAN) {
            if (!p.getData(AppearanceSaved.HIDDEN).names().isEmpty()) {
                p.setData(AppearanceSaved.HIDDEN, HiddenPieces.NONE);
            }
            if (!p.getData(AppearanceSaved.SHOWN).names().isEmpty()) {
                p.setData(AppearanceSaved.SHOWN, HiddenPieces.NONE);
            }
        }
        return true;
    }

    /** A new race starts from its own look: the gallery's choices and the hidden and shown pieces go; the Face fit and the saved looks stay. */
    public static void clearForNewRace(ServerPlayer p) {
        if (!p.getData(AppearanceSaved.LOOKS).isEmpty()) {
            setLooks(p, LookChoices.EMPTY);
        }
        if (!p.getData(AppearanceSaved.HIDDEN).names().isEmpty()) {
            p.setData(AppearanceSaved.HIDDEN, HiddenPieces.NONE);
        }
        if (!p.getData(AppearanceSaved.SHOWN).names().isEmpty()) {
            p.setData(AppearanceSaved.SHOWN, HiddenPieces.NONE);
        }
    }

    public static boolean setVampire(ServerPlayer p, LookPreset.Vampire v) {
        return VampireLook.write(p, v);
    }

    public static boolean setWolf(ServerPlayer p, String form, LookPreset.Wolf w) {
        return StudioTabs.WOLF_FORMS.contains(form) && WolfLook.write(p, form, w);
    }

    /**
     * Sets the fur colour of a wolf form the player owns (the beast or the survivalist); a negative colour goes back to Werewolves' own skin. False, changing nothing,
     * for a form with no fur, one the player does not own or a colour outside 0 to 0xFFFFFF.
     */
    public static boolean setFur(ServerPlayer p, String form, int rgb) {
        if (!WolfFur.hasFur(form) || rgb > 0xFFFFFF || !WolfLook.owned(p).contains(form)) {
            return false;
        }
        WolfFur now = p.getData(AppearanceSaved.FUR);
        WolfFur next = now.with(form, rgb);
        if (!next.equals(now)) {
            p.setData(AppearanceSaved.FUR, next);
        }
        return true;
    }

    /** A pure witch's flare choice; an unknown number reads as the default ({@link WitchFlare#of}). Only a pure witch's eyes draw it. */
    public static void setWitchFlare(ServerPlayer p, int choice) {
        WitchFlare next = WitchFlare.of(choice);
        if (next != p.getData(AppearanceSaved.WITCH_FLARE)) {
            p.setData(AppearanceSaved.WITCH_FLARE, next);
        }
    }

    /** The look the player has now, as a preset with this name. */
    public static LookPreset capture(ServerPlayer p, String name) {
        Map<String, LookPreset.Wolf> wolves = new TreeMap<>();
        for (String form : WolfLook.owned(p)) {
            WolfLook.read(p, form).ifPresent(w -> wolves.put(form, w));
        }
        Optional<String> form = mimicryOn() ? p.getData(MimicSaved.VIEW).form().map(MimicKey::text) : Optional.empty();
        WolfFur furData = WolfLook.loaded() ? p.getData(AppearanceSaved.FUR) : WolfFur.NONE;
        Optional<WolfFur> furOpt = furData.equals(WolfFur.NONE) ? Optional.empty() : Optional.of(furData);
        return new LookPreset(name, piecesOn() ? p.getData(AppearanceSaved.HIDDEN).names() : java.util.Set.of(),
                VampireLook.wearsFace(p) ? VampireLook.read(p) : Optional.empty(), wolves, form, piecesOn() ? p.getData(AppearanceSaved.FACE_FIT) : FaceFit.AUTO,
                piecesOn() ? p.getData(AppearanceSaved.LOOKS) : LookChoices.EMPTY, furOpt).sanitized();
    }

    /** Saves the current look in a slot; false for a slot out of range. */
    public static boolean save(ServerPlayer p, int slot, String name) {
        PresetBook book = p.getData(AppearanceSaved.PRESETS);
        if (!book.valid(slot)) {
            return false;
        }
        String clean = LookPreset.cleanName(name);
        p.setData(AppearanceSaved.PRESETS, book.with(slot, capture(p, clean.isEmpty() ? "Look " + (slot + 1) : clean)));
        return true;
    }

    public static boolean clear(ServerPlayer p, int slot) {
        PresetBook book = p.getData(AppearanceSaved.PRESETS);
        if (!book.valid(slot)) {
            return false;
        }
        p.setData(AppearanceSaved.PRESETS, book.with(slot, LookPreset.EMPTY));
        return true;
    }

    /** Applies what a slot holds that this server can: the rest is skipped. False for an empty slot or one out of range. */
    public static boolean apply(ServerPlayer p, int slot) {
        LookPreset preset = p.getData(AppearanceSaved.PRESETS).slot(slot);
        if (preset.isEmpty()) {
            return false;
        }
        LookPreset use = preset.sanitized().allowing(piecesOn(), ModList.get().isLoaded("vampirism"), WolfLook.loaded(), mimicryOn());
        if (piecesOn()) {
            p.setData(AppearanceSaved.HIDDEN, new HiddenPieces(use.hidden()));
            setFace(p, use.face());
            setLooks(p, use.looks().withBodiesAllowedBy(n -> bodyAllowed(p, n)));
        }
        use.vampire().ifPresent(v -> VampireLook.write(p, v));
        use.wolf().forEach((form, w) -> WolfLook.write(p, form, w));
        use.fur().ifPresent(f -> p.setData(AppearanceSaved.FUR, f));
        use.mimicVariant().ifPresent(text -> mimic.accept(p, text));
        return true;
    }
}
