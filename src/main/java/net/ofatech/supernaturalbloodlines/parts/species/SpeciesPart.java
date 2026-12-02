package net.ofatech.supernaturalbloodlines.parts.species;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.bloodline.LineRules;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;
import net.ofatech.supernaturalbloodlines.client.PackKeybinds;
import net.ofatech.supernaturalbloodlines.core.network.RoarPayload;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WerewolfSkillRuleGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SkillRuleGameTests;
import net.favouriteless.enchanted.api.circle_magic.RiteFactoryRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HybridTraitsGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.OriginalGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.BloodThirst;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.OriginalHybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.FormControl;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.GeneAwakening;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.HybridTraits;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.SireBond;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionHandler;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.Venom;
import net.ofatech.supernaturalbloodlines.parts.species.turning.GhoulGates;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.GhoulGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.TurningWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.TurningGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WerewolfPackGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WerewolfBiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WerewolfSparkGameTests;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.client.RoarClient;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.PackBonusGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaBite;
import net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaRoar;
import net.ofatech.supernaturalbloodlines.parts.species.pack.Anchors;
import net.ofatech.supernaturalbloodlines.parts.species.pack.Electricity;
import net.ofatech.supernaturalbloodlines.parts.species.pack.FormBlocks;
import net.ofatech.supernaturalbloodlines.parts.species.pack.LunarEclipse;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.EclipseElectricityGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.pack.LineageBackfill;
import net.ofatech.supernaturalbloodlines.parts.species.pack.Emissary;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackBonus;
import net.ofatech.supernaturalbloodlines.parts.species.pack.RoarEffectPayload;
import net.ofatech.supernaturalbloodlines.parts.species.pack.DefenderKills;
import net.ofatech.supernaturalbloodlines.parts.species.pack.EyeSync;
import net.ofatech.supernaturalbloodlines.parts.species.pack.RankEffects;
import net.ofatech.supernaturalbloodlines.parts.species.pack.SparkHandler;
import net.ofatech.supernaturalbloodlines.parts.species.pack.GeneHandler;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.species.pack.LineageRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HunterGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HunterInstinctGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HunterMarkGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.HunterWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SirelineGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SirelineHybridGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.WitchGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SirelineCommandGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SirelineCompulsionGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SeveranceGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SeveranceRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineDeathGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineDeath;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineWarning;
import net.ofatech.supernaturalbloodlines.parts.species.line.Lines;
import net.ofatech.supernaturalbloodlines.parts.species.line.NpcLines;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.BloodlineCommand;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.Compulsion;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.InfectionTracker;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireRecorder;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SiresBlood;
import net.ofatech.supernaturalbloodlines.parts.species.doppelganger.DoppelgangerGene;
import net.ofatech.supernaturalbloodlines.parts.species.doppelganger.DoppelgangerVillagers;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.DoppelgangerRiteGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.DoppelgangerVillagerGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.GeneGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.GeneWerewolfGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.RevelationGameTests;
import net.ofatech.supernaturalbloodlines.parts.species.rite.DoppelgangerBloodRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.RevelationRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.AncestralCallingRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.HybridBloodRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.SeveranceRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.BrokenLineRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.rite.ImprisonedOriginalRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.species.witch.Siphoning;
import net.ofatech.supernaturalbloodlines.parts.species.witch.VampireJoin;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;
import net.ofatech.supernaturalbloodlines.parts.species.original.DownedGiveUpPayload;
import net.ofatech.supernaturalbloodlines.parts.species.original.DownedPayload;
import net.ofatech.supernaturalbloodlines.parts.species.original.DownedScreen;
import net.ofatech.supernaturalbloodlines.parts.species.original.OriginalRules;
import net.ofatech.supernaturalbloodlines.parts.species.rite.OriginalBloodRiteFactory;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.SpeciesGameTests;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteHooks;

public final class SpeciesPart {
    private static final String NETWORK_VERSION = "3"; // 3: the downed screen has a third mode (snapped)

