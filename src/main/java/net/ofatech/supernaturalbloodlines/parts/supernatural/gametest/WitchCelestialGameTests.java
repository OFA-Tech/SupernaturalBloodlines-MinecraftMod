package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Config;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.moon.LunarMood;
import net.ofatech.supernaturalbloodlines.core.moon.LunarMoods;
import net.ofatech.supernaturalbloodlines.core.moon.LunarSource;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;

/** R877: on a night of power witch mana refills twice as fast (the family's own refill on top), and a human has no pool to refill. Needs Enchanted. */
@PrefixGameTestTemplate(false)
public final class WitchCelestialGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final int NIGHT = 13000;

    private WitchCelestialGameTests() {
    }

    private static void withMood(LunarMood mood, Runnable body) {
        LunarMoods.use(new LunarSource() {
            @Override
            public LunarMood now(Level level) {
                return mood;
            }

            @Override
            public List<Upcoming> ahead(Level level, int days) {
                return List.of();
            }
        }, () -> LunarMoods.Tuning.OFF);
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

    private static double refill(ServerPlayer p) {
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(10));
        WitchMagicService.tick(p);
        return WitchMagicService.get(p).mana() - 10;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void witchManaRefillsTwiceAsFastOnANightOfPowerAndTheFamilyStacksOnIt(GameTestHelper helper) {
        ServerPlayer plain = TestPlayers.create(helper);
        ServerPlayer bennett = TestPlayers.create(helper);
        ServerLevel level = helper.getLevel();
        try {
            BloodlineAccess.set(plain, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
            BloodlineAccess.set(bennett, BloodlineState.NONE.toBuilder().species(Species.WITCH).magic(new MagicGenes(false, false, false, true).withLine(Genes.FAMILY_BENNETT, java.util.Set.of())).build());
            at(level, 6000 + 24000L * 3, () -> helper.assertTrue(Math.abs(refill(plain) - 2) < 1e-6, "control: an ordinary day's refill is " + refill(plain)));
            at(level, NIGHT + 24000L * 3, () -> helper.assertTrue(Math.abs(refill(plain) - 2) < 1e-6, "an ordinary night's refill is " + refill(plain)));
            at(level, NIGHT, () -> {
                helper.assertTrue(Math.abs(refill(plain) - 4) < 1e-6, "the full moon night's refill is " + refill(plain) + ", not 2 x 2");
                helper.assertTrue(Math.abs(refill(bennett) - 6) < 1e-6, "Bennett's refill on that night is " + refill(bennett) + ", not 2 x 1.5 x 2");
            });
            withMood(LunarMood.ofEvent(LunarMood.EC_DEFAULT_NAMESPACE, "blood_moon"), () -> at(level, NIGHT + 24000L * 3,
                    () -> helper.assertTrue(Math.abs(refill(plain) - 4) < 1e-6, "a blood moon's refill is " + refill(plain))));
            Config.overrideCelestial(null, 1.0);
            at(level, NIGHT, () -> helper.assertTrue(Math.abs(refill(plain) - 2) < 1e-6, "a factor of 1 still sped the refill: " + refill(plain)));
            Config.overrideCelestial(null, 3.0);
            at(level, NIGHT, () -> helper.assertTrue(Math.abs(refill(plain) - 6) < 1e-6, "a factor of 3 gave " + refill(plain)));
        } finally {
            Config.overrideCelestial(null, null);
            LunarMoods.use(LunarSource.NONE, null);
            for (ServerPlayer p : new ServerPlayer[] {plain, bennett}) {
                BloodlineAccess.set(p, BloodlineState.NONE);
                p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
            }
        }
        helper.succeed();
    }
}
