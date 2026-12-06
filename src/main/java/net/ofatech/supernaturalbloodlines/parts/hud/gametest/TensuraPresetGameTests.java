package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.network.c2s.RequestAbilityModeChangePacket;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ability.IAbility;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.InputPlan;
import net.ofatech.supernaturalbloodlines.core.hud.KeyPlan;
import net.ofatech.supernaturalbloodlines.core.hud.PresetPair;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * 13b Task 2, the open hook: does Tensura's server refuse a skill that is in the next preset (the right column) without Tensura Slots' mixin?
 * <b>Yes</b> (javap, then these tests): Tensura's {@code AbilityHandler} answers ManasCore's {@code ACTIVATE_SKILL} event with
 * {@code interruptFalse} unless {@code isAbilityInActivePreset(keyNumber, skill, mode)}, and every overload of that method looks only at the
 * active preset. So the HUD part carries the reserved {@code AbilityStorageNextPresetMixin} (switch {@code next_preset_active}); these tests
 * were red before it. The key number is the slot index inside the preset, for both columns.
 */
@PrefixGameTestTemplate(false)
public final class TensuraPresetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** Any Tensura skill that ManasCore lets a player hold when it is in the active preset (checked over the first 80 skills). */
    private static final ResourceLocation SKILL = ResourceLocation.parse("tensura:aura_slash");
    private static final ResourceLocation OTHER = ResourceLocation.parse("tensura:battlewill");

    private TensuraPresetGameTests() {
    }

    private static ManasSkill skill(ResourceLocation id) {
        return SkillAPI.getSkillRegistry().get(id);
    }

    private static ServerPlayer player(GameTestHelper helper, int active) {
        ServerPlayer p = TestPlayers.create(helper);
        SkillAPI.getSkillsFrom(p).learnSkill(skill(SKILL));
        SkillAPI.getSkillsFrom(p).learnSkill(skill(OTHER));
        TensuraStorages.getAbilityFrom(p).setActivePreset(active);
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSkillInTheActivePresetCountsAsActive(GameTestHelper helper) {
        ServerPlayer p = player(helper, 0);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setAbilitySlot(0, 1, skill(SKILL), 0);
        helper.assertTrue(ab.isAbilityInActivePreset(1, skill(SKILL), 0), "the control: slot 1 of the active preset");
        helper.assertTrue(SkillAPI.getSkillsFrom(p).startHoldSkill(SKILL, 1, 0), "the control: the activation packet's call is refused for a skill in the active preset");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSkillInTheNextPresetCountsAsActiveForTheFourChecks(GameTestHelper helper) {
        ServerPlayer p = player(helper, 0);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setAbilitySlot(PresetPair.right(0, PresetPair.TENSURA_PRESETS), 2, skill(SKILL), 0);
        ManasSkill s = skill(SKILL);
        helper.assertTrue(ab.isAbilityInActivePreset(2, s, 0), "(slot, skill, mode): what the activation event asks");
        helper.assertTrue(ab.isAbilityInActivePreset(2, s), "(slot, skill)");
        helper.assertTrue(ab.isAbilityInActivePreset(s, 0), "(skill, mode)");
        helper.assertTrue(ab.isAbilityInActivePreset(s), "(skill): what passives ask");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theActivationPacketAcceptsASkillInTheNextPreset(GameTestHelper helper) {
        ServerPlayer p = player(helper, 0);
        TensuraStorages.getAbilityFrom(p).setAbilitySlot(1, 1, skill(SKILL), 0);
        helper.assertTrue(SkillAPI.getSkillsFrom(p).startHoldSkill(SKILL, 1, 0), "Tensura refused a skill in preset N+1 (the HUD's right column)");
        helper.succeed();
    }

    /** The switch: with `next_preset_active` false the mixin steps aside and Tensura's own refusal comes back. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffTensuraRefusesTheNextPresetAgain(GameTestHelper helper) {
        ServerPlayer p = player(helper, 0);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setAbilitySlot(PresetPair.right(0, PresetPair.TENSURA_PRESETS), 2, skill(SKILL), 0);
        HudConfig.NEXT_PRESET_ACTIVE.set(false);
        try {
            helper.assertTrue(!ab.isAbilityInActivePreset(2, skill(SKILL), 0), "the check still says yes with the switch off");
            helper.assertTrue(!ab.isAbilityInActivePreset(skill(SKILL)), "the passive check still says yes with the switch off");
            helper.assertTrue(!SkillAPI.getSkillsFrom(p).startHoldSkill(SKILL, 2, 0), "the activation was accepted with the switch off");
        } finally {
            HudConfig.NEXT_PRESET_ACTIVE.set(true);
        }
        helper.assertTrue(ab.isAbilityInActivePreset(2, skill(SKILL), 0), "the switch back on did not bring the answer back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void thePresetAfterTheLastIsTheFirst(GameTestHelper helper) {
        ServerPlayer p = player(helper, PresetPair.TENSURA_PRESETS - 1);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setAbilitySlot(0, 0, skill(SKILL), 0);
        helper.assertTrue(ab.isAbilityInActivePreset(0, skill(SKILL), 0), "preset 9 pairs with preset 1");
        helper.succeed();
    }

    private static final ResourceLocation PREDATOR = ResourceLocation.parse("tensura:predator");

    /** What the client sends for a slot key with the mode key held ({@code TensuraInput.press}), applied by Tensura's own server handler. */
    private static void modeKeyAndSlot(ServerPlayer p, int hudSlot, int shownMode, KeyPlan.Mode change) {
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        InputPlan.Step step = InputPlan.forPress(hudSlot, PREDATOR, shownMode, change == KeyPlan.Mode.NEXT, change == KeyPlan.Mode.PREVIOUS, ab.getActivePreset(), ab.getPresets().size());
        RequestAbilityModeChangePacket.changeModePacket(step.keyNumber(), step.preset(), step.backwards()).changeMode(p);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theModeKeyAndASlotKeyStepPredatorThroughItsFiveModesAndAround(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        WheelTestKit.learn(p, PREDATOR);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setActivePreset(0);
        ab.setAbilitySlot(0, 1, skill(PREDATOR), 0);
        int[] expected = {1, 2, 3, 4, 0};
        for (int i = 0; i < expected.length; i++) {
            modeKeyAndSlot(p, 1, ab.getAbilitySlot(0, 1).getMode(), KeyPlan.Mode.NEXT);
            helper.assertTrue(ab.getAbilitySlot(0, 1).getMode() == expected[i], "step " + i + ": Predator is on mode " + ab.getAbilitySlot(0, 1).getMode() + ", expected " + expected[i]);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theModeKeyShiftAndASlotKeyStepPredatorBack(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        WheelTestKit.learn(p, PREDATOR);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setActivePreset(0);
        ab.setAbilitySlot(0, 0, skill(PREDATOR), 0);
        int[] expected = {4, 3, 2, 1, 0};
        for (int i = 0; i < expected.length; i++) {
            modeKeyAndSlot(p, 0, ab.getAbilitySlot(0, 0).getMode(), KeyPlan.Mode.PREVIOUS);
            helper.assertTrue(ab.getAbilitySlot(0, 0).getMode() == expected[i], "back step " + i + ": Predator is on mode " + ab.getAbilitySlot(0, 0).getMode() + ", expected " + expected[i]);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRightColumnChangesTheModeInTheNextPresetAndLeavesTheActiveOneAlone(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        WheelTestKit.learn(p, PREDATOR);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setActivePreset(3);
        int next = PresetPair.right(3, ab.getPresets().size());
        ab.setAbilitySlot(next, 2, skill(PREDATOR), 0);
        modeKeyAndSlot(p, 5, 0, KeyPlan.Mode.NEXT);
        helper.assertTrue(ab.getAbilitySlot(next, 2).getMode() == 1, "the right column's Predator did not move: " + ab.getAbilitySlot(next, 2).getMode());
        helper.assertTrue(ab.getActivePreset() == 3, "a mode change moved the active preset");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSlotKeyWithNoModeKeyActivatesAndDoesNotChangeTheMode(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        WheelTestKit.learn(p, PREDATOR);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setActivePreset(0);
        ab.setAbilitySlot(0, 0, skill(PREDATOR), 2);
        InputPlan.Step step = InputPlan.forPress(0, PREDATOR, 2, false, false, 0, ab.getPresets().size());
        helper.assertTrue(step.kind() == InputPlan.Kind.ACTIVATE && step.mode() == 2, "a plain press is an activation of the shown mode: " + step);
        helper.assertTrue(ab.getAbilitySlot(0, 0).getMode() == 2, "the mode moved without the mode key");
        helper.succeed();
    }

    /** Alt + scroll is Tensura's own handler sending this packet with the scroll amount; the HUD's slots follow because they read the active preset every tick. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theScrollPacketMovesTheActivePresetBothWaysAndWrapsAtTheEnds(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        int last = ab.getPresets().size() - 1;
        helper.assertTrue(last == PresetPair.TENSURA_PRESETS - 1, "Tensura has " + ab.getPresets().size() + " presets, the HUD pairs " + PresetPair.TENSURA_PRESETS);
        ab.setActivePreset(0);
        RequestAbilityModeChangePacket.changePresetPacket(1.0, true).changePreset(p);
        helper.assertTrue(ab.getActivePreset() == 1, "scroll up from 0: " + ab.getActivePreset());
        RequestAbilityModeChangePacket.changePresetPacket(-1.0, true).changePreset(p);
        helper.assertTrue(ab.getActivePreset() == 0, "scroll down from 1: " + ab.getActivePreset());
        RequestAbilityModeChangePacket.changePresetPacket(-1.0, true).changePreset(p);
        helper.assertTrue(ab.getActivePreset() == last, "scroll down from the first wraps to the last: " + ab.getActivePreset());
        RequestAbilityModeChangePacket.changePresetPacket(1.0, true).changePreset(p);
        helper.assertTrue(ab.getActivePreset() == 0, "scroll up from the last wraps to the first: " + ab.getActivePreset());
        helper.assertTrue(PresetPair.left(ab.getActivePreset()) == 0 && PresetPair.right(ab.getActivePreset(), ab.getPresets().size()) == 1, "the HUD's two columns follow the active preset");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void onlyTheNextPresetCountsAndOnlyAtItsSlot(GameTestHelper helper) {
        ServerPlayer p = player(helper, 0);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        ab.setAbilitySlot(1, 0, skill(SKILL), 0);
        ab.setAbilitySlot(2, 0, skill(OTHER), 0);
        helper.assertTrue(!ab.isAbilityInActivePreset(skill(OTHER)), "a skill two presets away counts as active");
        helper.assertTrue(!ab.isAbilityInActivePreset(0, skill(OTHER), 0), "a skill two presets away is allowed to activate");
        helper.assertTrue(!ab.isAbilityInActivePreset(1, skill(SKILL), 0), "the next preset's slot 1 was accepted for the skill that is in slot 0");
        helper.assertTrue(!ab.isAbilityInActivePreset(0, skill(SKILL), 3), "a wrong mode was accepted");
        helper.assertTrue(!SkillAPI.getSkillsFrom(p).startHoldSkill(OTHER, 0, 0), "Tensura activated a skill two presets away");
        helper.succeed();
    }
}
