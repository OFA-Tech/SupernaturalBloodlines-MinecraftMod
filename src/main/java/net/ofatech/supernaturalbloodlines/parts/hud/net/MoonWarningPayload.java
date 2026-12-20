package net.ofatech.supernaturalbloodlines.parts.hud.net;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.MoonClock;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.shared.hud.MoonWarning;

/**
 * The HUD's moon warning, timed by the server: the game ticks to the forced shift ({@code -1} for none) and what the moon does tonight. Sent once a second
 * while the warning shows, and once more ({@code -1}, NONE) when it stops; the client counts down between.
 */
public record MoonWarningPayload(long ticks, MoonClock.State state) implements CustomPacketPayload {
    public static final Type<MoonWarningPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hud_moon_warning"));
    public static final StreamCodec<ByteBuf, MoonWarningPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, MoonWarningPayload::ticks,
            ByteBufCodecs.idMapper(i -> MoonClock.State.values()[i], MoonClock.State::ordinal), MoonWarningPayload::state,
            MoonWarningPayload::new);
    private static final Map<UUID, MoonClock.State> SHOWN = new ConcurrentHashMap<>();

    @Override
    public Type<MoonWarningPayload> type() {
        return TYPE;
    }

    /** Once a second, from the server tick. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            send(p);
        }
    }

    static void send(ServerPlayer p) {
        long ticks = MoonWarning.ticks(p);
        // the state asks the gate's checks: only inside the warning's window, not every second of every day
        MoonClock.State state = ticks >= 0 && ticks <= MoonClock.WARNING_TICKS ? MoonWarning.state(p) : MoonClock.State.NONE;
        boolean shown = MoonClock.shown(state, ticks);
        MoonClock.State before = shown ? SHOWN.put(p.getUUID(), state) : SHOWN.remove(p.getUUID());
        if ((shown || before != null) && LoadoutService.canReceive(p) && p.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(p, shown ? new MoonWarningPayload(ticks, state) : new MoonWarningPayload(-1, MoonClock.State.NONE));
        }
    }

    static void forget(ServerPlayer p) {
        SHOWN.remove(p.getUUID());
    }
}
