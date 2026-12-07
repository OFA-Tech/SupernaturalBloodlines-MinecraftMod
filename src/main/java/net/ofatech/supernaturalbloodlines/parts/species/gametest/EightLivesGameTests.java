package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.death.FinalDeath;
import net.ofatech.supernaturalbloodlines.core.hunter.EightLives;
import net.ofatech.supernaturalbloodlines.core.hunter.MagicResist;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.EightLivesRuntime;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixBlood;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixData;
import net.ofatech.supernaturalbloodlines.parts.species.phoenix.PhoenixRegistries;

/** Eight Lives (R823 to R825): the revives and the last death, the bonus, the magic cut, the witch's poison and the final blow. Needs Vampirism only. */
@PrefixGameTestTemplate(false)
public final class EightLivesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private EightLivesGameTests() {}

    private static ServerPlayer holder(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        EightLivesRuntime.grant(p);
        return p;
    }

    private static LivingDeathEvent die(ServerPlayer p, DamageSource source) {
        LivingDeathEvent e = new LivingDeathEvent(p, source);
        p.setHealth(0.0F);
        NeoForge.EVENT_BUS.post(e);
        return e;
    }

    @SuppressWarnings("unchecked")
    private static Mob vampireMob(GameTestHelper helper, double x) {
        return helper.spawnWithNoFreeWill((EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")), new Vec3(x, 1, 2.5));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sevenDeathsAreRevivedAndTheEighthIsFinal(GameTestHelper helper) {
        ServerPlayer p = holder(helper);
        try {
            helper.assertTrue(PhoenixRegistries.lives(p) == 8, "a new holder has " + PhoenixRegistries.lives(p) + " lives");
            double baseHealth = p.getAttributeBaseValue(Attributes.MAX_HEALTH);
            for (int used = 1; used <= 7; used++) {
                LivingDeathEvent e = die(p, p.damageSources().generic());
                helper.assertTrue(e.isCanceled(), "death " + used + " was not undone");
                helper.assertTrue(PhoenixRegistries.lives(p) == 8 - used, "lives after death " + used + ": " + PhoenixRegistries.lives(p));
                helper.assertTrue(p.getHealth() == p.getMaxHealth(), "death " + used + ": health " + p.getHealth() + " of " + p.getMaxHealth());
                double attack = p.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(EightLivesRuntime.ATTACK_ID).amount();
                helper.assertTrue(Math.abs(attack - EightLives.attackBonus(used)) < 1e-9, "attack bonus after " + used + ": " + attack);
                helper.assertTrue(Math.abs(p.getMaxHealth() - (baseHealth + EightLives.healthBonus(used))) < 1e-9, "max health after " + used + ": " + p.getMaxHealth());
                helper.assertTrue(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "no short invulnerability after the burn");
            }
            LivingDeathEvent last = die(p, p.damageSources().generic());
            helper.assertTrue(!last.isCanceled(), "the eighth death was undone");
            helper.assertTrue(PhoenixRegistries.lives(p) == 0, "lives after the last: " + PhoenixRegistries.lives(p));
            helper.assertTrue(p.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(EightLivesRuntime.ATTACK_ID) == null, "the bonus outlived the lives");
        } finally {
            p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
            EightLivesRuntime.sync(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aChosenDeathAndTheKillCommandAreNotSaved(GameTestHelper helper) {
        ServerPlayer chosen = holder(helper);
        ServerPlayer killed = holder(helper);
        ServerPlayer void_ = holder(helper);
        try {
            LivingDeathEvent[] e = new LivingDeathEvent[1];
            FinalDeath.run(chosen, () -> e[0] = die(chosen, chosen.damageSources().generic()));
            helper.assertTrue(!e[0].isCanceled(), "a chosen death was saved by a life");
            helper.assertTrue(!die(killed, killed.damageSources().genericKill()).isCanceled(), "/kill was saved by a life");
            helper.assertTrue(!die(void_, void_.damageSources().fellOutOfWorld()).isCanceled(), "the void was saved by a life");
        } finally {
            for (ServerPlayer p : List.of(chosen, killed, void_)) {
                p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
                EightLivesRuntime.sync(p);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffADeathStands(GameTestHelper helper) {
        ServerPlayer p = holder(helper);
        SpeciesConfig.overrideEightLives(false);
        try {
            helper.assertTrue(!die(p, p.damageSources().generic()).isCanceled(), "a life saved a death with the switch off");
            helper.assertTrue(!MagicResist.resists(p), "a holder resists with the switch off");
        } finally {
            SpeciesConfig.overrideEightLives(null);
            p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHolderCutsOffensiveMagicByThreeQuarters(GameTestHelper helper) {
        ServerPlayer holder = holder(helper);
        ServerPlayer plain = TestPlayers.createMortal(helper);
        ServerPlayer spent = TestPlayers.createMortal(helper);
        try {
            helper.assertTrue(MagicResist.resists(holder) && !MagicResist.resists(plain) && !MagicResist.resists(spent), "who resists is wrong");
            holder.setHealth(holder.getMaxHealth());
            plain.setHealth(plain.getMaxHealth());
            float h = holder.getHealth();
            float p = plain.getHealth();
            holder.hurt(holder.damageSources().magic(), 8.0F);
            plain.hurt(plain.damageSources().magic(), 8.0F);
            float cut = h - holder.getHealth();
            float full = p - plain.getHealth();
            helper.assertTrue(Math.abs(full - 8.0F) < 0.01F, "an unprotected player lost " + full + " of 8");
            helper.assertTrue(Math.abs(cut - 2.0F) < 0.01F, "the holder lost " + cut + " of 8, not a quarter");
            float other = holder.getHealth();
            holder.invulnerableTime = 0;
            holder.hurt(holder.damageSources().generic(), 4.0F);
            helper.assertTrue(Math.abs((other - holder.getHealth()) - 4.0F) < 0.01F, "ordinary damage was cut too");
            helper.assertTrue(Math.abs(MagicResist.reduce(holder, 8.0F) - 2.0F) < 1e-5 && MagicResist.reduce(plain, 8.0F) == 8.0F, "MagicResist.reduce disagrees");
        } finally {
            holder.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchWhoTouchesTheBloodIsPoisoned(GameTestHelper helper) {
        ServerPlayer holder = holder(helper);
        ServerPlayer witch = TestPlayers.createMortal(helper);
        ServerPlayer human = TestPlayers.createMortal(helper);
        ServerPlayer plain = TestPlayers.createMortal(helper);
        BloodlineAccess.set(witch, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        try {
            helper.assertTrue(PhoenixBlood.poisonIfTainted(witch, holder), "the witch was not poisoned");
            helper.assertTrue(witch.getEffect(MobEffects.POISON).getAmplifier() == PhoenixBlood.POISON_AMPLIFIER, "not Poison II");
            helper.assertTrue(!PhoenixBlood.poisonIfTainted(human, holder), "a human was poisoned");
            helper.assertTrue(!PhoenixBlood.poisonIfTainted(witch, plain), "a witch was poisoned by someone with no lives");
        } finally {
            holder.setData(PhoenixRegistries.EIGHT_LIVES, 0);
            BloodlineAccess.set(witch, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLastDeathHurtsEveryoneMarkedAndNeverKills(GameTestHelper helper) {
        ServerPlayer holder = holder(helper);
        holder.setData(PhoenixRegistries.EIGHT_LIVES, 1);
        Mob strong = vampireMob(helper, 2.5);
        Mob weak = vampireMob(helper, 4.5);
        weak.setHealth(3.0F);
        UUID away = UUID.randomUUID();
        PhoenixData data = PhoenixData.get(holder.server);
        HunterEvents.overrideOnline(server -> List.of(holder));
        try {
            data.mark(strong.getUUID(), holder.getUUID());
            data.mark(weak.getUUID(), holder.getUUID());
            data.mark(away, holder.getUUID());
            float strongBefore = strong.getHealth();
            float strongBlow = PhoenixRules.finalDamage(strongBefore, strong.getMaxHealth());
            helper.assertTrue(!die(holder, holder.damageSources().generic()).isCanceled(), "the last death was undone");
            helper.assertTrue(strong.isAlive() && Math.abs((strongBefore - strong.getHealth()) - strongBlow) < 0.5F,
                    "the strong vampire lost " + (strongBefore - strong.getHealth()) + ", expected about " + strongBlow);
            helper.assertTrue(weak.isAlive() && weak.getHealth() >= 1.0F, "the weak vampire was killed or left with " + weak.getHealth());
            helper.assertTrue(weak.getHealth() < 3.0F, "the weak vampire took nothing");
            helper.assertTrue(data.targetsOf(holder.getUUID()).isEmpty(), "the holder's marks outlived their last death");
            helper.assertTrue(data.pendingIds().contains(away), "the blow for a target that was not here was not queued");
            helper.assertTrue(PhoenixRegistries.lives(holder) == 0, "the lives did not end");
        } finally {
            HunterEvents.overrideOnline(null);
            data.takePending(away, 0);
            data.unmarkAll(holder.getUUID());
            holder.setData(PhoenixRegistries.EIGHT_LIVES, 0);
            strong.discard();
            weak.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDeathByTheKillCommandStillSpendsTheLives(GameTestHelper helper) {
        ServerPlayer p = holder(helper);
        try {
            die(p, p.damageSources().source(DamageTypes.GENERIC_KILL));
            helper.assertTrue(PhoenixRegistries.lives(p) == 0, "/kill left the lives in place after the death stood");
        } finally {
            p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        }
        helper.succeed();
    }
}
