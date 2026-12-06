package net.ofatech.supernaturalbloodlines.compat.smouldered;

import dev.vitral.smouldered.Tracker;
import dev.vitral.smouldered.core.Burn;
import net.minecraft.world.entity.LivingEntity;

/** {@link Burns} on Smouldered's own {@code Tracker}: its public {@code get}, {@code now} and {@code hurt} (called with a fire source, so no flames and no damage). */
final class TrackerBurns implements Burns {
    @Override
    public Burn get(int entityId) {
        return Tracker.get(entityId);
    }

    @Override
    public void hit(LivingEntity entity) {
        Tracker.hurt(entity, entity.damageSources().inFire());
    }

    @Override
    public long now() {
        return Tracker.now();
    }
}
