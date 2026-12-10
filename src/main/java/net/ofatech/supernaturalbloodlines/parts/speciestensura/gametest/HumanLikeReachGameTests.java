package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Source;
import net.ofatech.supernaturalbloodlines.core.race.RaceGraphEpoch;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.OutcomeExecutor;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesEligibility;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.HumanLikeSource;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.SpeciesTensuraConfig;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * R361: for the bloodline and biology checks a race is human-like when a race ahead of it on its evolution line is (Lizardman, Ogre, Goblin), an OP's removal
 * still wins, the switch gives the old set back, groups and perception keep it, and the refusal names the race. Needs the species and species_tensura parts.
 */
@PrefixGameTestTemplate(false)
public final class HumanLikeReachGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String NOT_HUMAN_LIKE = Outcome.REFUSAL_PREFIX + "not_human_like";
    /** Start races whose line never reaches a human-like race. */
    private static final String[] STAY_REFUSED = {"tensura:slime", "tensura:orc", "tensura:ghoul", "tensura:vampire"};

    private HumanLikeReachGameTests() {}

    private static boolean runnable(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("species") || !EnabledParts.isEnabled("speciesTensura")) {
            helper.succeed();
            return false;
        }
        return true;
    }

    private static void setRace(ServerPlayer p, String id) {
        try {
            RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
        } catch (RuntimeException e) {
            throw new IllegalStateException("setting the race " + id + ": " + e, e);
        }
    }

    /** What the rules say to the rite on a fresh state, with this player's real context: nothing is written to the player. */
    private static Outcome immortality(ServerPlayer p) {
        return BloodlineRules.apply(BloodlineState.NONE, BloodlineEvent.RITE_OF_IMMORTALITY, SpeciesContext.of(p, null));
    }

    private static boolean refusedAsNotHumanLike(Outcome out) {
        return out.refused() && out.refusalKey().equals(NOT_HUMAN_LIKE);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void lizardmanOgreAndGoblinAreHumanLikeByDefault(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        for (String id : new String[] {"tensura:lizardman", "tensura:dragonewt", "tensura:ogre", "tensura:kijin", "tensura:goblin", "tensura:hobgoblin"}) {
            setRace(p, id);
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), id + " is not human-like for a bloodline");
            helper.assertTrue(SpeciesContext.of(p, null).humanLike(), id + ": the bloodline context is not human-like");
            helper.assertTrue(TurningHandler.isHumanLikeBlood(p), id + " has no human blood");
            helper.assertTrue(!refusedAsNotHumanLike(immortality(p)), id + " was refused the Rite of Immortality as not human-like");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceThatNeverReachesOneStaysRefused(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        for (String id : STAY_REFUSED) {
            setRace(p, id);
            helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p), id + " is human-like for a bloodline");
            helper.assertTrue(refusedAsNotHumanLike(immortality(p)), id + " was not refused as not human-like");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAdminRemovalOverridesTheReachAndAnAddStillAdds(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = TestPlayers.create(helper);
        try {
            setRace(p, "tensura:lizardman");
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "setup: a lizardman is not human-like");
            HumanLikeSource.remove(server, "tensura:lizardman");
            helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p) && !TurningHandler.isHumanLikeBlood(p), "a lizardman removed by an OP is still human-like");
            setRace(p, "tensura:ogre");
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "removing the lizardman took the ogre out");
            HumanLikeSource.remove(server, "tensura:ogre");
            helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p), "an ogre removed by an OP is still human-like");
            HumanLikeSource.add(server, "tensura:ogre");
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "an ogre added back is not human-like");
            setRace(p, "tensura:slime");
            HumanLikeSource.add(server, "tensura:slime");
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "a slime added by an OP is not human-like");
        } finally {
            HumanLikeSource.reset(server);
        }
        helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p), "a reset left the slime human-like");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aConfigRemovalOverridesTheReachToo(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        SpeciesTensuraConfig.overrideHumanLike(null, java.util.List.of(), java.util.List.of("tensura:lizardman"));
        try {
            setRace(p, "tensura:lizardman");
            helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p), "a lizardman the config removes is human-like");
        } finally {
            SpeciesTensuraConfig.overrideHumanLike(null, null, null);
        }
        helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "the lizardman did not come back with the config");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchingTheRuleOffGivesTheOldSetBack(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        SpeciesTensuraConfig.overrideHumanLikeByEvolution(false);
        try {
            Set<String> old = HumanLikeSource.effective().ids();
            helper.assertTrue(HumanLikeSource.effectiveForBloodline().ids().equals(old), "the set is not the old one with the switch off");
            for (String id : new String[] {"tensura:lizardman", "tensura:ogre", "tensura:goblin", "tensura:kijin"}) {
                setRace(p, id);
                helper.assertTrue(!SpeciesEligibility.isHumanLikeForBloodline(p), id + " is human-like with the rule off");
            }
            setRace(p, "tensura:elf");
            helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "an elf is not human-like with the rule off");
        } finally {
            SpeciesTensuraConfig.overrideHumanLikeByEvolution(null);
        }
        setRace(p, "tensura:lizardman");
        helper.assertTrue(SpeciesEligibility.isHumanLikeForBloodline(p), "the rule did not come back with the switch");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void groupsAndPerceptionKeepTheStrictSet(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        helper.assertTrue(!SpeciesEligibility.isHumanLike(p), "the groups' check follows the reach rule");
        helper.assertTrue(!HumanLikeSource.contains("tensura:lizardman") && HumanLikeSource.containsForBloodline("tensura:lizardman"), "the two answers are not apart");
        helper.assertTrue(HumanLikeSource.effectiveForBloodline().why().get("tensura:lizardman") == Source.REACHES, "the lizardman is not listed as reaching one");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theAnswerIsMadeAgainWhenTheGraphOrTheListsChange(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        var first = HumanLikeSource.effectiveForBloodline();
        helper.assertTrue(first == HumanLikeSource.effectiveForBloodline(), "the answer is made again on every read");
        RaceGraphEpoch.bump();
        var second = HumanLikeSource.effectiveForBloodline();
        helper.assertTrue(second != first && second.ids().equals(first.ids()), "a change of the race merge did not make the answer again");
        SpeciesTensuraConfig.overrideHumanLike(null, java.util.List.of("tensura:slime"), null);
        try {
            helper.assertTrue(HumanLikeSource.containsForBloodline("tensura:slime"), "a config reload did not make the answer again");
        } finally {
            SpeciesTensuraConfig.overrideHumanLike(null, null, null);
        }
        helper.assertTrue(!HumanLikeSource.containsForBloodline("tensura:slime"), "the config's list stayed after it left");
        helper.succeed();
    }

    private static Object firstArg(Component line) {
        return line != null && line.getContents() instanceof TranslatableContents t && t.getArgs().length > 0 ? t.getArgs()[0] : null;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRefusalNamesTheRaceAndTheFix(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        RecordingPlayer p = RecordingPlayer.create(helper);
        setRace(p, "tensura:slime");
        try {
            Outcome out = immortality(p);
            helper.assertTrue(refusedAsNotHumanLike(out), "setup: the slime was not refused: " + out);
            OutcomeExecutor.run(p, out);
            Component name = RaceAPI.getRaceRegistry().get(ResourceLocation.parse("tensura:slime")).getName();
            helper.assertTrue(name.equals(firstArg(p.message(NOT_HUMAN_LIKE))), "the refusal does not carry the race's name: " + p.message(NOT_HUMAN_LIKE));
            helper.assertTrue(p.countOnActionBar(NOT_HUMAN_LIKE) == 1 && p.countInChat(NOT_HUMAN_LIKE) == 1, "not told once on each channel: " + p.heard());
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theDoppelgangerRefusalNamesTheRaceOnlyWhenTheRaceIsTheReason(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        RecordingPlayer p = RecordingPlayer.create(helper);
        setRace(p, "tensura:slime");
        RiteTell.refuse(p, RiteTell.GENE_NOT_HUMAN_LIKE);
        Component name = RaceAPI.getRaceRegistry().get(ResourceLocation.parse("tensura:slime")).getName();
        helper.assertTrue(name.equals(firstArg(p.message(RiteTell.GENE_NOT_HUMAN_LIKE_RACE))), "the taglock refusal does not name a slime's race: " + p.heard());
        RecordingPlayer elf = RecordingPlayer.create(helper);
        setRace(elf, "tensura:elf");
        RiteTell.refuse(elf, RiteTell.GENE_NOT_HUMAN_LIKE);
        helper.assertTrue(elf.received(RiteTell.GENE_NOT_HUMAN_LIKE) && !elf.received(RiteTell.GENE_NOT_HUMAN_LIKE_RACE),
                "a human-like elf was told its race is the reason: " + elf.heard());
        helper.succeed();
    }

    /** Owner 2026-12-10: the hub names the player's Tensura race, and says whether it is human-like. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHubNamesTheTensuraRaceAndWhetherItIsHumanLike(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        RecordingPlayer slime = RecordingPlayer.create(helper);
        setRace(slime, "tensura:slime");
        RecordingPlayer elf = RecordingPlayer.create(helper);
        setRace(elf, "tensura:elf");
        Component name = RaceAPI.getRaceRegistry().get(ResourceLocation.parse("tensura:elf")).getName();
        helper.assertTrue(name.equals(net.ofatech.supernaturalbloodlines.shared.species.TensuraRaceId.name(elf)), "the hub does not name an elf's race");
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload.of(slime).humanLike(), "a slime is human-like in the hub");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload.of(elf).humanLike(), "an elf is not human-like in the hub");
        helper.succeed();
    }
}
