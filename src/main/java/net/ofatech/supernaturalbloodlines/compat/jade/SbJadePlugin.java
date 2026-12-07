package net.ofatech.supernaturalbloodlines.compat.jade;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.block.CocoonBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade's tooltips for our content (docs/compat/jade-jei.md). Jade finds this class by its annotation, so it is never loaded without Jade. Each provider is
 * registered only when what it reads exists: the blood line needs Vampirism, the cocoon line needs the enchantedTensura part. Every provider sends the viewer
 * only what the viewer may already know (see {@code JadeShare}).
 */
@WailaPlugin
public class SbJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        if (!ModList.get().isLoaded("jade")) {
            return;
        }
        if (ModList.get().isLoaded("vampirism")) {
            registration.registerEntityDataProvider(new BloodServerProvider(), LivingEntity.class);
        }
        if (EnabledParts.isEnabled("enchantedTensura")) {
            registration.registerBlockDataProvider(new CocoonServerProvider(), CocoonBlock.class);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (!ModList.get().isLoaded("jade")) {
            return;
        }
        registration.addRayTraceCallback(HideHiddenPlayers.PRIORITY, new HideHiddenPlayers());
        if (ModList.get().isLoaded("vampirism")) {
            registration.registerEntityComponent(new BloodClientProvider(), LivingEntity.class);
        }
        if (EnabledParts.isEnabled("enchantedTensura")) {
            registration.registerBlockComponent(new CocoonClientProvider(), CocoonBlock.class);
        }
    }
}
