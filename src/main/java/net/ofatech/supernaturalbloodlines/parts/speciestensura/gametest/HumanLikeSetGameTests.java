package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.HumanLikeSource;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.SpeciesTensuraConfig;

/** The human-like set (R360): Tensura's tag and evolutions minus undead, daemon and the vampire line, ours on top, then config and world edits. */
@PrefixGameTestTemplate(false)
public final class HumanLikeSetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Set<String> VAMPIRE_LINE = Set.of("tensura:vampire", "tensura:vampire_overcomer", "tensura:vampire_lord", "tensura:divine_vampire");

    private HumanLikeSetGameTests() {}

    private static void note(String proof, String text) {
        SupernaturalBloodlines.LOGGER.info("PLAN23 {} {}", proof, text);
    }

    private static boolean runnable(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("species") || !EnabledParts.isEnabled("speciesTensura")) {
            note("T17", "SKIPPED: needs species and species_tensura");
            helper.succeed();
            return false;
        }
        return true;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSetContainsBaseRacesAndEvolved(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        Set<String> set = HumanLikeSource.effective().ids();
        note("T17", "human-like set size=" + set.size() + " sample=" + set.stream().limit(5).toList());
        for (String id : new String[] {"tensura:human", "tensura:dwarf", "tensura:elf", "tensura:merfolk", "tensura:beastfolk", "tensura:enlightened_human",
                "tensura:human_saint", "tensura:divine_elf", "tensura:spirit_beast"}) {
            helper.assertTrue(set.contains(id), "missing " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noVampireUndeadOrSlimeIsHumanLike(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        Set<String> set = HumanLikeSource.effective().ids();
        Set<String> leaked = new TreeSet<>(VAMPIRE_LINE);
        leaked.retainAll(set);
        helper.assertTrue(leaked.isEmpty(), "the vampire line leaked into the human-like set: " + leaked);
        for (String id : new String[] {"tensura:ghoul", "tensura:slime", "tensura:orc"}) {
            helper.assertTrue(!set.contains(id), id + " is human-like");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSetIncludesOurApexRaces(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        Set<String> set = HumanLikeSource.effective().ids();
        helper.assertTrue(set.stream().anyMatch(id -> id.startsWith("supernaturalbloodlines:")), "none of our own races is human-like: " + set);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAdminEditChangesEveryRoutedAnswerAtOnce(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:elf"), false);
        try {
            helper.assertTrue(SpeciesEligibility.isHumanLike(p) && TurningHandler.isHumanLikeBlood(p), "setup: an elf is not human-like");
            HumanLikeSource.remove(server, "tensura:elf");
            helper.assertTrue(!SpeciesEligibility.isHumanLike(p) && !TurningHandler.isHumanLikeBlood(p), "an elf removed by an OP is still human-like");
            HumanLikeSource.add(server, "tensura:elf");
            helper.assertTrue(SpeciesEligibility.isHumanLike(p), "an elf added back is not human-like");
            RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
            helper.assertTrue(!SpeciesEligibility.isHumanLike(p), "setup: a slime is human-like");
            HumanLikeSource.add(server, "tensura:slime");
            helper.assertTrue(SpeciesEligibility.isHumanLike(p) && TurningHandler.isHumanLikeBlood(p), "a slime added by an OP is not human-like");
        } finally {
            HumanLikeSource.reset(server);
        }
        helper.assertTrue(!SpeciesEligibility.isHumanLike(p), "a reset left the slime human-like");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theConfigListsApplyBeforeTheWorldEdits(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        SpeciesTensuraConfig.overrideHumanLike(null, java.util.List.of("tensura:slime"), java.util.List.of("tensura:elf"));
        HumanLikeSource.invalidate();
        try {
            Set<String> set = HumanLikeSource.effective().ids();
            helper.assertTrue(set.contains("tensura:slime") && !set.contains("tensura:elf"), "the config lists did not apply: " + set.contains("tensura:slime") + " " + set.contains("tensura:elf"));
            HumanLikeSource.add(server, "tensura:elf");
            helper.assertTrue(HumanLikeSource.contains("tensura:elf"), "a world add did not win over the config's removal");
        } finally {
            HumanLikeSource.reset(server);
            SpeciesTensuraConfig.overrideHumanLike(null, null, null);
            HumanLikeSource.invalidate();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void dynamicOffAnswersTheFixedList(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        SpeciesTensuraConfig.overrideHumanLike(false, null, null);
        HumanLikeSource.invalidate();
        try {
            Set<String> set = HumanLikeSource.effective().ids();
            helper.assertTrue(set.contains("tensura:human") && set.contains("tensura:divine_human"), "the fixed list lacks its races: " + set);
        } finally {
            SpeciesTensuraConfig.overrideHumanLike(null, null, null);
            HumanLikeSource.invalidate();
        }
        helper.succeed();
    }
}
