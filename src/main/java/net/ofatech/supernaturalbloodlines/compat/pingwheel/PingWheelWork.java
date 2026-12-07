package net.ofatech.supernaturalbloodlines.compat.pingwheel;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.client.SeenClient;
import net.ofatech.supernaturalbloodlines.shared.compat.PingRule;
import net.ofatech.supernaturalbloodlines.shared.compat.SeenAs;
import nx.pingwheel.common.core.PingManager;
import nx.pingwheel.common.core.PingView;

/**
 * The work of {@link PingWheelCompat}: one pass over Ping Wheel's ping list. A ping that cannot be made anonymous (Ping Wheel changed its fields) is removed:
 * the label is never left open. Any failure ends in one warning and, from then on, every ping of a player drawn as a creature is removed.
 */
final class PingWheelWork {
    private static Field playerInfo;
    private static boolean failed;

    private PingWheelWork() {
    }

    static void run() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || PingManager.PING_REPO.isEmpty()) {
            return;
        }
        if (failed) {
            PingManager.PING_REPO.removeIf(ping -> seen(level, ping.authorId).filter(s -> !s.pingAuthorNamed()).isPresent());
            return;
        }
        try {
            Iterator<PingView> it = PingManager.PING_REPO.iterator();
            while (it.hasNext()) {
                PingView ping = it.next();
                switch (PingRule.decide(seen(level, ping.authorId), seen(level, ping.entityId))) {
                    case KEEP -> { }
                    case REMOVE -> it.remove();
                    case ANONYMISE -> anonymise(ping);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Ping Wheel compat: not available ({}); pings of a player drawn as a creature are removed from now on", ex.toString());
        }
    }

    /** How the viewer sees this player; empty for no id or a player the client does not track. */
    private static Optional<SeenAs> seen(ClientLevel level, UUID id) {
        Player player = id == null ? null : level.getPlayerByUUID(id);
        return player == null ? Optional.empty() : Optional.of(SeenClient.of(player));
    }

    private static void anonymise(PingView ping) throws ReflectiveOperationException {
        if (playerInfo == null) {
            Field field = PingView.class.getDeclaredField("playerInfo");
            field.setAccessible(true);
            playerInfo = field;
        }
        playerInfo.set(ping, null);
    }
}