    private SpeciesPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        LegacyConfig.register(); // reads the file before NeoForge loads it
        container.registerConfig(ModConfig.Type.COMMON, SpeciesConfig.SPEC, SpeciesConfig.FILE);
        AdminSpecs.register(SpeciesConfig.FILE, SpeciesConfig.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.SPEC, net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.FILE);
        AdminSpecs.register(net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.FILE, net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.SPEC);
        AdminSpecs.lineCheck(net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.FILE + ":charter_forge_cost",
                line -> net.ofatech.supernaturalbloodlines.core.group.clan.CharterCost.parseLine(line)
                        .filter(e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(e.item()))).isPresent());
        net.ofatech.supernaturalbloodlines.parts.species.profile.SpeciesProfiles.register();
        AdminSpecs.choices(SpeciesConfig.FILE + ":species.original_visibility", List.of(SpeciesConfig.LINE_DISCOVERED, SpeciesConfig.LINE_ALWAYS));
        AdminSpecs.choices(SpeciesConfig.FILE + ":species.gene_visibility", List.of(SpeciesConfig.GENES_DISCOVERED, SpeciesConfig.GENES_ALWAYS));
        AdminSpecs.choices(SpeciesConfig.FILE + ":species.doppelganger_rite_taglock", List.of(SpeciesConfig.TAGLOCK_DOPPELGANGER, SpeciesConfig.TAGLOCK_HUMAN));
        AdminSpecs.choices(SpeciesConfig.FILE + ":species.hybrid_transition_blood", List.of(SpeciesConfig.TRANSITION_BLOOD_ORIGINAL_HYBRID, SpeciesConfig.TRANSITION_BLOOD_ORIGINAL));
        AdminSpecs.choices(SpeciesConfig.FILE + ":species.full_moon_sleep", List.of(SpeciesConfig.SLEEP_OFF, SpeciesConfig.SLEEP_WEREWOLVES, SpeciesConfig.SLEEP_EVERYONE));
        AdminSpecs.lineCheck(SpeciesConfig.FILE + ":species.npc_line_weights", line -> !LineRules.parseWeights(List.of(line)).isEmpty());
        // the faction rites (vampirism_enchanted part) now run with the real context and through the executor
        FactionRiteHooks.install((p, faction, time) -> SpeciesContext.of(p, faction, time, null), OutcomeExecutor::run);
        BloodlineAccess.addListener((p, change) -> SpeciesData.get(p.server).setOriginal(p.getUUID(), isOriginal(change.after().species())));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncOriginal(p);
            }
        });
        // before the datapacks load, so the rite JSONs can name this factory
        RiteFactoryRegistry.get().register(OriginalBloodRiteFactory.ID, OriginalBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(HybridBloodRiteFactory.ID, HybridBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(SeveranceRiteFactory.ID, SeveranceRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(BrokenLineRiteFactory.ID, BrokenLineRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(ImprisonedOriginalRiteFactory.ID, ImprisonedOriginalRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(AncestralCallingRiteFactory.ID, AncestralCallingRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.species.rite.FeteRiteFactory.ID, net.ofatech.supernaturalbloodlines.parts.species.rite.FeteRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.species.rite.NightWatchRiteFactory.ID, net.ofatech.supernaturalbloodlines.parts.species.rite.NightWatchRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.species.rite.HarvestRiteFactory.ID, net.ofatech.supernaturalbloodlines.parts.species.rite.HarvestRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(LineageRiteFactory.ID, LineageRiteFactory.CODEC);
        if (ModList.get().isLoaded("werewolves")) {
            RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialRiteFactory.ID, net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialRiteFactory.CODEC);
            RiteFactoryRegistry.get().register(net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfBrotherRiteFactory.ID, net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfBrotherRiteFactory.CODEC);
        }
        RiteFactoryRegistry.get().register(DoppelgangerBloodRiteFactory.ID, DoppelgangerBloodRiteFactory.CODEC);
        RiteFactoryRegistry.get().register(RevelationRiteFactory.ID, RevelationRiteFactory.CODEC);
        BloodlineAccess.useGeneVisibility(SpeciesConfig::genesAlwaysVisible);
        BloodlineAccess.useOriginalVisibility(SpeciesConfig::originalVisibilityAlways);
        DoppelgangerGene.register(); // genes and doppelgänger villagers need no Werewolves
        net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle.register();
        net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperFeed.register();
        net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperReveal.register();
        DoppelgangerVillagers.register();
        net.ofatech.supernaturalbloodlines.shared.species.DoppelgangerIndex.set(DoppelgangerVillagers::loaded); // for the Vampire Compass
        SpeciesRegistries.register(modBus);
        net.ofatech.supernaturalbloodlines.parts.species.unlock.RiteUnlocks.register();
        SpeciesSupernatural.register();
        net.ofatech.supernaturalbloodlines.parts.species.locator.LocatorBridge.register(); // for the Vampire Compass's third mode
        // what the supernatural part's tasks need from here, through shared hooks
        net.ofatech.supernaturalbloodlines.shared.supernatural.HumanLikeBlood.set(TurningHandler::isHumanLikeBlood);
        net.ofatech.supernaturalbloodlines.shared.supernatural.TurningFeed.set(
                p -> BloodlineAccess.get(p).inTurning() && TurningHandler.wouldComplete(p), TurningHandler::drankHumanBlood);
        net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed.set(
                p -> HybridTraits.isHybrid(BloodlineAccess.get(p).species()) && ModList.get().isLoaded("werewolves")
                        && net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural.isWerewolf(p),
                p -> BloodThirst.addThirst(p, BloodThirst.GAIN));
        net.ofatech.supernaturalbloodlines.shared.supernatural.RipperFeedHook.set((p, victim) -> {
            if (net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle.isCarrier(p)) {
                net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperFeed.bite(p, victim, 0);
            }
        });
        net.ofatech.supernaturalbloodlines.shared.supernatural.SireCount.set(
                p -> net.ofatech.supernaturalbloodlines.parts.species.sireline.SirelineIndex.get(p.serverLevel()).childrenOf(p.getUUID()).size());
        SpeciesHub.register();
        // ORDER MATTERS: OriginalRules.register() also registers Downed's click denial, which must run before BloodBottles' click
        // handler (below): a dying player cannot drink, and that handler has no guard of its own (a listener does not see an event an earlier one cancelled)
        OriginalRules.register();
        net.ofatech.supernaturalbloodlines.parts.species.augustine.AugustineRules.register();
        Siphoning.register();
        VampireJoin.register();
        HunterEvents.register(); // hunters need no Werewolves
        SireRecorder.register();
        SiresBlood.register();
        InfectionTracker.register();
        SireCall.register();
        Compulsion.register();
        Lines.register(); // after SireRecorder: it hears the sires SireRecorder writes down
        NpcLines.register();
        LineDeath.register();
        LineWarning.register();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> BloodlineCommand.register(e.getDispatcher()));
        HybridTraits.register(); // always: it strips the saved modifier when Werewolves is gone
        RankEffects.register(); // always, for the same reason
        PackBonus.register(); // always, for the same reason
        Electricity.register(); // always: Shocked and the Taser work on every supernatural
        net.ofatech.supernaturalbloodlines.parts.species.item.SnappedEffect.register();
        net.ofatech.supernaturalbloodlines.parts.species.skill.RipHeartAction.register();
        net.ofatech.supernaturalbloodlines.parts.species.skill.NeckSnapAction.register();
        net.ofatech.supernaturalbloodlines.parts.species.skill.HybridLeapAction.register();
        TurningHandler.register(); // always: the turning is vampires only, no Werewolves needed
        GhoulGates.register();
        net.ofatech.supernaturalbloodlines.parts.species.item.BloodKeys.register();
        net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles.register();
        net.ofatech.supernaturalbloodlines.parts.species.item.BloodDrops.register();
        net.ofatech.supernaturalbloodlines.parts.species.item.BloodMigration.register();
        net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions.install(net.ofatech.supernaturalbloodlines.parts.species.item.BottleBloodAction.INSTANCE);
        net.ofatech.supernaturalbloodlines.parts.species.blood.GiveBloodAction.register();
        net.ofatech.supernaturalbloodlines.parts.species.moon.FullMoonSleep.register(); // no Werewolves needed: "everyone" works without it
        Venom.registerEffectHooks(); // a command can give the venom without Werewolves
        net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook.set(p -> new net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook.Flags(
                net.ofatech.supernaturalbloodlines.core.moon.SleepRules.appliesTo(SpeciesConfig.fullMoonSleep(),
                        net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural.isWerewolf(p)),
                net.ofatech.supernaturalbloodlines.parts.species.moon.AwakeningQueue.pending(p),
                ModList.get().isLoaded("werewolves") ? net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialRiteFactory.noticeOf(p).ordinal() : 0));
        net.ofatech.supernaturalbloodlines.parts.species.group.GroupsRegistry.registerAlways(); // every group type, with or without Werewolves
        net.ofatech.supernaturalbloodlines.shared.moon.EclipseFeed.install(LunarEclipse::active); // the evolution rites read it with or without Werewolves too
        if (ModList.get().isLoaded("werewolves")) {
            net.ofatech.supernaturalbloodlines.parts.species.moon.DelayedAwakening.register();
            FormBlocks.register();
            LunarEclipse.register();
            Anchors.register();
            AlphaRoar.register();
            net.ofatech.supernaturalbloodlines.parts.species.pack.PackMoonGift.register();
            net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions.install(net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaRoarAction.INSTANCE);
            Emissary.register();
            TransitionHandler.register();
            GeneAwakening.register();
            GeneHandler.register();
            PackIndex.registerWolf();
            net.ofatech.supernaturalbloodlines.parts.species.pack.PackLeader.register();
            net.ofatech.supernaturalbloodlines.parts.species.pack.PackDuel.register();
            LineageBackfill.register();
            AlphaBite.register();
            SparkHandler.register(); // after GeneHandler: an awakening comes before the innocent kill that caused it
            DefenderKills.register();
            EyeSync.register();
            // plan 15b: the NPC packs, the weaker spark and the two pack abilities
            net.ofatech.supernaturalbloodlines.parts.species.npc.NpcPackSpawner.register();
            net.ofatech.supernaturalbloodlines.parts.species.npc.NpcPackBrain.register();
            net.ofatech.supernaturalbloodlines.parts.species.npc.WeakSpark.register();
            net.ofatech.supernaturalbloodlines.parts.species.npc.PackSkills.register();
            net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialBoss.register();
            // plan 15d: the pack's NPC members: their orders, hunting trips and chest sorting
            net.ofatech.supernaturalbloodlines.parts.species.npc.NpcOrders.register();
            net.ofatech.supernaturalbloodlines.parts.species.npc.NpcLedger.register();
            net.ofatech.supernaturalbloodlines.parts.species.npc.NpcHunt.register();
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialRiteFactory.LEDGER.clear());
            NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> net.ofatech.supernaturalbloodlines.parts.species.npc.NpcPackCommand.register(e.getDispatcher()));
            NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> PackCommand.register(e.getDispatcher()));
            FormControl.register();
            BloodThirst.register();
            Venom.register();
            SireBond.register();
        }
        modBus.addListener((RegisterPayloadHandlersEvent e) -> {
            PayloadRegistrar registrar = e.registrar(NETWORK_VERSION).optional();
            registrar.playToClient(DownedPayload.TYPE, DownedPayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> DownedScreen.show(payload.downed(), payload.mode(), payload.ticksLeft())));
            registrar.playToServer(DownedGiveUpPayload.TYPE, DownedGiveUpPayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) {
                    Downed.giveUp(p);
                }
            }));
            // the server decides rank and cooldown; a refusal comes back as an action bar message (the key is always registered; a client with the HUD covers it)
            registrar.playToServer(RoarPayload.TYPE, RoarPayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && ModList.get().isLoaded("werewolves")) {
                    Component error = AlphaRoar.handlePayload(p);
                    if (error != null) {
                        p.displayClientMessage(error, true);
                    }
                }
            }));
            // the Alpha Trial warning: the server sends it when the rite was refused for an open True Alpha path; the answer comes back as a confirm
            registrar.playToClient(net.ofatech.supernaturalbloodlines.core.network.TrialWarnPayload.TYPE, net.ofatech.supernaturalbloodlines.core.network.TrialWarnPayload.STREAM_CODEC,
                    (payload, ctx) -> ctx.enqueueWork(net.ofatech.supernaturalbloodlines.shared.hub.TrialWarnHook::fire));
            registrar.playToServer(net.ofatech.supernaturalbloodlines.core.network.TrialConfirmPayload.TYPE, net.ofatech.supernaturalbloodlines.core.network.TrialConfirmPayload.STREAM_CODEC,
                    (payload, ctx) -> ctx.enqueueWork(() -> {
                        if (ctx.player() instanceof ServerPlayer p && ModList.get().isLoaded("werewolves")) {
                            net.ofatech.supernaturalbloodlines.parts.species.pack.AlphaTrialRiteFactory.answer(p);
                        }
                    }));
            registrar.playToClient(RoarEffectPayload.TYPE, RoarEffectPayload.STREAM_CODEC, (payload, ctx) ->
                    ctx.enqueueWork(() -> RoarClient.show(payload.playerId(), payload.ticks())));
        });
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT && ModList.get().isLoaded("werewolves")) {
            PackKeybinds.register(modBus);
        }
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            net.ofatech.supernaturalbloodlines.client.BloodShots.registerIfRequested(); // development screenshots only: inert without its -D flag
            net.ofatech.supernaturalbloodlines.client.DyingShots.registerIfRequested(); // the same, for the dying of the turning
        }
        modBus.addListener((RegisterGameTestsEvent e) -> {
            // a GameTest server rolls no Ripper gene by chance (5% of the vampires the other tests make would drain their victims); the Ripper tests pin their own
            // roll. A dev client or server that only has GameTests enabled keeps the settings and the real roll.
            if (net.neoforged.neoforge.gametest.GameTestHooks.isGametestServer()) {
                net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle.neverRoll();
            }
            e.register(SpeciesGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.EclipseFullMoonGameTests.class);
            e.register(OriginalGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.AugustineGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.TargetedSkillGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.HybridLeapGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.AugustineMakingGameTests.class);
            e.register(WitchGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CommandAliasGameTests.class);
            e.register(HunterGameTests.class);
            e.register(HunterMarkGameTests.class);
            e.register(HunterInstinctGameTests.class);
            e.register(SirelineGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.SpeciesHubGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.RiteUnlockGameTests.class);
            e.register(SirelineCommandGameTests.class);
            e.register(SirelineCompulsionGameTests.class);
            e.register(LineGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineHubGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineRiteGameTests.class);
            // the ring tests need the artifacts part's mountain ash block, found by id: the species part does not import it
            if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(net.ofatech.supernaturalbloodlines.parts.species.line.Imprisonment.RING_BLOCK)) {
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineRiteRingGameTests.class);
            }
            e.register(LineDeathGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineDiscoveryGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.LineWarningGameTests.class);
            e.register(SeveranceGameTests.class);
            e.register(SeveranceRiteGameTests.class);
            e.register(TurningGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BloodBottleGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.VampireBloodGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GiveBloodGameTests.class);
            e.register(GhoulGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.TurningDyingGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.VenomStageGameTests.class);
            e.register(GeneGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.RipperGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.RipperFeedGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.RipperRevealGameTests.class);
            e.register(DoppelgangerVillagerGameTests.class);
            e.register(RevelationGameTests.class);
            if (net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("supernatural")) {
                e.register(SkillRuleGameTests.class);
                if (ModList.get().isLoaded("werewolves")) {
                    e.register(WerewolfSkillRuleGameTests.class);
                }
            }
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.FullMoonSleepGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupInviteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupTypeSwitchGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupAbsenceGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupNoWerewolvesGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenHookGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCircleGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenCostGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenDeathGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenGovernanceGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenRiteGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenRingGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CovenViewGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ClanHookGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ClanRankGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.CharterGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ContestGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.FeedShareGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.SirelineBonusGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.ClanViewGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherhoodHookGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherhoodScopeGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherhoodLeadGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrothersInArmsGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.SharedSightGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherhoodCodeGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherCurseGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherhoodViewGameTests.class);
            if (ModList.get().isLoaded("werewolves")) {
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GroupWolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.MoonWerewolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.NpcPackGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.NpcMemberGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.AlphaTrialGameTests.class);
                e.register(GeneWerewolfGameTests.class);
                e.register(DoppelgangerRiteGameTests.class);
                e.register(SirelineHybridGameTests.class);
                e.register(HunterWerewolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BrotherCurseWolfGameTests.class);
                e.register(HybridGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.BloodBottleWerewolfGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.GiveBloodWerewolfGameTests.class);
                e.register(TurningWerewolfGameTests.class);
                e.register(HybridTraitsGameTests.class);
                e.register(OriginalHybridGameTests.class);
                e.register(WerewolfPackGameTests.class);
                e.register(WerewolfBiteGameTests.class);
                e.register(WerewolfSparkGameTests.class);
                e.register(PackBonusGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.AlphaPackGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.PackReviewGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.SparkRulesGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.PackDuelGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.FreeWillGameTests.class);
                e.register(net.ofatech.supernaturalbloodlines.parts.species.gametest.PackMoonGiftGameTests.class);
                e.register(EclipseElectricityGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("SpeciesPart enabled");
    }

    /** Idempotent: heals SpeciesData if it ever missed a change (lost file, state set while the part was off). */
    public static void syncOriginal(ServerPlayer p) {
        SpeciesData.get(p.server).setOriginal(p.getUUID(), isOriginal(BloodlineAccess.get(p).species()));
    }

    private static boolean isOriginal(Species s) {
        return s == Species.ORIGINAL || s == Species.ORIGINAL_HYBRID;
    }
}
