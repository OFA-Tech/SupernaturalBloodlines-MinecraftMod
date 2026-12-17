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

    /**
     * A pure witch's eyes show her flare now (owner 2026-12-14): flaring, or wearing Supernatural; in a gallery tile's picture only on Supernatural's own tile. Empty for
     * anyone else, or a calm witch.
     */
    public static java.util.Optional<net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare> witchFlare(Player p) {
        if (kind(p) != EyeLight.Kind.WITCH) {
            return java.util.Optional.empty();
        }
        boolean thumb = FormLooks.eyeThumbnail(p.getUUID()).isPresent();
        boolean out = thumb ? NaturalEyes.supernatural(picks(p)) : NaturalEyes.out(picks(p), FlareState.on(p.getId()));
        return out ? java.util.Optional.of(p.getData(AppearanceSaved.WITCH_FLARE)) : java.util.Optional.empty();
    }

    /** The Eyes slot choice the player shows now: the form they are in, a gallery tile or hover first. */
    public static SlotChoice picks(Player p) {
        var thumb = FormLooks.eyeThumbnail(p.getUUID());
        if (thumb.isPresent()) {
            return thumb.get();
        }
        var view = PreviewOverride.view(p.getUUID(), p.getData(RaceFormSaved.VIEW));
        Form form = view.form() == Form.TRUE && !view.family().isEmpty() ? Form.TRUE : Form.HUMAN;
        FormChoices choices = PreviewOverride.choices(p.getUUID(), form, p.getData(AppearanceSaved.LOOKS));
        return choices.of(Slot.EYES);
    }

    public static EyeLight.Eyes eyes(Player p, boolean glowChosen) {
        SlotChoice eyes = picks(p);
        int tint = eyes.tint();
        int iris = SlotChoice.isCustom(tint) ? tint & 0xFFFFFF : -1;
        int sclera = SlotChoice.isCustom(eyes.sclera()) ? eyes.sclera() & 0xFFFFFF : -1;
        boolean rank = tint == SlotChoice.RANK;
        if (FormLooks.eyeThumbnail(p.getUUID()).isPresent()) {
            // a tile's picture: its own design only (Supernatural is the flare's look, never the live one)
            if (NaturalEyes.supernatural(eyes)) {
                return EyeLight.now(kind(p), iris, sclera, false, false, false, true);
            }
            // the Rank swatch on a Natural tile: its iris in the rank's colour, calm (#1925)
            return rank && NaturalEyes.rank(eyes) ? new EyeLight.Eyes(-1, sclera, false) : new EyeLight.Eyes(iris, sclera, false);
        }
        EyeLight.Kind k = kind(p);
        // a pure werewolf's calm eyes follow the Rank swatch even with no tile on it (owner 2026-12-16)
        boolean rankNow = rank && k == EyeLight.Kind.WOLF && !FormLooks.vampireEyes(p);
        return EyeLight.now(k, iris, sclera, glowChosen || rankNow, EyeColorClient.angry(p), EyeColorClient.inWerewolfForm(p),
                NaturalEyes.out(eyes, FlareState.on(p.getId())), rankNow);
    }

    /** A werewolf-like whose iris takes the rank's colour now: angry, in a Werewolves form, flaring or wearing Supernatural (#1925). */
    public static boolean ranked(Player p) {
        EyeLight.Kind k = kind(p);
        boolean wolfSide = k == EyeLight.Kind.WOLF || k == EyeLight.Kind.HYBRID;
        if (FormLooks.eyeThumbnail(p.getUUID()).isPresent()) {
            return wolfSide && NaturalEyes.supernatural(picks(p));
        }
        return wolfSide && (EyeColorClient.angry(p) || EyeColorClient.inWerewolfForm(p) || NaturalEyes.out(picks(p), FlareState.on(p.getId())));
    }
}
