package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Draws the creature copy in a player's place. {@code RenderPlayerEvent.Pre} fires before the player model is touched (and for an invisible player too); when
 * the player has a body it is cancelled and the copy is drawn on a copy of the pose stack, so a draw that throws can leave nothing unbalanced behind. Any
 * exception ends in one warning and the player is drawn as themselves from then on.
 */
public final class BodyRenderEvents {
    private BodyRenderEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BodyRenderEvents::onRender);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> BodyRender.clearAll());
    }

    private static void onRender(RenderPlayerEvent.Pre e) {
        Player player = e.getEntity();
        LivingEntity copy = BodyRender.copyOf(player.getUUID()).orElse(null);
        if (copy == null || player.isSpectator()) {
            return;
        }
        try {
            PoseMirror.copy(player, copy, e.getPartialTick());
            PoseStack own = new PoseStack();
            own.last().pose().set(e.getPoseStack().last().pose());
            own.last().normal().set(e.getPoseStack().last().normal());
            Minecraft.getInstance().getEntityRenderDispatcher().render(copy, 0, 0, 0, copy.getYRot(), e.getPartialTick(), own, e.getMultiBufferSource(), e.getPackedLight());
            e.setCanceled(true);
            Form form = player.getData(RaceFormSaved.VIEW).form();
            if (form == Form.TRUE) {
                LookAssets.of(player.getData(RaceFormSaved.VIEW).family()).flatMap(LookAssets.LookSpec::held).ifPresent(spot ->
                        HeldItemSpot.draw(player, spot, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick()));
            }
        } catch (RuntimeException | LinkageError ex) {
            BodyRender.drawFailed(player.getUUID(), ex);
        }
    }
}
