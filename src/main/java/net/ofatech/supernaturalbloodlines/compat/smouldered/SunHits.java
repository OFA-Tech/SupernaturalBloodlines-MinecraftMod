package net.ofatech.supernaturalbloodlines.compat.smouldered;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The rule for the sun char: a landed hit of Vampirism's sun damage that this client has not counted yet is worth {@link #FIRE_HITS_PER_SUN_HIT} fire hits of
 * Smouldered's. Nothing here names Smouldered, so a unit test can run it. Who the sun hurts is Vampirism's and ours (Sun Ring, hybrids, shade); a hit that was
 * cancelled never reaches the client, so following the hit follows all of that.
 */
public final class SunHits {
    public static final ResourceLocation SUN_DAMAGE = ResourceLocation.fromNamespaceAndPath("vampirism", "sun_damage");
    /** Fire adds 1/140 of a full char each tick; the sun hurts every two seconds, so one hit of Smouldered's own (0.04) would need 25 sun hits for a full char. */
    public static final int FIRE_HITS_PER_SUN_HIT = 3;

    /** The newest damage source counted for each entity id; the client keeps one for 40 ticks, so it is seen many times. */
    private final Map<Integer, Object> counted = new HashMap<>();

    /** How many of Smouldered's fire hits this player's current damage source is worth: 0 unless it is a sun hit not counted before. */
    public int hitsFor(int entityId, ResourceLocation damageType, Object source) {
        if (source == null || !SUN_DAMAGE.equals(damageType) || counted.get(entityId) == source) {
            return 0;
        }
        counted.put(entityId, source);
        return FIRE_HITS_PER_SUN_HIT;
    }

    public void retainOnly(Set<Integer> present) {
        counted.keySet().retainAll(present);
    }

    public void clear() {
        counted.clear();
    }
}
