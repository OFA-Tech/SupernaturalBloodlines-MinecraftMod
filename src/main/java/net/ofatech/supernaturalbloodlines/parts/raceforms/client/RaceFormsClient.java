package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.LowerBodyEvents;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.ModelBodies;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PieceModels;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.PiecesLayer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRenderEvents;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLookSync;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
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
        Map<String, List<PieceModels.Mounted>> models = new HashMap<>();
        for (String name : PieceNames.GEOMETRY) {
            models.put(name, PieceModels.mounts(name, e.getEntityModels().bakeLayer(PieceModels.layer(name))));
        }
        ModelBodies.bake(e.getEntityModels());
        for (PlayerSkin.Model skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new PiecesLayer((RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) (Object) renderer, models));
            }
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(new LookAssets()));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            PieceNames.GEOMETRY.forEach(n -> e.registerLayerDefinition(PieceModels.layer(n), () -> PieceModels.layerDefinition(n)));
            ModelBodies.registerLayers(e);
        });
        modBus.addListener(RaceFormsClient::addLayers);
        BodyRenderEvents.register();
        LowerBodyEvents.register();
        FormLookSync.register();
        RacePreview.register();
        FormClientView.installSender(form -> PacketDistributor.sendToServer(new FormNet.SwitchRequest((byte) (form == Form.HUMAN ? 1 : 0))));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            FormClientView.clear();
            FormLooks.clearAll();
        });
    }
}
