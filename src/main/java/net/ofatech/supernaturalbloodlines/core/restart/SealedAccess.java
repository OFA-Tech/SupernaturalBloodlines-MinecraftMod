package net.ofatech.supernaturalbloodlines.core.restart;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.network.RestartSealedPayload;

/** The one door to a player's sealed powers: read them (either side), change them (server) and send them to the owner. */
public final class SealedAccess {
    private SealedAccess() {
    }

    public static SealedState get(Player p) {
        return p.getData(ModAttachments.RESTART_SEALED);
    }

    /** Whether this power of this system is sealed for the player; works on the client from the synced attachment. */
    public static boolean sealed(Player p, String system, String id) {
        return get(p).has(system, id);
    }

    public static void set(ServerPlayer p, SealedState s) {
        if (get(p).equals(s)) {
            return;
        }
        p.setData(ModAttachments.RESTART_SEALED, s);
        syncToSelf(p);
    }

    public static void syncToSelf(ServerPlayer p) {
        // mock/fake players and clients without the mod have no channel; sending would throw
        if (!(p instanceof FakePlayer) && p.connection != null && p.connection.hasChannel(RestartSealedPayload.TYPE)) {
            PacketDistributor.sendToPlayer(p, new RestartSealedPayload(get(p)));
        }
    }
}
