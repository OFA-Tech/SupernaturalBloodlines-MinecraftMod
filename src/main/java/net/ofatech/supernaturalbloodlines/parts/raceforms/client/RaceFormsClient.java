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
                renderer.addLayer(new PiecesLayer((RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) (Object) renderer, models, skin == PlayerSkin.Model.SLIM));
            }
        }
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.VampireHead.layerInstalled();
    }

    /** The pieces of the viewer's race that draw in a human-like form: a family's catches, or a human-like race's marks. */
    private static List<String> hideable() {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }
        String race = FormLookSync.raceOf(player);
        var view = player.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.VIEW);
        List<LookAssets.PieceRef> refs = view.family().isEmpty() ? LookAssets.worn(race)
                : LookAssets.of(view.family()).map(spec -> net.ofatech.supernaturalbloodlines.core.appearance.PieceHide.offered(spec.of(race).pieces(), LookAssets.PieceRef::name, spec.of(race).humanBodied())).orElse(List.of());
        return refs.stream().map(LookAssets.PieceRef::name).filter(PieceNames.ALL::contains).distinct().toList();
    }

    /** Puts the real race hook back (the dev screenshots swap in stand-ins and need the real one for the shots that show a real race). */
    public static void installRaceHook() {
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installRace(RaceFormsClient::racePieces);
    }

    /** All the pieces of the viewer's race (a family's true form, or a human-like race's marks) and whether its true form is a human body: the gallery's starting point. */
    private static net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces racePieces() {
        var none = net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces.NONE;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return none;
        }
        String race = FormLookSync.raceOf(player);
        var view = player.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.VIEW);
        if (view.family().isEmpty()) {
            List<String> own = names(LookAssets.worn(race));
            return new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(own, true, net.minecraft.network.chat.Component.empty(), tree(player, race, own), race);
        }
        return LookAssets.of(view.family()).map(spec -> {
            var look = spec.of(race);
            List<String> own = names(look.pieces());
            boolean body = net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks.drawnAsBody(look, view.family(),
                    player.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS).of(net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE));
            return new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(own, look.humanBodied(), bodyName(look), tree(player, race, own), race, body);
        }).orElse(none);
    }

    /**
     * The pieces of the player's whole evolution tree, every branch and the races merged into them, as the server reads it. Without a tree (not sent yet, or a
     * race preview) the race's own pieces and its family's are all there is.
     */
    private static List<String> tree(net.minecraft.client.player.LocalPlayer player, String race, List<String> own) {
        List<String> entries = player.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.TREE);
        var view = player.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.VIEW);
        List<String> base = new java.util.ArrayList<>(own);
        LookAssets.of(view.family()).ifPresent(spec -> spec.family().pieces().forEach(p -> base.add(p.name())));
        if (PieceNames.BODY_FAMILIES_OFFERED.contains(view.family())) {
            base.addAll(PieceNames.BODY_VARIANTS.getOrDefault(view.family(), List.of()));
        }
        List<String> used = entries.isEmpty() ? List.of(race + "|" + view.family()) : entries;
        return net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer.treePieces(used, LookAssets::piecesOf, base);
    }

    /** What a creature or one of our bodies is called, for the note on a true form that is not drawn on the player; empty for a look on the player's own body. */
    private static net.minecraft.network.chat.Component bodyName(LookAssets.RaceLook look) {
        if (look.humanBodied()) {
            return net.minecraft.network.chat.Component.empty();
        }
        var creature = look.pick(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE::containsKey)
                .map(id -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDescription());
        return creature.orElseGet(() -> look.model().<net.minecraft.network.chat.Component>map(m -> net.minecraft.network.chat.Component
                .translatableWithFallback("supernaturalbloodlines.body." + m, m.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + m.substring(1).replace('_', ' ')))
                .orElse(net.minecraft.network.chat.Component.empty()));
    }

    private static List<String> names(List<LookAssets.PieceRef> refs) {
        return refs.stream().map(LookAssets.PieceRef::name).filter(PieceNames.ALL::contains).distinct().toList();
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(new LookAssets()));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            PieceNames.GEOMETRY.forEach(n -> e.registerLayerDefinition(PieceModels.layer(n), () -> PieceModels.layerDefinition(n)));
            ModelBodies.registerLayers(e);
        });
        modBus.addListener(RaceFormsClient::addLayers);
        BodyRenderEvents.register();
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw.enable();
        net.ofatech.supernaturalbloodlines.compat.bettercombat.BetterCombatCompat.register();
        LowerBodyEvents.register();
        FormLookSync.register();
        RacePreview.register();
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installPieces(RaceFormsClient::hideable);
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installRace(RaceFormsClient::racePieces);
        net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.installThumb(net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks::drawWith);
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installFaces(id -> net.minecraft.client.Minecraft.getInstance().level == null ? java.util.Optional.empty()
                : java.util.Optional.ofNullable(net.minecraft.client.Minecraft.getInstance().level.getPlayerByUUID(id)).filter(AbstractClientPlayer.class::isInstance)
                        .map(p -> net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMaps.of(((AbstractClientPlayer) p).getSkin().texture())));
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installFaceViews(net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceViews::of);
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installBodies(net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender::copyOf);
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installBodySizes(id -> net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks.of(id)
                .filter(e -> e.look() != null).flatMap(e -> e.model().filter(net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.ModelBodies::has)
                        .map(m -> net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.ModelBodies.extent(m) * e.look().scale())));
        FormClientView.installSender(form -> PacketDistributor.sendToServer(new FormNet.SwitchRequest((byte) (form == Form.HUMAN ? 1 : 0))));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            FormClientView.clear();
            FormLooks.clearAll();
            net.ofatech.supernaturalbloodlines.compat.skinrestorer.SkinCacheWatcher.clearTracking();
            net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.SkinPixels.clear();
            net.ofatech.supernaturalbloodlines.shared.appearance.FlareState.clear();
        });
        // the flare set holds entity ids: a player out of range or gone is dropped, and a world change (dimension, respawn) starts it empty; the server re-sends a flare
        // still on when it tracks the player again, or to the player itself after the change (FlareService)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e) -> {
            if (e.getLevel().isClientSide() && e.getEntity() instanceof net.minecraft.world.entity.player.Player) {
                net.ofatech.supernaturalbloodlines.shared.appearance.FlareState.left(e.getEntity().getId());
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.Clone e) -> net.ofatech.supernaturalbloodlines.shared.appearance.FlareState.clear());
        net.ofatech.supernaturalbloodlines.compat.skinrestorer.SkinCacheWatcher.register();
    }
}
