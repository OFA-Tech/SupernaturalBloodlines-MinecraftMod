package net.ofatech.supernaturalbloodlines.parts.mimicry.net;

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
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.parts.mimicry.Acquisition;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryConfig;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;

/**
 * The optional channel {@code mimicry} (protocol 1): the client asks for a form (or, with an empty text, to return to its own shape), the server judges
 * and answers with the player's own state. The state goes to its owner only. A client without the channel never sends and is never sent to.
 */
public final class MimicNet {
    public static final String PROTOCOL = "1";
    public static final String BAD_FORM = "UNKNOWN";

    public record AssumeRequest(String key) implements CustomPacketPayload {
        public static final Type<AssumeRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mimic_assume"));
        public static final StreamCodec<ByteBuf, AssumeRequest> STREAM_CODEC = ByteBufCodecs.stringUtf8(MimicKey.MAX_TEXT).map(AssumeRequest::new, AssumeRequest::key);

        @Override
        public Type<AssumeRequest> type() {
            return TYPE;
        }
    }

    private static final Map<UUID, MimicStatePayload> SENT = new ConcurrentHashMap<>();
    private static boolean registered;

    private MimicNet() {
    }

    /** Whether the channel was registered: it is exactly while the part is on. */
    public static boolean registered() {
        return registered;
    }

    public static void register(IEventBus modBus) {
        registered = true;
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            var registrar = e.registrar(PROTOCOL).optional();
            registrar.playToServer(AssumeRequest.TYPE, AssumeRequest.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) {
                    handleRequest(p, payload.key());
                }
            }));
            registrar.playToClient(MimicStatePayload.TYPE, MimicStatePayload.STREAM_CODEC, FMLEnvironment.dist.isClient()
                    ? (payload, ctx) -> ctx.enqueueWork(() -> MimicClientView.set(payload)) : (payload, ctx) -> { });
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent ev) -> SENT.remove(ev.getEntity().getUUID()));
    }

    /**
     * What a request does: an empty text returns to the own shape; text that is not a form is refused; anything else goes to {@link MimicService#assume}.
     * The answer is sent back as the player's state. @return the server's answer: a name of {@code MimicRules.Assume}, or {@code RETURNED}
     */
    public static String handleRequest(ServerPlayer p, String text) {
        String answer;
        if (text.isEmpty()) {
            MimicService.release(p);
            answer = "RETURNED";
        } else {
            Optional<MimicKey> key = MimicKey.parse(text);
            answer = key.isEmpty() ? BAD_FORM : MimicService.assume(p, key.get()).name();
        }
        send(p, false, true);
        return answer;
    }

    /** The state as the owner is told it. */
    public static MimicStatePayload payloadFor(ServerPlayer p, boolean open) {
        boolean skill = Acquisition.holdsSkill(p);
        boolean available = MimicryConfig.enabled() && skill;
        MimicState s = MimicService.state(p);
        long now = p.level().getGameTime();
        boolean mistUp = s.current().isPresent() && s.shield() > 0.0;
        String reason = MimicRules.canAssume(new MimicRules.Facts(MimicryConfig.enabled(), skill, true, mistUp, now, s.mistEndedAt(), MimicryConfig.cooldownTicks())).name();
        int left = (int) MimicRules.ticksLeft(now, s.mistEndedAt(), MimicryConfig.cooldownTicks());
        return new MimicStatePayload(available, s.current().map(MimicKey::text), (int) Math.ceil(s.shield()), left, reason, open,
                available ? MimicService.forms(p).stream().map(MimicKey::text).toList() : java.util.List.of());
    }

    /** Sends the player's own state when it differs from the last one sent (the countdown aside), always when {@code force}, always when it asks to open the panel. */
    public static void send(ServerPlayer p, boolean open, boolean force) {
        if (!registered || p.connection == null || !p.connection.getConnection().isConnected() || !p.connection.hasChannel(MimicStatePayload.TYPE)) {
            return;
        }
        MimicStatePayload now = payloadFor(p, open);
        MimicStatePayload before = SENT.put(p.getUUID(), now.steady());
        if (force || open || before == null || !before.equals(now.steady())) {
            PacketDistributor.sendToPlayer(p, now);
        }
    }

    public static Optional<MimicStatePayload> lastSent(UUID player) {
        return Optional.ofNullable(SENT.get(player));
    }
}
