package net.ofatech.supernaturalbloodlines.restart.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillHelper;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.item.misc.ResetScrollItem;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.restart.Restart;

/**
 * The Tensura side. {@link #whatTensurasResetDoes} records, as a test, what Tensura's own new-player path does (the first thing the plan asked for): the others
 * test the restart that rides on it.
 */
@PrefixGameTestTemplate(false)
public final class RestartTensuraGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation SKILL = ResourceLocation.parse("tensura:godwolf_sense");

    private RestartTensuraGameTests() {
    }

    private static ManasSkill skill() {
        return SkillAPI.getSkillRegistry().get(SKILL);
    }

    /** A player with a race and one earned skill at mastery 50, toggled on. */
    private static ServerPlayer earned(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:human"), false);
        ManasSkillInstance i = skill().createDefaultInstance();
        i.setMastery(50);
        i.getOrCreateTag().putBoolean("NoMagiculeCost", true);
        i.getOrCreateTag().putString("Probe", "kept");
        helper.assertTrue(SkillHelper.learnSkill(p, i), "setup: the skill was not learned");
        TensuraStorages.getPlayerDataFrom(p).setInResetProgress(0);
        return p;
    }

    private static boolean holds(ServerPlayer p) {
        return SkillAPI.getSkillsFrom(p).getSkill(skill()).filter(i -> i.getMastery() >= 0).isPresent();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void whatTensurasResetDoes(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        EnergyHelper.setMaxMagicule(p, 99_999);
        try {
            ResetScrollItem.resetEverything(p);
        } catch (RuntimeException e) {
            helper.fail("Tensura's reset threw on a test player: " + e);
            return;
        }
        helper.assertTrue(!holds(p), "the reset left a Tensura skill the player had earned");
        helper.assertTrue(TensuraStorages.getPlayerDataFrom(p).getInResetProgress() == 1, "the picker is not marked open (inResetProgress "
                + TensuraStorages.getPlayerDataFrom(p).getInResetProgress() + ")");
        helper.assertTrue(RaceAPI.getRaceFrom(p).getRace().filter(r -> r.getRaceId().toString().equals("tensura:human")).isPresent(), "the race is not human: " + RaceAPI.getRaceFrom(p).getRace());
        // recorded: the reset leaves the maximums as they were (the pick sets them, ReincarnationMenu.setRace), so the restart sets a starting human's itself
        helper.assertTrue(EnergyHelper.getMaxMagicule(p) == 99_999, "Tensura's reset now changes the maximum magicule itself (" + EnergyHelper.getMaxMagicule(p) + "): the restart's own reset of it may go");
        helper.assertTrue(p.isInvulnerable(), "the player is not invulnerable while the picker is open");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRestartSealsTheEarnedSkillAndOpensThePicker(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        Restart.run(p, Scope.TENSURA);
        helper.assertTrue(!holds(p), "the skill is still usable after the restart");
        helper.assertTrue(TensuraStorages.getPlayerDataFrom(p).getInResetProgress() == 1, "Tensura's race picker was not asked for");
        Sealed s = SealedAccess.get(p).powers().stream().filter(x -> x.id().equals(SKILL.toString())).findFirst().orElse(null);
        helper.assertTrue(s != null && s.system().equals(Sealed.TENSURA) && s.data().contains("Probe") && s.data().contains("50"), "the record lacks the instance (mastery, tag): " + s);
        helper.assertTrue(p.isInvulnerable(), "the player is not protected while the picker is open");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void nothingComesBackWhileThePickerIsOpen(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        Restart.run(p, Scope.TENSURA);
        EnergyHelper.setMaxMagicule(p, 9_999_999);
        helper.assertTrue(Restart.check(p) == 0 && !holds(p), "a skill came back before the race was picked");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aMetRequirementReturnsTheSkillWithItsMasteryAndTag(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        Restart.run(p, Scope.TENSURA);
        TensuraStorages.getPlayerDataFrom(p).setInResetProgress(0); // the race was picked
        Sealed s = SealedAccess.get(p).powers().stream().filter(x -> x.id().equals(SKILL.toString())).findFirst().orElseThrow();
        EnergyHelper.setMaxMagicule(p, 10);
        if (s.cost() >= 10 && !s.raceOwned()) {
            helper.assertTrue(Restart.check(p) == 0 && !holds(p), "it came back before max magicule passed its cost " + s.cost());
        }
        EnergyHelper.setMaxMagicule(p, Math.max(s.cost(), 0) + 1_000);
        helper.assertTrue(s.raceOwned() || Restart.check(p) == 1, "the met requirement did not bring it back: " + s);
        if (s.raceOwned()) {
            Restart.run(p, Scope.ALL); // not the case for a human: kept for a race that has it
            helper.fail("the probe skill is a race skill of a human");
            return;
        }
        ManasSkillInstance back = SkillAPI.getSkillsFrom(p).getSkill(skill()).orElse(null);
        helper.assertTrue(back != null && back.getMastery() == 50 && "kept".equals(back.getTag().getString("Probe")), "mastery or tag lost: " + back);
        helper.assertTrue(SealedAccess.get(p).isEmpty() && SkillUtils.hasSkill(p, skill()), "still sealed: " + SealedAccess.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSkillTheNewRaceGivesIsResolvedWithoutBeingGivenTwice(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        Restart.run(p, Scope.TENSURA);
        TensuraStorages.getPlayerDataFrom(p).setInResetProgress(0);
        ManasSkillInstance given = skill().createDefaultInstance();
        given.getOrCreateTag().putBoolean("NoMagiculeCost", true);
        helper.assertTrue(SkillHelper.learnSkill(p, given), "setup: the race's skill was not learned");
        helper.assertTrue(Restart.check(p) == 1 && SealedAccess.get(p).isEmpty(), "a held skill stayed sealed: " + SealedAccess.get(p));
        helper.assertTrue(SkillAPI.getSkillsFrom(p).getSkill(skill()).orElseThrow().getMastery() >= 50, "the better mastery was not kept");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void restartAllOnAFakePlayerIsConsistent(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        EnergyHelper.setMaxMagicule(p, 99_999);
        Restart.run(p, Scope.ALL);
        helper.assertTrue(!holds(p) && SealedAccess.get(p).has(Sealed.TENSURA, SKILL.toString()), "not sealed");
        helper.assertTrue(p.getAttributeValue(TensuraAttributes.MAX_MAGICULE) > 0 && EnergyHelper.getMaxMagicule(p) < 99_999, "the energy is not a starting value: " + EnergyHelper.getMaxMagicule(p));
        Restart.run(p, Scope.ALL);
        helper.assertTrue(SealedAccess.get(p).powers().stream().filter(x -> x.id().equals(SKILL.toString())).count() == 1, "sealed twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTensuraScopeCommandRuns(GameTestHelper helper) {
        ServerPlayer p = earned(helper);
        var out = new RestartKit.Capture();
        helper.assertTrue(RestartKit.run(p, 2, out, "edit @s restart tensura") == 1 && SealedAccess.get(p).has(Sealed.TENSURA, SKILL.toString()), out.text());
        helper.succeed();
    }
}
