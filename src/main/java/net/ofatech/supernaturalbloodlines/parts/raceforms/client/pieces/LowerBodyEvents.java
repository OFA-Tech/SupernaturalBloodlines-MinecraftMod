package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;

/**
 * A race with a lower body (a spider's, a snake's, a wisp's) stands on it, not on the player's legs: they are left out of the draw, or they would swing through the
 * body they were meant to be replaced by. {@code RenderLivingEvent.Pre} fires after the renderer has set which parts are shown and before the model is drawn; the
 * renderer sets them all again for the next player.
 */
public final class LowerBodyEvents {
    private LowerBodyEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LowerBodyEvents::onRender);
    }

    private static void onRender(RenderLivingEvent.Pre<?, ?> e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer player) || !(e.getRenderer().getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        FormLooks.of(player.getUUID()).ifPresent(entry -> {
            if (PieceNames.replacesLegs(entry.pieces().stream().map(PieceRef::name).toList())) {
                model.leftLeg.visible = false;
                model.rightLeg.visible = false;
                model.leftPants.visible = false;
                model.rightPants.visible = false;
            }
        });
    }
}
