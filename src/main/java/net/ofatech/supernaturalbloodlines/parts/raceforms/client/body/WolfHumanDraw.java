package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.DisguiseAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * A player in Werewolves' human form is drawn by us: Werewolves' ear-and-claw layer steps aside for players ({@code WerewolfEarsMixin}) and {@link FormLooks} gives them
 * the {@link WolfHumanPieces} on their own bones, so the ears and claws follow every animation. Werewolves' mobs keep its layer. Without Werewolves, with the race forms
 * part off, in Mimicry or under Vampirism's Disguise nothing here applies.
 */
public final class WolfHumanDraw {
    private static volatile boolean on;

    private WolfHumanDraw() {
    }

    /** The race forms client is running (it draws the pieces): only then may Werewolves' layer step aside. */
    public static void enable() {
        on = true;
    }

    /** Whether we draw this player's Werewolves human form (and Werewolves' own layer must not). */
    public static boolean active(Player p) {
        return on && WolfLook.loaded() && WolfLook.current(p).filter("HUMAN"::equals).isPresent() && !DisguiseAside.active(p)
                && BodyChoice.decide(p.getData(MimicSaved.VIEW), p.isInvisible(), false) == BodyChoice.Choice.RACE;
    }

    /**
     * The gallery's Werewolves preview of the human form with this ears skin and colour ({@code fur} below 0: none) drawn as the world draws it: our pieces on the preview's
     * model. False when we do not draw the form (the race forms part off): the preview then draws Werewolves' own ears.
     */
    public static boolean drawPreview(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                      net.minecraft.client.player.AbstractClientPlayer p, net.minecraft.client.model.PlayerModel<?> model, int skin, int fur) {
        if (!on) {
            return false;
        }
        List<PieceRef> refs = WolfHumanPieces.pieces(skin, fur < 0 ? net.ofatech.supernaturalbloodlines.core.appearance.WolfFur.UNSET : fur,
                p.getData(AppearanceSaved.LOOKS).of(net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN), VampireLook.wearsFace(p)).stream()
                .map(w -> new PieceRef(w.name(), w.tint())).toList();
        return net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PiecesLayer.drawOn(pose, buffers, light, p, model, refs);
    }

    static List<PieceRef> pieces(Player p, FormChoices human) {
        int skin = WolfLook.read(p, "HUMAN").map(w -> w.skin()).orElse(0);
        int ears = p.getData(AppearanceSaved.FUR).of("HUMAN");
        return WolfHumanPieces.pieces(skin, ears, human, VampireLook.wearsFace(p)).stream().map(w -> new PieceRef(w.name(), w.tint())).toList();
    }
}
