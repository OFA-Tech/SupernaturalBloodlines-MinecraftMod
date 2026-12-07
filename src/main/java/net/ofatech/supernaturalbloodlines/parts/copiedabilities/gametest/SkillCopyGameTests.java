package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.CopyRules.Copy;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedConfig;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.SkillCopy;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.SkillCopy.Route;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * Analysing or eating a creature may teach one resistance or common skill: the gate, the types, one roll per type and route, the price and the cap.
 * Tensura gives every creature a set of skills of its own, so a test never counts on a creature being empty: it adds the skills it cares about and compares
 * what the player held before and after.
 */
@PrefixGameTestTemplate(false)
public final class SkillCopyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private SkillCopyGameTests() {
    }

    private static ManasSkill skillOf(GameTestHelper helper, Skill.SkillType type) {
        for (ManasSkill s : SkillAPI.getSkillRegistry()) {
            if (s instanceof Skill skill && skill.getType() == type && s.getRegistryName().getNamespace().equals("tensura")) {
                return s;
            }
        }
        helper.fail("Tensura has no skill of type " + type);
        throw new IllegalStateException();
    }

    private static Cow cowWith(GameTestHelper helper, ServerPlayer near, ManasSkill... skills) {
        Cow z = EntityType.COW.create(helper.getLevel());
        z.setNoAi(true);
        z.setPos(near.position().add(2, 0, 0));
        helper.getLevel().addFreshEntity(z);
        for (ManasSkill s : skills) {
            ManasSkillInstance instance = s.createDefaultInstance();
            instance.getOrCreateTag().putBoolean("NoMagiculeCost", true);
            SkillAPI.getSkillsFrom(z).learnSkill(instance);
            helper.assertTrue(SkillAPI.getSkillsFrom(z).getSkill(s.getRegistryName()).isPresent(), "the creature did not take " + s.getRegistryName());
        }
        return z;
    }

    /** A player who owns Predator, has an analysis skill on and plenty of magicules. */
    private static ServerPlayer analyst(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        CopiedKit.own(helper, p, "tensura:predator");
        p.getAttribute(TensuraAttributes.ANALYSIS_LEVEL).setBaseValue(1);
        p.getAttribute(TensuraAttributes.ANALYSIS_DISTANCE).setBaseValue(20);
        CopiedKit.magicule(p, 1_000_000);
        return p;
    }

    private static Set<ResourceLocation> held(ServerPlayer p) {
        Set<ResourceLocation> out = new HashSet<>();
        SkillAPI.getSkillsFrom(p).getLearnedSkills().forEach(i -> out.add(i.getSkill().getRegistryName()));
        return out;
    }

    private static Set<ResourceLocation> ids(java.util.List<ManasSkill> skills) {
        Set<ResourceLocation> out = new HashSet<>();
        skills.forEach(s -> out.add(s.getRegistryName()));
        return out;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void resistanceAndCommonAreCandidatesAndTheRestAreNot(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        ManasSkill intrinsic = skillOf(helper, Skill.SkillType.INTRINSIC);
        ManasSkill unique = skillOf(helper, Skill.SkillType.UNIQUE);
        ManasSkill extra = skillOf(helper, Skill.SkillType.EXTRA);
        Cow z = cowWith(helper, p, intrinsic, unique, extra);
        var plain = SkillCopy.candidates(p, z);
        for (ManasSkill s : plain) {
            var type = ((Skill) s).getType();
            helper.assertTrue(type == Skill.SkillType.RESISTANCE || type == Skill.SkillType.COMMON, s.getRegistryName() + " is a " + type + " candidate");
        }
        Set<ResourceLocation> names = ids(plain);
        helper.assertTrue(!names.contains(intrinsic.getRegistryName()) && !names.contains(unique.getRegistryName()) && !names.contains(extra.getRegistryName()), "a racial, unique or extra skill is a candidate by default");
        try {
            CopiedConfig.override("copy_allow_extra", true);
            CopiedConfig.override("copy_allow_unique", true);
            Set<ResourceLocation> all = ids(SkillCopy.candidates(p, z));
            helper.assertTrue(all.contains(unique.getRegistryName()) && all.contains(extra.getRegistryName()) && !all.contains(intrinsic.getRegistryName()),
                    "with the switches on the candidates are " + all);
            helper.assertTrue(all.containsAll(names), "a switch took a default candidate away");
        } finally {
            CopiedConfig.override("copy_allow_extra", null);
            CopiedConfig.override("copy_allow_unique", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBossIsNeverACopySource(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        ManasSkill common = skillOf(helper, Skill.SkillType.COMMON);
        net.minecraft.world.entity.boss.wither.WitherBoss boss = EntityType.WITHER.create(helper.getLevel());
        boss.setNoAi(true);
        boss.setPos(p.position().add(2, 0, 0));
        helper.getLevel().addFreshEntity(boss);
        SkillAPI.getSkillsFrom(boss).learnSkill(common.createDefaultInstance());
        Set<ResourceLocation> before = held(p);
        helper.assertTrue(SkillCopy.attempt(p, boss, Route.ANALYSED, 0.0) != Copy.OK, "a boss taught a skill");
        helper.assertTrue(held(p).equals(before), "the player gained " + held(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSkillThePlayerOwnsIsNotACandidate(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        ManasSkill common = skillOf(helper, Skill.SkillType.COMMON);
        Cow z = cowWith(helper, p, common);
        helper.assertTrue(ids(SkillCopy.candidates(p, z)).contains(common.getRegistryName()), "the skill is not a candidate before the player has it");
        helper.assertTrue(SkillOwners.grant(p, common), "the player could not be given the skill");
        helper.assertTrue(!ids(SkillCopy.candidates(p, z)).contains(common.getRegistryName()), "a skill the player owns is a candidate");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void successLearnsOneCandidateChargesTheCostAndCountsIt(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        Set<ResourceLocation> candidates = ids(SkillCopy.candidates(p, z));
        Set<ResourceLocation> before = held(p);
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.OK, "the roll did not copy");
        Set<ResourceLocation> gained = new HashSet<>(held(p));
        gained.removeAll(before);
        helper.assertTrue(gained.size() == 1 && candidates.containsAll(gained), "the player gained " + gained + " from " + candidates);
        helper.assertTrue(!SkillOwners.isGranted(p, gained.iterator().next()), "the copied skill carries our granted mark, so one of our sources could forget it");
        helper.assertTrue(CopiedKit.magicule(p) == 1_000_000 - 5000, "the price is not 5000: " + CopiedKit.magicule(p));
        helper.assertTrue(p.getData(CopiedSaved.STATE).copied() == 1, "the copy was not counted");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oneRollPerTypeAndRoute(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.99) == Copy.FAILED, "a roll over the chance did not fail");
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.TRIED, "a second roll for the same type and route was made");
        helper.assertTrue(SkillCopy.attempt(p, z, Route.EATEN, 0.0) == Copy.OK, "the eaten route does not have its own roll");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shortOfMagiculesChargesNothingAndKeepsTheRoll(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        CopiedKit.magicule(p, 4999);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        Set<ResourceLocation> before = held(p);
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.NO_MAGICULE, "a short purse copied");
        helper.assertTrue(CopiedKit.magicule(p) == 4999 && held(p).equals(before) && p.getData(CopiedSaved.STATE).tried().isEmpty() && p.getData(CopiedSaved.STATE).copied() == 0,
                "a refusal for money changed something");
        CopiedKit.magicule(p, 5000);
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.OK, "the roll was used up by the refusal");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCapStopsTheNext(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        try {
            CopiedConfig.override("copy_max", 1);
            Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
            helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.OK, "the first copy failed");
            helper.assertTrue(SkillCopy.attempt(p, z, Route.EATEN, 0.0) == Copy.CAP, "the cap did not stop the second copy");
        } finally {
            CopiedConfig.override("copy_max", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void needsPredatorOrGluttonyAndAnAnalysisSkillOn(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        p.getAttribute(TensuraAttributes.ANALYSIS_LEVEL).setBaseValue(0);
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.NO_GATE, "no analysis on still copied");
        p.getAttribute(TensuraAttributes.ANALYSIS_LEVEL).setBaseValue(1);
        p.getAttribute(TensuraAttributes.ANALYSIS_DISTANCE).setBaseValue(1);
        helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.NO_GATE, "a creature out of the analysis range was copied from");
        ServerPlayer plain = TestPlayers.create(helper);
        plain.getAttribute(TensuraAttributes.ANALYSIS_LEVEL).setBaseValue(1);
        plain.getAttribute(TensuraAttributes.ANALYSIS_DISTANCE).setBaseValue(20);
        CopiedKit.magicule(plain, 1_000_000);
        helper.assertTrue(SkillCopy.attempt(plain, z, Route.ANALYSED, 0.0) == Copy.NO_GATE, "a player with no Predator or Gluttony copied");
        helper.assertTrue(SkillCopy.attempt(p, plain, Route.ANALYSED, 0.0) == Copy.NO_GATE, "a skill was copied from another player");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theEatenRouteFiresOnADevouredDeath(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        Set<ResourceLocation> before = held(p);
        try {
            CopiedConfig.override("copy_chance", 1.0);
            DamageSource devoured = new DamageSource(helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(TensuraDamageTypes.DEVOURED), p);
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(z, devoured));
            helper.assertTrue(held(p).size() == before.size() + 1, "eating the creature did not teach a skill");
            helper.assertTrue(p.getData(CopiedSaved.STATE).tried().contains("minecraft:cow|eaten"), "the eaten roll was not recorded: " + p.getData(CopiedSaved.STATE).tried());
        } finally {
            CopiedConfig.override("copy_chance", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void settingOffRollsNothing(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Cow z = cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON));
        Set<ResourceLocation> before = held(p);
        try {
            CopiedConfig.override("copy_enabled", false);
            helper.assertTrue(SkillCopy.attempt(p, z, Route.ANALYSED, 0.0) == Copy.OFF, "the setting off still rolled");
        } finally {
            CopiedConfig.override("copy_enabled", null);
        }
        helper.assertTrue(held(p).equals(before) && p.getData(CopiedSaved.STATE).tried().isEmpty(), "the setting off changed something");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCopiedSkillStaysWhenTheSettingGoesOff(GameTestHelper helper) {
        ServerPlayer p = analyst(helper);
        Set<ResourceLocation> before = held(p);
        SkillCopy.attempt(p, cowWith(helper, p, skillOf(helper, Skill.SkillType.COMMON)), Route.ANALYSED, 0.0);
        int after = held(p).size();
        helper.assertTrue(after == before.size() + 1, "nothing was copied to begin with");
        try {
            CopiedConfig.override("enabled", false);
            helper.assertTrue(held(p).size() == after, "a learned skill went with the setting");
        } finally {
            CopiedConfig.override("enabled", null);
        }
        helper.succeed();
    }
}
