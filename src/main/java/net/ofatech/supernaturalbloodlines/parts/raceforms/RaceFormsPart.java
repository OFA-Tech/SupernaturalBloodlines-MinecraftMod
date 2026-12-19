package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FamilyLoaderGameTests;
import net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.LookEntitiesGameTests;
import net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.RaceInventoryGameTests;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;

/**
 * Race forms: a Tensura player is drawn as their race, reaches a human-like form by the show's route or a family rite, and
 * passes as human in it. Needs Tensura only; the rites live in the enchantedTensura part.
 */
public final class RaceFormsPart {
    private RaceFormsPart() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, RaceFormsConfig.SPEC, RaceFormsConfig.FILE);
        AdminSpecs.register(RaceFormsConfig.FILE, RaceFormsConfig.SPEC);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new FamilyLoader(e.getConditionContext())));
        FormEvents.register();
        RaceChangeReset.register();
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.raceOf = p -> {
            try {
                return io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString());
            } catch (RuntimeException e) {
                return java.util.Optional.empty();
            }
        };
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.treeOf = p -> net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.raceOf.apply(p)
                .map(RaceTreeSync::entries).orElseGet(() -> p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.TREE));
        net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.looksChanged = FormService::refresh;
        FormSizing.register();
        PassAsHumanEvents.register();
        WolfHumanForm.register();
        net.ofatech.supernaturalbloodlines.parts.raceforms.catches.FeastCatch.register();
        net.ofatech.supernaturalbloodlines.parts.raceforms.net.FormNet.register(modBus);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            net.ofatech.supernaturalbloodlines.parts.raceforms.client.RaceFormsClient.register(modBus);
        }
        net.ofatech.supernaturalbloodlines.parts.raceforms.routes.SkillRoutes.register();
        net.ofatech.supernaturalbloodlines.parts.raceforms.routes.HumanificationHook.register();
        net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionBodies.register();
        net.ofatech.supernaturalbloodlines.compat.skinrestorer.SkinRestorerGuard.register();
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(FamilyLoaderGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FormServiceGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.SkillRouteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.PossessionRouteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.PossessionBodyGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.PossessionAddonGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.HumanificationGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.HumanFormBonusGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FormSizingGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FormHitboxAuditGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FormNetGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.PassAsHumanGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.FormsWithoutEnchantedGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.CatchGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.CarvedBodyGameTests.class);
            e.register(RaceInventoryGameTests.class);
            e.register(LookEntitiesGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.RaceChangeResetGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.RaceTreeGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.WolfHumanFormGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.ShowLooksGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.WolfBodyGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.CopyVehicleGameTests.class);
            if (net.neoforged.fml.ModList.get().isLoaded("skinrestorer")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.raceforms.gametest.SkinRestorerGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("RaceFormsPart enabled");
    }
}
