package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.shared.compat.JadeShare;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** The cocoon line: shown only when the server sent the viewer's own answer. */
final class CocoonClientProvider implements IBlockComponentProvider {
    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        var data = accessor.getServerData();
        if (data.contains(JadeShare.COCOON_OPEN)) {
            tooltip.add(Component.translatable(data.getBoolean(JadeShare.COCOON_OPEN) ? "jade.supernaturalbloodlines.cocoon.opened"
                    : "jade.supernaturalbloodlines.cocoon.waiting"));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return CocoonServerProvider.UID;
    }
}
