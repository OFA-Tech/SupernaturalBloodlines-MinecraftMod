package net.ofatech.supernaturalbloodlines.parts.hud;

import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.ActionGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.ActionWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.LoadoutGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.LoadoutVampirismGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.net.HudNet;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.BiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.BiteHybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.BiteWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.hud.gametest.TurningBiteGameTests;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClient;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig;

/** The HUD part: no required mods. Tensura, Vampirism and Werewolves are optional extras reached through adapters after {@code ModList.isLoaded}. */
public final class HudPart {
    private HudPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, HudConfig.SPEC, HudConfig.FILE);
        AdminSpecs.register(HudConfig.FILE, HudConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, HudClientConfig.SPEC, HudClientConfig.FILE);
            AdminSpecs.registerClient(HudClientConfig.FILE, HudClientConfig.SPEC); // the hub's Settings page edits these
            HudClient.register(modBus);
        }
        BiteService.register();
        // a player who is put out of action (downed, snapped) stops biting: the feeding is Vampirism's own and would go on otherwise
        net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions.addStopper(p -> {
            BiteService.release(p);
            net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService.forget(p);
        });
        // the skill wheel: the catalogue of what the player has, and its server path (ends everything it started when a player is put out of action)
        net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions.addStopper(net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelService::forget);
        net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue.install(new net.ofatech.supernaturalbloodlines.parts.hud.wheel.OursProvider());
        if (ModList.get().isLoaded("vampirism")) {
            net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue.install(new net.ofatech.supernaturalbloodlines.parts.hud.wheel.FactionProvider());
        }
        if (ModList.get().isLoaded("tensura")) {
            net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue.install(new net.ofatech.supernaturalbloodlines.parts.hud.wheel.TensuraProvider());
            net.ofatech.supernaturalbloodlines.parts.hud.tensura.WheelActivation.register();
            net.ofatech.supernaturalbloodlines.parts.hud.tensura.RaceAbilitySkills.register(modBus);
        }
        net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelSync.register();
        net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelGate.register();
        if (ModList.get().isLoaded("vampirism")) {
            net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelGate.installVampirism();
            net.ofatech.supernaturalbloodlines.parts.hud.action.VampireSideActions.install();
            net.ofatech.supernaturalbloodlines.parts.hud.bite.VampirismFlare.register();
        }
        if (ModList.get().isLoaded("tensura")) {
            net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelGate.installTensura();
        }
        net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService.register();
        if (ModList.get().isLoaded("tensura") && ModList.get().isLoaded("vampirism")) {
            net.ofatech.supernaturalbloodlines.parts.hud.bite.TensuraFeed.register();
            net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteDrainLink.register();
        }
        HudNet.register(modBus);
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(LoadoutGameTests.class);
            if (ModList.get().isLoaded("tensura")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.TensuraPresetGameTests.class);
                if (System.getenv("WHEEL_PROBE") != null) {
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.TensuraKindProbe.class);
                }
            }
            if (ModList.get().isLoaded("tensura")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelTensuraGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelTensuraUseGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelModeGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.RaceSlotGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.RaceAbilitySkillGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.SkillOutputGameTests.class);
            }
            if (ModList.get().isLoaded("vampirism")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelCatalogueGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelUseGameTests.class);
                if (ModList.get().isLoaded("tensura")) {
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelOverlapGameTests.class);
                }
                if (ModList.get().isLoaded("werewolves")) {
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.WheelWerewolfGameTests.class);
                }
                e.register(LoadoutVampirismGameTests.class);
                e.register(ActionGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.ShowAccurateActionGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.ActionTargetGameTests.class);
                if (ModList.get().isLoaded("werewolves")) {
                    e.register(ActionWerewolfGameTests.class);
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.FlareGameTests.class);
                }
                e.register(BiteGameTests.class);
                if (ModList.get().isLoaded("tensura")) {
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.TensuraFeedGameTests.class);
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.MobBloodJoinGameTests.class);
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.BiteDrainLinkGameTests.class);
                    if (ModList.get().isLoaded("werewolves") && EnabledParts.isEnabled("species")) {
                        e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.BiteDrainLinkHybridGameTests.class);
                    }
                    if (EnabledParts.isEnabled("vampirismTensura")) {
                        e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.TensuraMobBloodGameTests.class);
                    }
                }
                if (EnabledParts.isEnabled("species")) {
                    e.register(TurningBiteGameTests.class);
                }
                if (EnabledParts.isEnabled("species") && ModList.get().isLoaded("werewolves")) {
                    e.register(BiteHybridGameTests.class);
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.MobBloodKindsGameTests.class);
                    if (EnabledParts.isEnabled("supernatural")) {
                        e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.HybridBiteSkillGameTests.class);
                    }
                }
                if (ModList.get().isLoaded("werewolves")) {
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.VampireSideActionGameTests.class);
                    e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.ShowAccurateHybridGameTests.class);
                    e.register(BiteWerewolfGameTests.class);
                    if (EnabledParts.isEnabled("species")) {
                        e.register(net.ofatech.supernaturalbloodlines.parts.hud.gametest.ActionRoarGameTests.class);
                    }
                }
            }
        });
        SupernaturalBloodlines.LOGGER.info("HudPart enabled");
    }
}
