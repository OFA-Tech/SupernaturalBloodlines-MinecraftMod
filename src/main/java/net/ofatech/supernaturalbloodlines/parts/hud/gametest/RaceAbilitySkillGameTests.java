package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ability.AbilitySlot;
import io.github.manasmods.tensura.storage.ability.IAbility;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import net.ofatech.supernaturalbloodlines.core.wheel.SlotPlan;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.tensura.RaceAbilitySkills;

/** The race ability as a Tensura skill (owner 2026-12-09): registered, held only by races with an ability, it starts and ends the race's ability, and old pins move into Tensura's preset without overwriting a skill. Needs Tensura. */
@PrefixGameTestTemplate(false)
public final class RaceAbilitySkillGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RaceAbilitySkillGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void skillIsRegisteredWithTensura(GameTestHelper helper) {
        helper.assertTrue(SkillAPI.getSkillRegistry().get(RaceAbilitySkills.ID) != null, "the race ability skill is not in ManasCore's registry");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void onlyARaceWithAnAbilityHoldsTheSkill(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(WheelTensuraGameTests.id("harpy"), false);
        RaceAbilitySkills.sync(p);
        helper.assertTrue(SkillAPI.getSkillsFrom(p).getSkill(RaceAbilitySkills.ID).isPresent(), "a harpy did not get the race ability skill");
        RaceAPI.getRaceFrom(p).setRace(WheelTensuraGameTests.id("beastfolk"), false);
        RaceAbilitySkills.sync(p);
        helper.assertTrue(SkillAPI.getSkillsFrom(p).getSkill(RaceAbilitySkills.ID).isEmpty(), "a beastfolk kept the race ability skill");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pressStartsAndReleaseEndsTheRaceAbility(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(WheelTensuraGameTests.id("harpy"), false);
        RaceAbilitySkills.sync(p);
        ManasSkillInstance inst = SkillAPI.getSkillsFrom(p).getSkill(RaceAbilitySkills.ID).orElseThrow();
        inst.getSkill().onPressed(inst, p, 0, 0);
        helper.assertTrue(RaceAPI.getRaceFrom(p).hasHeldAbility(), "pressing the skill did not start the race ability");
        inst.getSkill().onRelease(inst, p, 5, 0, 0);
        helper.assertTrue(!RaceAPI.getRaceFrom(p).hasHeldAbility(), "releasing the skill did not end the race ability");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pinnedRaceMovesToEmptyPresetSlot(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(WheelTensuraGameTests.id("harpy"), false);
        RaceAbilitySkills.sync(p);
        helper.assertTrue(LoadoutService.set(p, 1, LoadoutRules.RACE_ABILITY) == null, "setup: the old pin was refused");
        RaceAbilitySkills.migratePin(p);
        AbilitySlot slot = tensuraSlot(p, 1);
        helper.assertTrue(slot != null && !slot.isEmpty() && RaceAbilitySkills.ID.equals(slot.getSkill().getRegistryName()), "the pin did not move into the empty Tensura slot");
        helper.assertTrue(LoadoutService.get(p).get(1).isEmpty(), "the old pin was not cleared");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pinnedRaceNeverReplacesASkill(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(WheelTensuraGameTests.id("harpy"), false);
        RaceAbilitySkills.sync(p);
        WheelTestKit.learn(p, WheelTensuraGameTests.id("gravity_flight"));
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        SlotPlan.TensuraSlot t = SlotPlan.tensura(0, ab.getActivePreset(), ab.getPresets().size());
        ab.setAbilitySlot(t.preset(), t.slot(), SkillAPI.getSkillRegistry().get(WheelTensuraGameTests.id("gravity_flight")), 0);
        helper.assertTrue(LoadoutService.set(p, 0, LoadoutRules.RACE_ABILITY) == null, "setup: the old pin was refused");
        RaceAbilitySkills.migratePin(p);
        AbilitySlot slot = tensuraSlot(p, 0);
        helper.assertTrue(slot != null && WheelTensuraGameTests.id("gravity_flight").equals(slot.getSkill().getRegistryName()), "the migration overwrote the player's skill");
        helper.assertTrue(LoadoutService.get(p).get(0).isEmpty(), "the old pin was not cleared");
        helper.succeed();
    }

    private static AbilitySlot tensuraSlot(ServerPlayer p, int hudSlot) {
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        SlotPlan.TensuraSlot t = SlotPlan.tensura(hudSlot, ab.getActivePreset(), ab.getPresets().size());
        return ab.getAbilitySlot(t.preset(), t.slot());
    }
}
