package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.ofatech.supernaturalbloodlines.client.SeenClient;
import snownee.jade.api.Accessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.callback.JadeRayTraceCallback;

/**
 * Jade's tooltip names a player and measures their health: not for one drawn as a creature or invisible (R642). Jade shows what it hits; the creature copy has no
 * entity of its own, so the hit is the player's. A ray-trace callback runs before any provider, so this covers Jade's own lines, Jade Addons and every other add-on
 * at once; returning null shows no tooltip at all.
 */
final class HideHiddenPlayers implements JadeRayTraceCallback {
    /** Late, so no other callback puts the player back after this one. */
    static final int PRIORITY = 5000;

    @Override
    public Accessor<?> onRayTrace(HitResult hit, Accessor<?> accessor, Accessor<?> first) {
        if (accessor instanceof EntityAccessor entity && entity.getEntity() instanceof Player player && !SeenClient.of(player).jadeTooltip()) {
            return null;
        }
        return accessor;
    }
}
