package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;

/**
 * Initializes {@link MobBloodStorage} for Tensura mobs that don't have Vampirism's ExtendedCreature data.
 * Blood is set to maxHealth * 2, matching Vampirism's typical mob blood scaling, once: a saved store is kept on every later join.
 */
public final class MobBloodInitializer {
    private MobBloodInitializer() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent e) {
        if (e.getEntity() instanceof LivingEntity living && !living.isRemoved()) {
            // Only initialize if the mob doesn't already have Vampirism's ExtendedCreature data
            // and isn't a player
            if (!(living instanceof net.minecraft.world.entity.player.Player)) {
                var ext = living instanceof PathfinderMob mob ? de.teamlapen.vampirism.api.VampirismAPI.getExtendedCreatureVampirism(mob) : java.util.Optional.empty();
                if (ext.isEmpty()) {
                    // Check if this is a Tensura mob by looking for Tensura storage
                    try {
                        var existence = TensuraStorages.getExistenceFrom(living);
                        if (existence != null) {
                            MobBloodStorage stored = living.hasData(ModAttachments.MOB_BLOOD) ? living.getData(ModAttachments.MOB_BLOOD) : null;
                            living.setData(ModAttachments.MOB_BLOOD, MobBloodStorage.initial(stored, living.getMaxHealth()));
                        }
                    } catch (Exception ignored) {
                        // Not a Tensura mob or Tensura not loaded
                    }
                }
            }
        }
    }
}