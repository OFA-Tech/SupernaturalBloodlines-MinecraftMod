package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PiecesLayer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRenderEvents;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLookSync;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;

/** Client side of the race forms part. Only named from a client. */
public final class RaceFormsClient {
    private RaceFormsClient() {
    }

    /** The pieces layer goes on both player renderers (wide and slim arms). */
    @SuppressWarnings("unchecked")
    private static void addLayers(EntityRenderersEvent.AddLayers e) {
        Map<String, ModelPart> models = new HashMap<>();
        for (String name : PieceNames.ALL) {
            models.put(name, e.getEntityModels().bakeLayer(PieceModels.layer(name)).getChild("piece"));
        }
        for (PlayerSkin.Model skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new PiecesLayer((RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) (Object) renderer, models));
            }
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(new LookAssets()));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> PieceNames.ALL.forEach(n -> e.registerLayerDefinition(PieceModels.layer(n), () -> PieceModels.layerDefinition(n))));
        modBus.addListener(RaceFormsClient::addLayers);
        BodyRenderEvents.register();
        FormLookSync.register();
        FormClientView.installSender(form -> PacketDistributor.sendToServer(new FormNet.SwitchRequest((byte) (form == Form.HUMAN ? 1 : 0))));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> FormClientView.clear());
    }
}
