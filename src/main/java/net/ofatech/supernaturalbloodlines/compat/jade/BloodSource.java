package net.ofatech.supernaturalbloodlines.compat.jade;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.shared.compat.JadeShare;

/**
 * What the blood line of Jade sends: the blood of a mob (Vampirism's own store, else ours) to a viewer who is a vampire. Nothing else is read here: not the
 * target's bloodline, not a player's anything. Reached only after {@code isLoaded("vampirism")}.
 */
final class BloodSource {
    private BloodSource() {
    }

    static CompoundTag collect(Player viewer, Entity target) {
        boolean vampire = VampirismAPI.factionPlayerHandler(viewer).getCurrentFaction() == VReference.VAMPIRE_FACTION;
        if (!vampire || target instanceof Player || !(target instanceof LivingEntity living)) {
            return new CompoundTag();
        }
        if (living instanceof PathfinderMob mob) {
            var ext = VampirismAPI.getExtendedCreatureVampirism(mob);
            if (ext.isPresent()) {
                return JadeShare.writeBlood(true, false, ext.get().getBlood(), ext.get().getMaxBlood());
            }
        }
        // hasData: a read must not create the attachment on a creature that never had one
        if (living.hasData(ModAttachments.MOB_BLOOD.get())) {
            MobBloodStorage store = living.getData(ModAttachments.MOB_BLOOD.get());
            return JadeShare.writeBlood(true, false, store.blood(), store.maxBlood());
        }
        return new CompoundTag();
    }
}
