package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.spirit.ContractMask;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.client.SpiritClient;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * Tells a player which contracts they hold, in their pack and in their ender chest, for the hub's grid (R377). One number per player, sent at login and
 * when it changes (looked at every two seconds). An optional channel: a client without it shows no grid.
 */
public final class SpiritContractsSync {
    public record Payload(int mask) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "spirit_contracts"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Payload::new, Payload::mask);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    private static final int CHECK_TICKS = 40;
    private static final Map<UUID, Integer> SENT = new ConcurrentHashMap<>();

    private SpiritContractsSync() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC,
                FMLEnvironment.dist.isClient() ? (payload, ctx) -> ctx.enqueueWork(() -> SpiritClient.setMask(payload.mask())) : (payload, ctx) -> { }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                SENT.remove(p.getUUID());
                send(p, true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SENT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % CHECK_TICKS == 7) {
                send(p, false);
            }
        });
    }

    /** The contracts a player holds: the pack (with the offhand and armour) and the ender chest. */
    public static int maskOf(ServerPlayer p) {
        Set<Spirit> held = java.util.EnumSet.noneOf(Spirit.class);
        collect(p.getInventory(), held);
        collect(p.getEnderChestInventory(), held);
        return ContractMask.of(held);
    }

    private static void collect(Container c, Set<Spirit> into) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack stack = c.getItem(i);
            if (!stack.isEmpty()) {
                SpiritSaved.spiritOf(stack).ifPresent(into::add);
            }
        }
    }

    /** Sends the mask when it differs from the last one sent (or always, when {@code force}); a connection without the channel is skipped. */
    public static void send(ServerPlayer p, boolean force) {
        if (p.connection == null || !p.connection.getConnection().isConnected() || !p.connection.hasChannel(Payload.TYPE)) {
            return;
        }
        int mask = maskOf(p);
        Integer before = SENT.put(p.getUUID(), mask);
        if (force || before == null || before != mask) {
            PacketDistributor.sendToPlayer(p, new Payload(mask));
        }
    }
}
