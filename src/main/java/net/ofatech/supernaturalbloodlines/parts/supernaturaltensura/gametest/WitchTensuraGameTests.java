package net.ofatech.supernaturalbloodlines.parts.supernaturaltensura.gametest;

import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.parts.supernaturaltensura.WitchBoost;

/** R782, R784: with Tensura a witch pays in magicule and her real magic is boosted by her mastery; both are taken back when she stops being a witch type. */
@PrefixGameTestTemplate(false)
public final class WitchTensuraGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WitchTensuraGameTests() {
    }

    private static ServerPlayer witch(GameTestHelper helper, Species species, String... skills) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of(skills)).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
        WitchCooldowns.clear(p);
        return p;
    }

    private static void clean(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        WitchCooldowns.clear(p);
        WitchBoost.sync(p);
    }

    private static double cost(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(TensuraAttributes.MAGIC_COST_MULTIPLIER);
        return a == null ? Double.NaN : a.getValue();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTensuraMagiculePaysAndManaIsNotTouched(GameTestHelper helper) {
        ServerPlayer p = witch(helper, Species.WITCH, "S-SPL-3");
        try {
            EnergyHelper.setMaxMagicule(p, 99_999);
            IExistence e = TensuraStorages.getExistenceFrom(p);
            e.setMagicule(5_000);
            double multiplier = cost(p);
            helper.assertTrue(WitchCasting.cast(p, SpellCatalogue.byKey("scutum"), null) == null, "the cast was refused");
            double spent = 5_000 - e.getMagicule();
            double expected = 15 * 10 * multiplier;
            helper.assertTrue(Math.abs(spent - expected) < 0.01, "magicule spent " + spent + ", expected " + expected + " (multiplier " + multiplier + ")");
            helper.assertTrue(WitchMagicService.get(p).mana() == 100, "mana was touched as well: " + WitchMagicService.get(p).mana());
            WitchCooldowns.clear(p);
            e.setMagicule(10);
            helper.assertTrue(WitchCasting.cast(p, SpellCatalogue.byKey("scutum"), null) != null, "a cast with too little magicule went through");
            helper.assertTrue(e.getMagicule() == 10 && WitchMagicService.get(p).mana() == 100, "the refusal cost something");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSiphonerStillPaysWithTheSiphonMeterUnderTensura(GameTestHelper helper) {
        ServerPlayer p = witch(helper, Species.SIPHONER, "S-SPL-3");
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().siphonedPower(100).build());
        try {
            EnergyHelper.setMaxMagicule(p, 99_999);
            IExistence e = TensuraStorages.getExistenceFrom(p);
            e.setMagicule(5_000);
            helper.assertTrue(WitchCasting.cast(p, SpellCatalogue.byKey("scutum"), null) == null, "the cast was refused");
            helper.assertTrue(e.getMagicule() == 5_000 && BloodlineAccess.get(p).siphonedPower() == 25, "magicule " + e.getMagicule() + ", siphon " + BloodlineAccess.get(p).siphonedPower());
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBoostIsOnForAWitchRisesWithTierAndComesOff(GameTestHelper helper) {
        ServerPlayer p = witch(helper, Species.WITCH);
        try {
            WitchBoost.sync(p);
            helper.assertTrue(Math.abs(cost(p) - 0.90) < 1e-6, "cost multiplier " + cost(p) + ", expected 0.90");
            helper.assertTrue(p.getAttributeValue(TensuraAttributes.CHANT_SPEED) > 1.09 && p.getAttributeValue(TensuraAttributes.FLAME_BOOST) > 1.04, "chant or flame boost missing");
            p.setData(ModAttachments.WITCH_MAGIC, new WitchMagic(100, true, Map.of("incendia", 150)));
            WitchBoost.sync(p);
            helper.assertTrue(Math.abs(cost(p) - 0.75) < 1e-6, "a Saint's multiplier is " + cost(p));
            helper.assertTrue(p.getAttributeValue(TensuraAttributes.CHANT_SPEED) > 1.39, "a Saint's chant speed is " + p.getAttributeValue(TensuraAttributes.CHANT_SPEED));
            BloodlineAccess.set(p, BloodlineState.NONE);
            helper.assertTrue(Math.abs(cost(p) - 1.0) < 1e-6 && Math.abs(p.getAttributeValue(TensuraAttributes.FLAME_BOOST) - 1.0) < 1e-6, "becoming human left the boost: " + cost(p));
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBoostSwitchTakesItAway(GameTestHelper helper) {
        ServerPlayer p = witch(helper, Species.TRIBRID);
        try {
            WitchBoost.sync(p);
            helper.assertTrue(cost(p) < 0.95, "a tribrid has no boost: " + cost(p));
            SupernaturalConfig.overrideWitch("witch_tensura_boost", false);
            WitchBoost.sync(p);
            helper.assertTrue(Math.abs(cost(p) - 1.0) < 1e-6, "the switch left the boost: " + cost(p));
        } finally {
            SupernaturalConfig.overrideWitch("witch_tensura_boost", null);
            clean(p);
        }
        helper.succeed();
    }
}
