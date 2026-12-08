package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import net.favouriteless.enchanted.api.altar.SimplePowerPosHolder;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Config;
import net.ofatech.supernaturalbloodlines.core.moon.LunarMood;
import net.ofatech.supernaturalbloodlines.core.moon.LunarMoods;
import net.ofatech.supernaturalbloodlines.core.moon.LunarSource;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.witch.RiteCost;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport;
import net.ofatech.supernaturalbloodlines.shared.moon.Celestial;

/**
 * R877: the big rites cost 25% less altar power on a night of power (our full moon, our eclipse, an Enhanced Celestials blood, blue or harvest moon), and the rest do not.
 * The lunar mood is a stand-in source here, so this runs without Enhanced Celestials; the full moon is the world's own clock.
 */
@PrefixGameTestTemplate(false)
public final class CelestialPowerGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final int NIGHT = 13000;
    private static final int DAY = 1000;

    private CelestialPowerGameTests() {
    }

    private static LunarSource always(LunarMood mood) {
        return new LunarSource() {
            @Override
            public LunarMood now(Level level) {
                return mood;
            }

            @Override
            public List<Upcoming> ahead(Level level, int days) {
                return List.of();
            }
        };
    }

    private static int altarCost(GameTestHelper helper, ServerPlayer p, RiteType type) {
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        int cost = RiteCost.begin(helper.getLevel(), p.getUUID(), pos, new SimplePowerPosHolder(pos), 100, true, type);
        RiteCost.discard();
        return cost;
    }

    private static void withMood(LunarMood mood, Runnable body) {
        LunarMoods.use(always(mood), () -> LunarMoods.Tuning.OFF);
        try {
            body.run();
        } finally {
            LunarMoods.use(LunarSource.NONE, null);
        }
    }

    private static void at(ServerLevel level, long dayTime, Runnable body) {
        long saved = level.getDayTime();
        level.setDayTime(dayTime);
        try {
            body.run();
        } finally {
            level.setDayTime(saved);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNightOfPowerCutsABigRiteByAQuarterAndLeavesTheOthersAlone(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RiteTestSupport.place(helper, p);
        RiteType big = RiteTestSupport.type(helper, "immortality");
        ServerLevel level = helper.getLevel();
        try {
            if (big == null) {
                helper.succeed(); // the Rite of Immortality is not loaded in this set (a part is off): nothing to discount
                return;
            }
            LunarMoods.use(LunarSource.NONE, null);
            at(level, 6000 + 24000L * 3, () -> helper.assertTrue(altarCost(helper, p, big) == 100 && altarCost(helper, p, null) == 100, "control: an ordinary daytime cost " + altarCost(helper, p, big)));
            at(level, NIGHT + 24000L * 3, () -> helper.assertTrue(altarCost(helper, p, big) == 100, "a quarter-moon night cut a big rite: " + altarCost(helper, p, big)));
            at(level, NIGHT, () -> {
                helper.assertTrue(Celestial.running(level), "our own full moon night is not a night of power");
                helper.assertTrue(altarCost(helper, p, big) == 75, "the full moon night cost " + altarCost(helper, p, big) + " for a big rite, not 75");
                helper.assertTrue(altarCost(helper, p, null) == 100, "a cost that is not a big rite's was cut: " + altarCost(helper, p, null));
            });
            at(level, DAY, () -> helper.assertTrue(altarCost(helper, p, big) == 100, "the day of the full moon cut a big rite"));
            for (String kind : new String[] {"blood_moon", "blue_moon", "harvest_moon"}) {
                withMood(LunarMood.ofEvent(LunarMood.EC_DEFAULT_NAMESPACE, kind), () -> at(level, NIGHT + 24000L * 3, () -> {
                    helper.assertTrue(altarCost(helper, p, big) == 75, "a " + kind + " cost " + altarCost(helper, p, big) + " for a big rite, not 75");
                    helper.assertTrue(altarCost(helper, p, null) == 100, "a " + kind + " cut an ordinary cost: " + altarCost(helper, p, null));
                }));
            }
            withMood(LunarMood.ofEvent(LunarMood.EC_DEFAULT_NAMESPACE, "super_moon"), () -> at(level, NIGHT + 24000L * 3, () ->
                    helper.assertTrue(altarCost(helper, p, big) == 100, "a super moon that is no full moon cut a big rite")));
            withMood(LunarMood.ofEvent(LunarMood.ECLIPSE_NAMESPACE, LunarMood.ECLIPSE_PATH), () -> at(level, NIGHT + 24000L * 3, () ->
                    helper.assertTrue(altarCost(helper, p, big) == 75, "our eclipse mirrored in Enhanced Celestials cost " + altarCost(helper, p, big))));
        } finally {
            LunarMoods.use(LunarSource.NONE, null);
            Config.overrideCelestial(null, null);
            RiteTestSupport.remove(helper, p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theDiscountIsASettingAndZeroTurnsItOff(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RiteTestSupport.place(helper, p);
        RiteType big = RiteTestSupport.type(helper, "immortality");
        ServerLevel level = helper.getLevel();
        try {
            if (big == null) {
                helper.succeed();
                return;
            }
            at(level, NIGHT, () -> {
                Config.overrideCelestial(0.5, null);
                helper.assertTrue(altarCost(helper, p, big) == 50, "a discount of 0.5 cost " + altarCost(helper, p, big));
                Config.overrideCelestial(0.0, null);
                helper.assertTrue(altarCost(helper, p, big) == 100, "a discount of 0 cost " + altarCost(helper, p, big));
            });
        } finally {
            Config.overrideCelestial(null, null);
            RiteTestSupport.remove(helper, p);
        }
        helper.assertTrue(Config.celestialRiteDiscount() == Config.DEFAULT_CELESTIAL_RITE_DISCOUNT && Config.celestialManaFactor() == Config.DEFAULT_CELESTIAL_MANA_FACTOR,
                "the defaults are " + Config.celestialRiteDiscount() + " and " + Config.celestialManaFactor());
        helper.succeed();
    }
}
