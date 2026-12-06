package net.ofatech.supernaturalbloodlines.compat.smouldered;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The sun char: one of Smouldered's fire hits for each fire hit a sun hit is worth. Smouldered reads fire hits, lava and water on the client and has no
 * server state, so this runs on the client, on the damage source the client keeps of the last hit. No fire, no flames and no damage: a hit only adds char
 * (and the embers that go with it), and Smouldered's own water wash and fade take it off.
 */
final class SunChar {
    private SunChar() {
    }

    /** @return how many fire hits were given for this entity's last damage source (0 for anything but a sun hit not counted before) */
    static int apply(LivingEntity entity, SunHits seen, Burns burns) {
        DamageSource last = entity.getLastDamageSource();
        if (last == null) {
            return 0;
        }
        int hits = seen.hitsFor(entity.getId(), last.typeHolder().unwrapKey().map(ResourceKey::location).orElse(null), last);
        for (int i = 0; i < hits; i++) {
            burns.hit(entity);
        }
        return hits;
    }
}
