package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedActions;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedConfig;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** The one rule path of every ability: a refusal costs nothing and starts nothing, a use takes the scaled cost and starts the scaled cooldown. */
@PrefixGameTestTemplate(false)
public final class ActionRulesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String PREFIX = CopiedActions.REFUSED;

    private ActionRulesGameTests() {
    }

    private static boolean untouched(ServerPlayer p, double magicule) {
        return CopiedKit.magicule(p) == magicule && p.getData(CopiedSaved.STATE).readyAt().isEmpty();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void refusalsCostNothing(GameTestHelper helper) {
        ServerPlayer none = CopiedKit.mimic(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(none, 1000);
        helper.assertTrue(CopiedActions.use(none, "leap", null).equals(java.util.Optional.of(PREFIX + "no_form")), "no form: " + CopiedActions.use(none, "leap", null));
        helper.assertTrue(untouched(none, 1000), "a refusal for no form changed something");

        ServerPlayer poor = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(poor, 10);
        helper.assertTrue(CopiedActions.use(poor, "leap", null).equals(java.util.Optional.of(PREFIX + "no_magicule")), "a short purse: " + CopiedActions.use(poor, "leap", null));
        helper.assertTrue(untouched(poor, 10), "a refusal for no magicule changed something");

        ServerPlayer blind = CopiedKit.holding(helper, false, "minecraft:spider");
        CopiedKit.magicule(blind, 1000);
        helper.assertTrue(CopiedActions.use(blind, "web_shot", null).equals(java.util.Optional.of(PREFIX + "no_target")), "no target: " + CopiedActions.use(blind, "web_shot", null));
        helper.assertTrue(untouched(blind, 1000), "a refusal for no target changed something");

        ServerPlayer wrong = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(wrong, 1000);
        helper.assertTrue(CopiedActions.use(wrong, "blink", null).equals(java.util.Optional.of(PREFIX + "no_form")), "a kind the form does not list");
        helper.assertTrue(untouched(wrong, 1000), "a refusal for a kind not listed changed something");

        try {
            CopiedConfig.override("abilities", false);
            ServerPlayer off = CopiedKit.holding(helper, false, "minecraft:rabbit");
            CopiedKit.magicule(off, 1000);
            helper.assertTrue(CopiedActions.use(off, "leap", null).equals(java.util.Optional.of(PREFIX + "off")), "abilities off: " + CopiedActions.use(off, "leap", null));
        } finally {
            CopiedConfig.override("abilities", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void useTakesTheScaledCostAndStartsTheScaledCooldown(GameTestHelper helper) {
        AtomicInteger told = new AtomicInteger(-1);
        ExtraActions.CooldownListener listener = (who, id, ticks) -> {
            if (id.equals(CopiedActions.idOf("leap"))) {
                told.set(ticks);
            }
        };
        ExtraActions.onCooldown(listener);
        try {
            CopiedConfig.override("cost_factor", 2.0);
            CopiedConfig.override("cooldown_factor", 0.5);
            ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:rabbit");
            CopiedKit.magicule(p, 1000);
            helper.assertTrue(CopiedActions.use(p, "leap", null).isEmpty(), "the use was refused");
            helper.assertTrue(CopiedKit.magicule(p) == 1000 - 120, "the cost is not 60 x 2: " + CopiedKit.magicule(p));
            long ready = p.getData(CopiedSaved.STATE).readyAt().get("leap");
            helper.assertTrue(ready == p.level().getGameTime() + 20, "the cooldown is not 40 x 0.5: " + (ready - p.level().getGameTime()));
            helper.assertTrue(told.get() == 20, "the slot was told " + told.get());
            helper.assertTrue(ExtraActions.get(CopiedActions.idOf("leap")).orElseThrow().cooldownLeft(p) == 20, "cooldownLeft is not 20");
        } finally {
            ExtraActions.removeCooldownListener(listener);
            CopiedConfig.override("cost_factor", null);
            CopiedConfig.override("cooldown_factor", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cooldownEndsToTheTick(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:rabbit");
        CopiedKit.magicule(p, 1000);
        long now = p.level().getGameTime();
        p.setData(CopiedSaved.STATE, p.getData(CopiedSaved.STATE).withReady("leap", now + 1));
        helper.assertTrue(CopiedActions.use(p, "leap", null).equals(java.util.Optional.of(PREFIX + "cooldown")), "one tick before the deadline is not still cooling down");
        p.setData(CopiedSaved.STATE, p.getData(CopiedSaved.STATE).withReady("leap", now));
        helper.assertTrue(CopiedActions.use(p, "leap", null).isEmpty(), "at the deadline it is still cooling down");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void rateGateStopsAFlood(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:bee");
        CopiedKit.magicule(p, 100000);
        Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 1, 3);
        z.setPos(p.position().add(p.getLookAngle().scale(2)));
        helper.assertTrue(CopiedActions.use(p, "flap", null).isEmpty(), "the first ability was refused");
        double after = CopiedKit.magicule(p);
        helper.assertTrue(CopiedActions.use(p, "venom_sting", z).equals(java.util.Optional.of(PREFIX + "rate")), "a second kind in the same tick: " + CopiedActions.use(p, "venom_sting", z));
        helper.assertTrue(CopiedKit.magicule(p) == after && !p.getData(CopiedSaved.STATE).readyAt().containsKey("venom_sting"), "the flood refusal cost something");
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(CopiedActions.use(p, "venom_sting", z).isEmpty(), "six ticks later the gap is still shut: " + CopiedActions.use(p, "venom_sting", z));
            helper.succeed();
        });
    }
}
