package net.ofatech.supernaturalbloodlines.parts.raceforms.net;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormRules;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;

/**
 * The optional channel {@code raceforms} (protocol 1): the client asks for a form, the server judges and answers with the player's own state. The
 * state goes to its owner only. A client without the channel never sends and is never sent to; the server decides everything.
 */
public final class FormNet {
    public static final String PROTOCOL = "1";
    public static final String BAD_FORM = "BAD_FORM";

    public record SwitchRequest(byte form) implements CustomPacketPayload {
        public static final Type<SwitchRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "form_switch"));
        public static final StreamCodec<ByteBuf, SwitchRequest> STREAM_CODEC = ByteBufCodecs.BYTE.map(SwitchRequest::new, SwitchRequest::form);

        @Override
        public Type<SwitchRequest> type() {
            return TYPE;
        }
    }

    private static final Map<UUID, FormStatePayload> SENT = new ConcurrentHashMap<>();
    private static boolean registered;

    private FormNet() {
    }

    /** Whether the channel was registered: it is exactly while the part is on. */
    public static boolean registered() {
        return registered;
    }

    public static void register(IEventBus modBus) {
        registered = true;
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            var registrar = e.registrar(PROTOCOL).optional();
            registrar.playToServer(SwitchRequest.TYPE, SwitchRequest.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) {
                    handleSwitch(p, payload.form());
                }
            }));
            registrar.playToClient(FormStatePayload.TYPE, FormStatePayload.STREAM_CODEC, FMLEnvironment.dist.isClient()
                    ? (payload, ctx) -> ctx.enqueueWork(() -> FormClientView.set(payload)) : (payload, ctx) -> { });
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent ev) -> SENT.remove(ev.getEntity().getUUID()));
    }

    /**
     * What a request does: an unknown form byte is refused, anything else goes to {@link FormService#switchTo}. The answer is sent back as the player's
     * state. @return the server's answer, or {@link #BAD_FORM}
     */
    public static String handleSwitch(ServerPlayer p, byte form) {
        if (form != 0 && form != 1) {
            send(p, BAD_FORM, true);
            return BAD_FORM;
        }
        FormRules.Switch result = FormService.switchTo(p, form == 1 ? Form.HUMAN : Form.TRUE);
        send(p, null, true);
        return result.name();
    }

    /** The state as the owner is told it; {@code reasonOverride} replaces the server's answer (a refused request). */
    public static FormStatePayload payloadFor(ServerPlayer p, String reasonOverride) {
        FormService.Status s = FormService.status(p);
        int left = (int) Math.max(0, s.readyAt() - p.level().getGameTime());
        return new FormStatePayload(s.hasForms(), s.family(), s.current(), s.humanAvailable(), s.route(), s.slow(), left, reasonOverride != null ? reasonOverride : s.reason());
    }

    /** Sends the player's own state when it differs from the last one sent (the countdown aside), or always when {@code force}. */
    public static void send(ServerPlayer p, String reasonOverride, boolean force) {
        if (p.connection == null || !p.connection.getConnection().isConnected() || !p.connection.hasChannel(FormStatePayload.TYPE)) {
            return;
        }
        FormStatePayload now = payloadFor(p, reasonOverride);
        FormStatePayload before = SENT.put(p.getUUID(), now.withoutCountdown());
        if (force || before == null || !before.equals(now.withoutCountdown())) {
            PacketDistributor.sendToPlayer(p, now);
        }
    }

    public static Optional<FormStatePayload> lastSent(UUID player) {
        return Optional.ofNullable(SENT.get(player));
    }
}
