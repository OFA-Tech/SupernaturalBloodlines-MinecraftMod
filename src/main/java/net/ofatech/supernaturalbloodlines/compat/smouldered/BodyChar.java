package net.ofatech.supernaturalbloodlines.compat.smouldered;

import dev.vitral.smouldered.core.Burn;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Smouldered's renderers ask for the {@code Burn} of the entity they draw, by id. The hidden copy that stands in for a player in a creature form or a
 * mimicry is never in the level, so Smouldered never makes one for it: this copies the player's onto it, every frame the copy is drawn.
 */
final class BodyChar {
    private BodyChar() {
    }

    /** Gives {@code copy} the char, embers and hold of {@code player}; a player with none clears the copy's. A copy Smouldered refuses (fire immune) stays plain. */
    static void mirror(Player player, LivingEntity copy, Burns burns) {
        Burn from = burns.get(player.getId());
        Burn to = burns.get(copy.getId());
        if (from == null || from.idle()) {
            if (to != null) {
                to.charge = 0;
                to.heat = 0;
                to.hold = 0;
            }
            return;
        }
        if (to == null) {
            // Smouldered's own entry point makes the Burn (and checks its config and who it may char)
            burns.hit(copy);
            to = burns.get(copy.getId());
            if (to == null) {
                return;
            }
        }
        to.charge = from.charge;
        to.heat = from.heat;
        to.hold = from.hold;
        to.washedNow = false;
        // the copy is not in the level, so Smouldered's tick never refreshes it and its sweep would drop it after 40 ticks
        to.seen = burns.now();
    }
}
