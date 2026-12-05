package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;

/** Who an ability may be used on: living creatures other than the user, the user's own pets, spectators and creative players, and other players only where PvP is on. */
final class Targets {
    private Targets() {
    }

    static boolean fair(ServerPlayer user, LivingEntity target) {
        if (target == user || !target.isAlive() || target.isSpectator() || target.level() != user.level()) {
            return false;
        }
        if (target instanceof OwnableEntity pet && user.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }
        if (target instanceof Player other) {
            return !other.isCreative() && user.server != null && user.server.isPvpAllowed();
        }
        return true;
    }
}
