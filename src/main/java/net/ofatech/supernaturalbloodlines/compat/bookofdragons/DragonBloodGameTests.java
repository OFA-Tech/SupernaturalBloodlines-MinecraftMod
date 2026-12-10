package net.ofatech.supernaturalbloodlines.compat.bookofdragons;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/** Dragon Blood's drink (owner 2026-12-09): fire resistance and Resistance for anyone, burning bites only for a vampire kind. Needs no Book of Dragons class. */
@PrefixGameTestTemplate(false)
public final class DragonBloodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private DragonBloodGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anyoneWhoDrinksResistsFireButOnlyAVampireKindBitesWithFire(GameTestHelper helper) {
        ServerPlayer human = TestPlayers.create(helper);
        DragonBlood.drink(human);
        helper.assertTrue(human.hasEffect(MobEffects.FIRE_RESISTANCE) && human.hasEffect(MobEffects.DAMAGE_RESISTANCE), "a human got no fire resistance or Resistance");
        helper.assertFalse(DragonBlood.fireBite(human), "a human's bites burn");
        ServerPlayer hybrid = TestPlayers.create(helper);
        BloodlineAccess.set(hybrid, BloodlineState.NONE.toBuilder().species(Species.HYBRID).build());
        DragonBlood.drink(hybrid);
        helper.assertTrue(DragonBlood.fireBite(hybrid), "a hybrid's bites do not burn after Dragon Blood");
        helper.succeed();
    }
}
