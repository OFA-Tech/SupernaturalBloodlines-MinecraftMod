package net.ofatech.supernaturalbloodlines.parts.enchantedtensura;

import net.favouriteless.enchanted.api.circle_magic.RiteFactoryRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.curse.Curses;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.EnchantedTensuraDataGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.EnchantedTensuraGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.EnchantedTensuraPoppetGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.EnchantedTensuraRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.SpiritCommunionGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.ElementalCommunionRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.FormRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.HeroEggRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.MagiculeOfferingRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.rite.PurificationRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.client.SpiritClient;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritArena;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritCommand;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritContractsSync;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit.SpiritEntities;

public final class EnchantedTensuraPart {
    private EnchantedTensuraPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        // the part is only initialised when Enchanted and Tensura are present, so the tests only exist then
        container.registerConfig(ModConfig.Type.COMMON, EnchantedTensuraConfig.SPEC, EnchantedTensuraConfig.FILE);
        AdminSpecs.register(EnchantedTensuraConfig.FILE, EnchantedTensuraConfig.SPEC);
        Curses.register();
        // before the datapacks load, so the rite JSONs can name these factories
        RiteFactoryRegistry.get().register(PurificationRiteFactory.ID, PurificationRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(MagiculeOfferingRiteFactory.ID, MagiculeOfferingRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(ElementalCommunionRiteFactory.ID, ElementalCommunionRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(HeroEggRiteFactory.ID, HeroEggRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(FormRiteFactory.ID, FormRiteFactory.CODEC);
        PartBlocks.register(modBus);
        net.ofatech.supernaturalbloodlines.parts.enchantedtensura.block.CocoonBlock.register();
        PartItems.register(modBus);
        SpiritEntities.register(modBus);
        SpiritArena.register();
        SpiritContractsSync.register(modBus);
        // after the species part's, which redirects /sb bloodline to the node it got back (as the mastery command)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (RegisterCommandsEvent e) -> SpiritCommand.register(e.getDispatcher()));
        if (FMLEnvironment.dist.isClient()) {
            SpiritClient.register(modBus);
        }
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(EnchantedTensuraDataGameTests.class);
            e.register(EnchantedTensuraGameTests.class);
            e.register(EnchantedTensuraRiteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.FormRiteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.CocoonGameTests.class);
            e.register(EnchantedTensuraPoppetGameTests.class);
            e.register(SpiritCommunionGameTests.class);
        });
        SupernaturalBloodlines.LOGGER.info("EnchantedTensuraPart enabled");
    }
}
