package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.Loadout;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerKind;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.TensuraProvider;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelService;

/**
 * Tensura's race ability in one of our six slots (owner playtest 2026-12-06): it can be put in a slot and survives the save, a held one is held while the key is down and
 * ends on key up, one that does not hold is one tap, and a slot whose race lost the ability is freed. Needs Tensura.
 */
@PrefixGameTestTemplate(false)
public final class RaceSlotGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation RACE = LoadoutRules.RACE_ABILITY;

    private RaceSlotGameTests() {
    }

    private static ResourceLocation id(String path) {
        return WheelTensuraGameTests.id(path);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRaceAbilityCanBeSlottedAndSurvivesTheSave(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("harpy"), false);
        helper.assertTrue(LoadoutService.set(p, 2, RACE) == null, "the race ability was refused for a harpy");
        net.minecraft.nbt.Tag saved = Loadout.CODEC.encodeStart(NbtOps.INSTANCE, LoadoutService.get(p)).getOrThrow();
        Loadout back = Loadout.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertTrue(back.get(2).equals(Optional.of(RACE)), "the slot did not survive the save: " + back);
        helper.assertTrue(back.equals(LoadoutService.get(p)), "the saved loadout is not the live one");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceWithoutAnAbilityCannotSlotIt(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        String none = LoadoutService.set(p, 0, RACE);
        helper.assertTrue(none != null && none.endsWith("not_unlocked"), "a player with no race slotted the ability: " + none);
        RaceAPI.getRaceFrom(p).setRace(id("beastfolk"), false);
        String beast = LoadoutService.set(p, 0, RACE);
        helper.assertTrue(beast != null && beast.endsWith("not_unlocked"), "a beastfolk slotted an ability it has not: " + beast);
        helper.assertTrue(LoadoutService.get(p).get(0).isEmpty(), "a refused set changed the loadout");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theKindFollowsWhatTheRaceDeclares(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("slime"), false);
        helper.assertTrue(TensuraProvider.raceKind(p) == PowerKind.HELD, "slime declares a hold: " + TensuraProvider.raceKind(p));
        RaceAPI.getRaceFrom(p).setRace(id("harpy"), false);
        helper.assertTrue(TensuraProvider.raceKind(p) == PowerKind.INSTANT, "harpy declares only an activation: " + TensuraProvider.raceKind(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHeldRaceAbilityIsHeldWhileTheSlotKeyIsDownAndEndsOnKeyUp(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("slime"), false);
        helper.assertTrue(LoadoutService.set(p, 1, RACE) == null, "the race ability was refused for a slime");
        String down = ActionService.trigger(p, 1, -1, false);
        helper.assertTrue(down == null, "the key down was refused: " + down);
        helper.assertTrue(RaceAPI.getRaceFrom(p).hasHeldAbility(), "the race ability is not held after the key went down");
        helper.assertTrue(ActionService.held(p, 1), "the slot is not marked held");
        helper.assertTrue(WheelService.heldTensura(p, new net.ofatech.supernaturalbloodlines.core.wheel.PowerRef(net.ofatech.supernaturalbloodlines.core.wheel.PowerSource.TENSURA, RACE)),
                "the wheel's bookkeeping does not know it is held, so a logout would not end it");
        ActionService.trigger(p, 1, -1, true);
        helper.assertTrue(!RaceAPI.getRaceFrom(p).hasHeldAbility(), "the key up did not end the race ability");
        helper.assertTrue(!ActionService.held(p, 1), "the slot is still marked held");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceAbilityThatDoesNotHoldIsOneTap(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("harpy"), false);
        helper.assertTrue(LoadoutService.set(p, 0, RACE) == null, "the race ability was refused for a harpy");
        String down = ActionService.trigger(p, 0, -1, false);
        helper.assertTrue(down == null, "the key down was refused: " + down);
        helper.assertTrue(!RaceAPI.getRaceFrom(p).hasHeldAbility(), "a tap is still held: a lost key up would leave it running");
        helper.assertTrue(!ActionService.held(p, 0), "a tap marked its slot held");
        ActionService.trigger(p, 0, -1, true);
        helper.assertTrue(!RaceAPI.getRaceFrom(p).hasHeldAbility(), "the key up started something");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSlotIsFreedWhenTheRaceLosesTheAbility(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("harpy"), false);
        LoadoutService.set(p, 4, RACE);
        helper.assertTrue(!LoadoutService.prune(p), "pruned a slot whose race still has the ability");
        RaceAPI.getRaceFrom(p).setRace(id("beastfolk"), false);
        helper.assertTrue(LoadoutService.prune(p) && LoadoutService.get(p).get(4).isEmpty(), "the slot was kept after the race lost the ability: " + LoadoutService.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anEmptyKeyUpAndADeadPlayerStartNothing(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(id("slime"), false);
        LoadoutService.set(p, 1, RACE);
        helper.assertTrue(ActionService.trigger(p, 1, -1, true) == null, "a key up with nothing held answered");
        helper.assertTrue(!RaceAPI.getRaceFrom(p).hasHeldAbility(), "a key up started the ability");
        p.setHealth(0f);
        String down = ActionService.trigger(p, 1, -1, false);
        helper.assertTrue(down != null && !RaceAPI.getRaceFrom(p).hasHeldAbility(), "a dead player held the ability: " + down);
        helper.succeed();
    }
}
