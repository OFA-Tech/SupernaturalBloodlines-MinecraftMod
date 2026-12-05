package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

/** Tells the viewer whether their own human form from the cocoon is open. It reads the viewer's state only, never anyone else's. */
final class CocoonServerProvider implements IServerDataProvider<BlockAccessor> {
    static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "cocoon");

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getPlayer() instanceof ServerPlayer viewer && EnabledParts.isEnabled("raceForms")) {
            data.merge(CocoonSource.collect(viewer));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
