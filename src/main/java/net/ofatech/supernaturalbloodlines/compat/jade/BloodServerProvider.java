package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IServerDataProvider;

/** Sends a mob's blood to a vampire viewer; with no Vampirism it sends nothing (the plugin does not register it then either). */
final class BloodServerProvider implements IServerDataProvider<EntityAccessor> {
    static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "blood");

    @Override
    public void appendServerData(CompoundTag data, EntityAccessor accessor) {
        if (!ModList.get().isLoaded("vampirism")) {
            return;
        }
        data.merge(BloodSource.collect(accessor.getPlayer(), accessor.getEntity()));
    }

    @Override
    public boolean shouldRequestData(EntityAccessor accessor) {
        return !(accessor.getEntity() instanceof Player);
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
