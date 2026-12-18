package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.client.EyeColorClient;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.FlareState;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * The mood of a player's eyes on the client (owner 2026-12-13, {@link EyeLight#now}): their kind, their Eyes picks (a gallery tile or hover first), and whether they are
 * angry (Werewolves' human-form glow reasons), in a Werewolves form, or flaring ({@link FlareState}, from the server).
 */
public final class EyeMood {
    private EyeMood() {
    }

    public static EyeLight.Kind kind(Player p) {
        return EyeLight.kind(VampireLook.isHybrid(p), WolfEyes.colourOf(p).isPresent(), VampireLook.isVampire(p),
                net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(p).species());
    }

    /** A pure witch's eyes show her flare now (owner 2026-12-14): flaring, or her Glow (flare) box ticked; never in a gallery tile's picture. Empty for anyone else, or a calm witch. */
    public static java.util.Optional<net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare> witchFlare(Player p) {
        if (kind(p) != EyeLight.Kind.WITCH || thumbnail(p)) {
            return java.util.Optional.empty();
        }
        return NaturalEyes.out(raw(p), FlareState.on(p.getId())) ? java.util.Optional.of(p.getData(AppearanceSaved.WITCH_FLARE)) : java.util.Optional.empty();
    }

    /** Whether a gallery tile's picture of this player is being drawn: it shows the tile's own design, never the live flare or glow (#1930). */
    public static boolean thumbnail(Player p) {
        return FormLooks.eyeThumbnail(p.getUUID()).isPresent() || PreviewOverride.inVampireThumb(p.getUUID());
    }

    /** The Eyes slot choice as saved, the Glow (flare) box included: the form they are in, a gallery tile or hover first. */
    private static SlotChoice raw(Player p) {
        var thumb = FormLooks.eyeThumbnail(p.getUUID());
        if (thumb.isPresent()) {
            return thumb.get();
        }
        var view = PreviewOverride.view(p.getUUID(), p.getData(RaceFormSaved.VIEW));
        Form form = view.form() == Form.TRUE && !view.family().isEmpty() ? Form.TRUE : Form.HUMAN;
        FormChoices choices = PreviewOverride.choices(p.getUUID(), form, p.getData(AppearanceSaved.LOOKS));
        return choices.of(Slot.EYES);
    }

    /** The Eyes tile and calm picks the player shows now (the Glow box apart, {@link #glowBox}). */
    public static SlotChoice picks(Player p) {
        return NaturalEyes.calm(raw(p));
    }

    /**
     * Whether the Glow (flare) box is ticked (owner 2026-12-18): the box in the Eyes choice, or a glow kept from before the box moved there (Vampirism's Glowing, a hybrid's
     * glow, Werewolves' human-form glow). Never in a tile's picture, never for a plain human or a hunter.
     */
    public static boolean glowBox(Player p) {
        if (thumbnail(p)) {
            return false;
        }
        EyeLight.Kind k = kind(p);
        if (k == EyeLight.Kind.NONE) {
            return false;
        }
        if (NaturalEyes.flare(raw(p))) {
            return true;
        }
        return switch (k) {
            case WOLF -> net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN").map(w -> w.glowing()).orElse(false);
            case HYBRID, VAMPIRE -> PreviewOverride.vampireFor(p.getUUID()).or(() -> VampireLook.read(p)).map(v -> v.glowing()).orElse(false);
            default -> false;
        };
    }

    /** What the eyes show now; {@code glowChosen}: a glow the caller knows of besides the Glow box (anger in Werewolves' human form). */
    public static EyeLight.Eyes eyes(Player p, boolean glowChosen) {
        SlotChoice eyes = picks(p);
        int iris = NaturalEyes.calmIris(eyes);
        int sclera = SlotChoice.isCustom(eyes.sclera()) ? eyes.sclera() & 0xFFFFFF : -1;
        if (thumbnail(p)) {
            // a tile's picture: its own design only
            return new EyeLight.Eyes(iris, sclera, false);
        }
        return EyeLight.now(kind(p), iris, sclera, glowChosen || glowBox(p), EyeColorClient.angry(p), EyeColorClient.inWerewolfForm(p), FlareState.on(p.getId()));
    }

    /**
     * A pure vampire whose eyes flare now (an action, a feed, hunger, a fight, or the Glow (flare) box): its own eyes are drawn glowing by {@link VampireHead}, so the
     * Natural tile's flat paint must not cover them. Never in a tile's picture.
     */
    public static boolean vampireOut(Player p) {
        return kind(p) == EyeLight.Kind.VAMPIRE && !thumbnail(p) && (FlareState.on(p.getId()) || glowBox(p));
    }

    /** A werewolf-like whose iris takes the rank's colour now: angry, in a Werewolves form, flaring or with the Glow (flare) box ticked. */
    public static boolean ranked(Player p) {
        EyeLight.Kind k = kind(p);
        boolean wolfSide = k == EyeLight.Kind.WOLF || k == EyeLight.Kind.HYBRID;
        if (!wolfSide || thumbnail(p)) {
            return false;
        }
        return EyeColorClient.angry(p) || EyeColorClient.inWerewolfForm(p) || FlareState.on(p.getId()) || glowBox(p);
    }
}
