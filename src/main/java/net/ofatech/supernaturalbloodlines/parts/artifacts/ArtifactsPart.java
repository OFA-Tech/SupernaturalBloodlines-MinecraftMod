package net.ofatech.supernaturalbloodlines.parts.artifacts;

import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.CovenForgeGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.LocatorGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.WardHomeGameTests;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ArtifactsWerewolfSkillRuleGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ArtifactsSkillRuleGameTests;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ArtifactSlotsGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ArtifactsPresentGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AshDaggerGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.CompassGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.CompassHearingGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.CuriosSlotsGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.MoonRingGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.MountainAshGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.MountainAshWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ResurrectionVervainGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.JewelleryFoundationGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.JewelleryEffectGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.JewellerySilverGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.JewelleryRecipeGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.JewelleryRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.RingGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.WolfsbaneGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.CompassPrivacy;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardChat;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardCommand;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardEnforcer;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardLifecycle;
import net.ofatech.supernaturalbloodlines.parts.artifacts.rite.ArtifactRites;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.MoonRing;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.SilverJewellery;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneRules;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;
import net.ofatech.supernaturalbloodlines.shared.werewolves.AnchorItems;

public final class ArtifactsPart {
    private ArtifactsPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, ArtifactsConfig.SPEC, ArtifactsConfig.FILE);
        AdminSpecs.register(ArtifactsConfig.FILE, ArtifactsConfig.SPEC);
        boolean curios = ModList.get().isLoaded("curios");
        boolean werewolves = ModList.get().isLoaded("werewolves");
        boolean enchanted = ModList.get().isLoaded("enchanted");
        // the part needs only Vampirism; its rites need Enchanted too
        if (enchanted) {
            ArtifactRites.register();
        }
        ArtifactItems.register(modBus);
        MountainAsh.register(modBus);
        if (curios && ModList.get().isLoaded("modopedia")) {
            net.ofatech.supernaturalbloodlines.parts.artifacts.curios.WornBookRules.register();
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(ArtifactsClient::onClientSetup);
            // the same ring models as ArtifactsClient's renderer choice: Curios first, else Accessories
            if (curios || ModList.get().isLoaded("accessories")) {
                modBus.addListener(net.ofatech.supernaturalbloodlines.parts.artifacts.client.RingDraw::registerModels);
            }
        }
        CompassPrivacy.register();
        WardEnforcer.register();
        WardChat.register();
        WardLifecycle.register();
        net.ofatech.supernaturalbloodlines.shared.hub.WardHub.setSource(net.ofatech.supernaturalbloodlines.parts.artifacts.ward.WardView::of);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> WardCommand.register(e.getDispatcher()));
        AshDagger.register();
        SunRing.register();
        ResurrectionRing.register();
        RingMigration.register();
        VervainRules.register();
        net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch.register();
        net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard.setAshSource(AshBarrier::crossesToLevel);
        if (curios || ModList.get().isLoaded("accessories")) {
            net.ofatech.supernaturalbloodlines.shared.slots.WornStacks.install(ArtifactSlots::slotted); // the clan's Charter scan reads the slots through this
        }
        net.ofatech.supernaturalbloodlines.compat.backpacks.Backpacks.register(); // R660, R661: only with Sophisticated Backpacks (it checks)
        if (werewolves) {
            net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch.setWerewolfKind(WolfsbaneStrains::isWerewolfType);
            MoonRing.register();
            SilverJewellery.register();
            AnchorItems.setWornLookup(p -> ArtifactSlots.isWorn(p, AnchorItems.TAG)); // Curios too (R94 anchors)
            WolfsbaneStrains.register(modBus);
            WolfsbaneRules.register(modBus);
        }
        // the Curios, Werewolves and Enchanted tests link those mods, so they are registered only when loaded
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(ArtifactsPresentGameTests.class);
            e.register(ArtifactSlotsGameTests.class);
            e.register(AshDaggerGameTests.class);
            e.register(JewelleryFoundationGameTests.class);
            e.register(JewelleryEffectGameTests.class);
            e.register(JewelleryRecipeGameTests.class);
            e.register(JewelleryRiteGameTests.class);
            e.register(RingGameTests.class);
            e.register(ResurrectionVervainGameTests.class);
            e.register(CompassHearingGameTests.class);
            e.register(CompassGameTests.class);
            e.register(MountainAshGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.MountainAshLinesGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AshBarrierGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.WardGameTests.class);
            if (enchanted) {
                e.register(WardHomeGameTests.class);
                e.register(LocatorGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.ForcedRiteRingGameTests.class);
            }
            if (curios) {
                e.register(CuriosSlotsGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchCuriosGameTests.class);
            }
            if (ModList.get().isLoaded("accessories")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AccessoriesSlotsGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchAccessoriesGameTests.class);
            }
            if (ModList.get().isLoaded("relativeblocks")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.OrpbSharingGameTests.class);
            }
            if (net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("supernatural")) {
                e.register(ArtifactsSkillRuleGameTests.class);
                if (werewolves) {
                    e.register(ArtifactsWerewolfSkillRuleGameTests.class);
                }
            }
            if (werewolves) {
                e.register(MountainAshWerewolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.TouchWerewolfGameTests.class);
                e.register(MoonRingGameTests.class);
                e.register(JewellerySilverGameTests.class);
                if (enchanted) {
                    e.register(CovenForgeGameTests.class);
                }
                e.register(WolfsbaneGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AnyWolfsbaneGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("ArtifactsPart enabled");
    }
}
