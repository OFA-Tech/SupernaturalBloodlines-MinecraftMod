package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceTreeSync;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;

/** The evolution tree the server tells a player's gallery: every branch below the race and the races merged into them. */
@PrefixGameTestTemplate(false)
public final class RaceTreeGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RaceTreeGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void lizardmanTreeReachesTheDragonewtBranchButNotTheMergedDragonoid(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lizardman"), false);
        FormService.refresh(p);
        List<String> sent = p.getData(AppearanceSaved.TREE);
        List<String> races = sent.stream().map(SlotOffer::raceOf).toList();
        SupernaturalBloodlines.LOGGER.info("RaceTree lizardman: {}", sent);
        helper.assertTrue(sent.equals(RaceTreeSync.entries("tensura:lizardman")), "the tree was not sent to the player: " + sent);
        helper.assertTrue(races.get(0).equals("tensura:lizardman"), "the race itself is not first: " + races);
        helper.assertTrue(races.contains("tensura:dragonewt") && races.contains("tensura:true_dragonewt"), "the Dragonewt branch is missing: " + races);
        if (ModList.get().isLoaded("mysticism") && net.ofatech.supernaturalbloodlines.core.race.MergedRaces.merged().containsKey("mysticism:dragonoid")) {
            // owner 2026-12-14: a merge's races go down its line only. Lizardman is above the Dragonewt = Dragonoid group, so it keeps its own branch (True Dragonoid
            // through the merge's redirect, and Milim's pieces with it) but not Dragonoid, merged in beside it
            helper.assertFalse(races.contains("mysticism:dragonoid"), "the race merged into Dragonewt reached the Lizardman above it: " + races);
            helper.assertTrue(races.contains("mysticism:true_dragonoid") && RaceTreeSync.pieces("tensura:lizardman").contains("milim_claws"), "the Dragonewt branch lost Milim's line: " + races);
        }
        helper.succeed();
    }

    /** Owner rule 2026-12-13: a True Dragonewt is on the Dragonewt = Dragonoid line, so the races above it and Milim's line are its tree too. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTrueDragonewtTreeHoldsTheWholeMergedLine(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms") || !net.ofatech.supernaturalbloodlines.core.race.MergedRaces.merged().containsKey("mysticism:dragonoid")) {
            helper.succeed();
            return;
        }
        List<String> races = RaceTreeSync.entries("tensura:true_dragonewt").stream().map(SlotOffer::raceOf).toList();
        helper.assertTrue(races.containsAll(List.of("tensura:lizardman", "tensura:dragonewt", "mysticism:dragonoid", "mysticism:true_dragonoid")), "the merged line is missing: " + races);
        List<String> pieces = RaceTreeSync.pieces("tensura:true_dragonewt");
        helper.assertTrue(pieces.contains("milim_claws") && pieces.contains("gabiru_horns"), "Milim's and Gabiru's pieces are not offered: " + pieces);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceChangeBringsTheNewTree(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lizardman"), false);
        FormService.refresh(p);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:elf"), false);
        FormService.refresh(p);
        List<String> races = p.getData(AppearanceSaved.TREE).stream().map(SlotOffer::raceOf).toList();
        helper.assertTrue(races.get(0).equals("tensura:elf") && !races.contains("tensura:dragonewt"), "the old tree stayed: " + races);
        helper.succeed();
    }
}
