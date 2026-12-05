package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.shared.compat.JadeShare;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** The blood line: drawn only from what the server sent, so a viewer who was not sent a reading sees nothing. */
final class BloodClientProvider implements IEntityComponentProvider {
    @Override
    public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
        JadeShare.readBlood(accessor.getServerData()).ifPresent(b -> tooltip.add(Component.translatable("jade.supernaturalbloodlines.blood", b.blood(), b.max())));
    }

    @Override
    public ResourceLocation getUid() {
        return BloodServerProvider.UID;
    }
}
