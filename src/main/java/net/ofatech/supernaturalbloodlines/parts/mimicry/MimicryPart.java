package net.ofatech.supernaturalbloodlines.parts.mimicry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.mimicry.gametest.AcquisitionGameTests;
import net.ofatech.supernaturalbloodlines.parts.mimicry.gametest.MimicNetGameTests;
import net.ofatech.supernaturalbloodlines.parts.mimicry.gametest.MimicServiceGameTests;
import net.ofatech.supernaturalbloodlines.parts.mimicry.gametest.PredatorKeyGameTests;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;

/**
 * Mimicry: a player who has eaten a creature with Predator or Gluttony and analysed it can take its look, size and "passes as" perception, behind
 * a mist that soaks damage and a short cooldown. Needs Tensura and the race forms part (its body renderer, sizing and perception seam).
 */
public final class MimicryPart {
    private static boolean loaded;

    private MimicryPart() {
    }

    /** Whether the part was initialised: it is exactly while the part is on. */
    public static boolean loaded() {
        return loaded;
    }

    public static void init(IEventBus modBus, ModContainer container) {
        loaded = true;
        container.registerConfig(ModConfig.Type.COMMON, MimicryConfig.SPEC, MimicryConfig.FILE);
        AdminSpecs.register(MimicryConfig.FILE, MimicryConfig.SPEC);
        Acquisition.register();
        MimicEvents.register();
        MistShield.register();
        PredatorKey.register();
        MimicNet.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.installMimic(MimicNet::handleRequest);
        if (FMLEnvironment.dist.isClient()) {
            net.ofatech.supernaturalbloodlines.parts.mimicry.client.MimicryClient.register(modBus);
        }
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(AcquisitionGameTests.class);
            e.register(MimicServiceGameTests.class);
            e.register(MimicNetGameTests.class);
            e.register(PredatorKeyGameTests.class);
        });
        SupernaturalBloodlines.LOGGER.info("MimicryPart enabled");
    }
}
