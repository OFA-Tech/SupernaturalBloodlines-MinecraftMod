package net.ofatech.supernaturalbloodlines.parts.speciestensura;

import java.util.List;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.SpeciesTensuraSkillRuleGameTests;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexOffer;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexRaces;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.ApexFactionGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.ApexGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.ApexWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.RankSkillsGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.GhoulTensuraGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.HumanLikeProbeGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.SirelineTensuraGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.SpeciesLayerGameTests;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.SpeciesTensuraWerewolvesGameTests;
import net.ofatech.supernaturalbloodlines.shared.tensura.LayerQuery;

public final class SpeciesTensuraPart {
    private SpeciesTensuraPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, SpeciesTensuraConfig.SPEC, SpeciesTensuraConfig.FILE);
        AdminSpecs.register(SpeciesTensuraConfig.FILE, SpeciesTensuraConfig.SPEC);
        AdminSpecs.lineCheck(SpeciesTensuraConfig.FILE + ":layers", line -> LayerTable.parse(List.of(line)).rejected().isEmpty());
        AdminSpecs.lineCheck(SpeciesTensuraConfig.FILE + ":rank_skills", line -> RankSkillTable.parse(List.of(line)).rejected().isEmpty());
        AdminSpecs.lineCheck(SpeciesTensuraConfig.FILE + ":human_like_extra", SpeciesTensuraConfig::validRaceId);
        AdminSpecs.lineCheck(SpeciesTensuraConfig.FILE + ":human_like_removed", SpeciesTensuraConfig::validRaceId);
        HumanLikeSource.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> HumanLikeCommand.register(e.getDispatcher()));
        ConfigWarning.register(modBus);
        SpeciesTensuraSync.register(modBus);
        ApexRaces.register();
        if (!ApexOffer.hookApplied()) {
            SupernaturalBloodlines.LOGGER.warn("species_tensura: the ManasRaceInstance.getNextEvolutions hook is not in place, "
                    + "no apex evolution will be offered (species keep working)");
        }
        SpeciesEligibility.setCheck(TensuraHumanLikeCheck.INSTANCE);
        net.ofatech.supernaturalbloodlines.shared.rite.RiteTell.setRefusedRace(TensuraHumanLikeCheck::refusedRace);
        TensuraSupernatural.register();
        net.ofatech.supernaturalbloodlines.shared.species.TensuraRaceId.install(p -> io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).getRace()
                .map(r -> r.getRaceId().toString()).orElse(""));
        net.ofatech.supernaturalbloodlines.shared.species.TensuraRaceId.installName(p -> io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).getRace()
                .map(r -> io.github.manasmods.manascore.race.api.RaceAPI.getRaceRegistry().get(r.getRaceId()))
                .map(io.github.manasmods.manascore.race.api.ManasRace::getName).orElse(null));
        net.ofatech.supernaturalbloodlines.shared.species.TensuraRaceId.installHumanLike(TensuraHumanLikeCheck.INSTANCE::isHumanLikeForBloodline);
        LayerQuery.install(SpeciesLayer::treatedAsUndeadForBridge, SpeciesLayer::isApexVampireType);
        SpeciesLayer.register();
        if (ModList.get().isLoaded("werewolves")) {
            RankSkills.register();
            net.ofatech.supernaturalbloodlines.parts.speciestensura.apex.ApexFallback.register();
        }
        GhoulRace.register();
        container.registerConfig(ModConfig.Type.COMMON, RaceMapperConfig.SPEC, RaceMapperConfig.FILE);
        AdminSpecs.register(RaceMapperConfig.FILE, RaceMapperConfig.SPEC);
        RaceMapperListener.register();
        RaceMapSync.register();
        SubordinateLink.register();
        NpcSubordinates.register();
        SireNaming.register();
        // the part is only initialised when its mods are present, so the tests only exist then
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(SpeciesLayerGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.RaceFormBiologyGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.PackKinGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.CovenNpcGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.SpeciesTensuraSyncGameTests.class);
            e.register(ApexGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.AugustineTensuraGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.ApexUndeadSwitchGameTests.class);
            e.register(SirelineTensuraGameTests.class);
            e.register(GhoulTensuraGameTests.class);
            e.register(HumanLikeProbeGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.RaceMapperGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.HumanLikeSetGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.HumanLikeCommandGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.HumanLikeReachGameTests.class);
            if (EnabledParts.isEnabled("supernatural")) {
                e.register(SpeciesTensuraSkillRuleGameTests.class);
            }
            if (EnabledParts.snapshot().contains(Part.VAMPIRISM_TENSURA)) {
                e.register(ApexFactionGameTests.class);
            }
            if (ModList.get().isLoaded("werewolves")) {
                e.register(RankSkillsGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest.NpcSubordinatesGameTests.class);
                e.register(ApexWerewolfGameTests.class);
            }
            // these link Werewolves classes, and the werewolf level grants live in vampirism_tensura
            if (ModList.get().isLoaded("werewolves") && EnabledParts.snapshot().contains(Part.VAMPIRISM_TENSURA)) {
                e.register(SpeciesTensuraWerewolvesGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("SpeciesTensuraPart enabled");
    }
}
