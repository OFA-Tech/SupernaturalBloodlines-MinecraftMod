package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerRef;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerSource;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedActions;
import net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelCatalogue;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelService;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** The abilities ride the existing HUD: the wheel lists them, the loadout offers and frees their slot, a slot press or a wheel press runs them. */
@PrefixGameTestTemplate(false)
public final class ActionWheelGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ActionWheelGameTests() {
    }

    private static boolean onWheel(ServerPlayer p, ResourceLocation id) {
        return WheelCatalogue.build(p).stream().anyMatch(e -> e.ref().id().equals(id));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAvailableAbilityIsOnTheWheelAndTheEndOfTheFormHidesIt(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:bat");
        ResourceLocation flap = CopiedActions.idOf("flap");
        helper.assertTrue(onWheel(p, flap), "the flap is not on the wheel");
        helper.assertTrue(!onWheel(p, CopiedActions.idOf("leap")), "a kind the form does not list is on the wheel");
        MimicService.release(p);
        helper.assertTrue(!onWheel(p, flap), "the flap stayed on the wheel after the form ended");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLoadoutOffersItInAFreeSlotAndFreesItWhenTheFormEnds(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:bat");
        ResourceLocation flap = CopiedActions.idOf("flap");
        LoadoutService.offerDefaults(p);
        helper.assertTrue(LoadoutService.get(p).slotOf(flap) >= 0, "the flap was not put in a slot: " + LoadoutService.get(p));
        MimicService.release(p);
        LoadoutService.prune(p);
        helper.assertTrue(LoadoutService.get(p).slotOf(flap) < 0, "the flap kept its slot after the form ended: " + LoadoutService.get(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSlotPressRunsIt(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(p, 1000);
        helper.assertTrue(LoadoutService.set(p, 2, CopiedActions.idOf("leap")) == null, "the slot would not take the ability");
        helper.assertTrue(ActionService.trigger(p, 2, -1, false) == null, "the press was refused");
        helper.assertTrue(CopiedKit.magicule(p) == 940, "the press did not cost 60: " + CopiedKit.magicule(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWheelPressRunsItAndARefusalComesBack(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(p, 1000);
        PowerRef ref = new PowerRef(PowerSource.BLOODLINE, CopiedActions.idOf("leap"));
        helper.assertTrue(WheelService.use(p, ref, 0, -1, false) == null, "the wheel press was refused");
        helper.assertTrue(CopiedKit.magicule(p) == 940, "the wheel press did not cost 60");
        helper.assertTrue(WheelService.use(p, ref, 0, -1, false) != null, "a second wheel press inside the cooldown was not refused");
        helper.assertTrue(CopiedKit.magicule(p) == 940, "the refused wheel press cost something");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerPutOutOfActionCannotUseOne(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(p, 1000);
        java.util.function.Predicate<ServerPlayer> down = who -> who == p;
        ExtraActions.addBlocker(down);
        try {
            helper.assertTrue(ActionService.triggerById(p, CopiedActions.idOf("leap"), -1, false) != null, "a downed player used an ability");
            helper.assertTrue(CopiedKit.magicule(p) == 1000, "a refused press cost something");
        } finally {
            ExtraActions.removeBlocker(down);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aimedKindsAreMarkedAimedAndTheOthersAreNot(GameTestHelper helper) {
        for (String kind : new String[] {"web_shot", "venom_sting", "acid_touch"}) {
            helper.assertTrue(ExtraActions.get(CopiedActions.idOf(kind)).orElseThrow().aimed(), kind + " is not aimed");
        }
        for (String kind : new String[] {"fire_bolt", "spit", "coercion", "flap", "leap", "blink", "flame_aura"}) {
            helper.assertTrue(!ExtraActions.get(CopiedActions.idOf(kind)).orElseThrow().aimed(), kind + " is aimed");
        }
        helper.succeed();
    }
}
