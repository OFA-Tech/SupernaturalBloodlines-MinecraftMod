package net.ofatech.supernaturalbloodlines.parts.speciesrites;

import net.favouriteless.enchanted.api.circle_magic.RiteFactoryRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenDeathGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenHookGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.DoppelgangerRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HunterGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HybridTraitsGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineRiteRingGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.OriginalGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.OriginalHybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.RevelationGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SeveranceRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SkillRuleGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WerewolfPackGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WitchGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.group.circle.CovenCircle;
import net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrials;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.circle.CircleSites;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.circle.LinkWindow;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.coven.CovenViews;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.npc.WerewolfBrotherRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.pack.AlphaTrialRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.pack.LineageRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.AncestralCallingRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.BrokenLineRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.DoppelgangerBloodRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.FeteRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.HarvestRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.HybridBloodRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.ImprisonedOriginalRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.NightWatchRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.OriginalBloodRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.RevelationRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.SeveranceRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.witch.Siphoning;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubCoven;

/**
 * What the species part does through Enchanted: the rite factories (Original's Blood, Hybrid Blood, Severance, the Broken Line, the Imprisoned Original,
 * Ancestral Calling, the Fete, the Night Watch, the Great Harvest, Lineage, Revelation, the Doppelganger Blood, and with Werewolves the Alpha Trial and
 * the Werewolf Brother), the witch's altar bonus and siphoning (three mixins), and the coven circle (linking and its power cost). It needs the species
 * part, which keeps the whole species runtime these call into, and Vampirism through it.
 */
public final class SpeciesRitesPart {
    private SpeciesRitesPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        boolean werewolves = ModList.get().isLoaded("werewolves");
        // before the datapacks load, so the rite JSONs can name these factories
        RiteFactoryRegistry.get().register(OriginalBloodRiteFactory.ID, OriginalBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(HybridBloodRiteFactory.ID, HybridBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(SeveranceRiteFactory.ID, SeveranceRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(BrokenLineRiteFactory.ID, BrokenLineRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(ImprisonedOriginalRiteFactory.ID, ImprisonedOriginalRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(AncestralCallingRiteFactory.ID, AncestralCallingRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(FeteRiteFactory.ID, FeteRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(NightWatchRiteFactory.ID, NightWatchRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(HarvestRiteFactory.ID, HarvestRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(LineageRiteFactory.ID, LineageRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.HunterRiteFactory.ID,
                net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.HunterRiteFactory.CODEC);
        if (werewolves) {
            RiteFactoryRegistry.get().register(AlphaTrialRiteFactory.ID, AlphaTrialRiteFactory.CODEC);
            RiteFactoryRegistry.get().register(WerewolfBrotherRiteFactory.ID, WerewolfBrotherRiteFactory.CODEC);
            AlphaTrials.readFullMoonWith(AlphaTrialRiteFactory::needsFullMoon);
        }
        RiteFactoryRegistry.get().register(DoppelgangerBloodRiteFactory.ID, DoppelgangerBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(RevelationRiteFactory.ID, RevelationRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.GeneGiftRiteFactory.ID,
                net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.GeneGiftRiteFactory.CODEC);
        Siphoning.register();
        LinkWindow.register();
        net.ofatech.supernaturalbloodlines.parts.speciesrites.circle.RiteCasts.register();
        CovenCircle.use((level, feet) -> {
            var chalk = CircleSites.chalkNear(level, feet);
            return chalk == null ? null : chalk.getBlockPos();
        }, LinkWindow::drop);
        HubCoven.set(CovenViews::of);
        // the species suites that start rites or read Enchanted's rite data: they need Enchanted, so they are registered here and not by the species part
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.EclipseFullMoonGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineRiteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCircleGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenRingGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenViewGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.AugustineMakingGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.RiteUnlockGameTests.class);
            e.register(OriginalGameTests.class);
            e.register(WitchGameTests.class);
            e.register(HunterGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.PhoenixRiteGameTests.class);
            // the ring tests need the artifacts part's mountain ash block, found by id: this part does not import it
            if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(net.ofatech.supernaturalbloodlines.parts.species.line.Imprisonment.RING_BLOCK)) {
                e.register(LineRiteRingGameTests.class);
            }
            e.register(SeveranceRiteGameTests.class);
            e.register(RevelationGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.MagicGeneGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CelestialPowerGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ForcedRiteGameTests.class);
            if (EnabledParts.isEnabled("supernatural")) {
                e.register(SkillRuleGameTests.class);
            }
            e.register(CovenHookGameTests.class);
            e.register(CovenCostGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CircleNpcGameTests.class);
            e.register(CovenDeathGameTests.class);
            e.register(CovenRiteGameTests.class);
            if (werewolves) {
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.NpcMemberGameTests.class);
                e.register(DoppelgangerRiteGameTests.class);
                e.register(HybridGameTests.class);
                e.register(HybridTraitsGameTests.class);
                e.register(OriginalHybridGameTests.class);
                e.register(WerewolfPackGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.MagicGeneWerewolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ForcedRiteWerewolfGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("SpeciesRitesPart enabled");
    }
}
