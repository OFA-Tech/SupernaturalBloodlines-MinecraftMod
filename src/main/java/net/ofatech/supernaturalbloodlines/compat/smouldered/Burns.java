package net.ofatech.supernaturalbloodlines.compat.smouldered;

import dev.vitral.smouldered.core.Burn;
import net.minecraft.world.entity.LivingEntity;

/**
 * Smouldered's per-entity char, as far as we use it. In play it is {@link TrackerBurns}, which is Smouldered's own {@code Tracker}; a GameTest passes its own
 * map, because {@code Tracker} cannot load on a dedicated server (it draws particles) and the {@code Burn} it holds can.
 */
interface Burns {
    /** The char of this entity id, or null when it has none. */
    Burn get(int entityId);

    /** One fire hit on {@code entity}: what Smouldered does when a fire damage reaches it (it makes the {@code Burn} if there is none, and adds char and embers). */
    void hit(LivingEntity entity);

    /** Smouldered's clock, in client ticks. */
    long now();
}
