package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles;
import net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfVillager;
import net.ofatech.supernaturalbloodlines.parts.species.pack.WerewolfVillagerTurning;

/**
 * Owner 2026-12-10: vampire and werewolf creatures have blood of their own; a human-form werewolf's or hybrid's bite gives a vampire creature the venom; an
 * Augustine lives on vampire blood; a werewolf's blood is vervain; Vampirism's pure blood drinks like its vampire blood; an Alpha's bite turns a villager.
 * Needs the species part, Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class MobBloodKindsGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MobBloodKindsGameTests() {
    }

    private static LivingEntity spawn(GameTestHelper helper, String id) {
        Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)).create(helper.getLevel());
        mob.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 1.5));
        mob.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static int store(LivingEntity e) {
        return e.getData(ModAttachments.MOB_BLOOD.get()).blood();
    }

    private static boolean venomed(LivingEntity e) {
        return e.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(NS + ":hybrid_venom")).orElseThrow());
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vampireAndWerewolfCreaturesHaveBlood(GameTestHelper helper) {
        LivingEntity vampire = spawn(helper, "vampirism:vampire");
        LivingEntity wolf = spawn(helper, "werewolves:werewolf_beast");
        helper.assertTrue(store(vampire) > 0 && store(wolf) > 0, "blood: vampire " + store(vampire) + ", werewolf " + store(wolf));
        vampire.discard();
        wolf.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridDrinksAVampireCreatureAndGivesItTheVenom(GameTestHelper helper) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, Species.HYBRID, 0);
        LivingEntity vampire = spawn(helper, "vampirism:vampire");
        int before = store(vampire);
        BiteService.Result r = BiteService.press(p, vampire.getId());
        helper.assertTrue(r.ok(), "refused: " + r.refusal());
        helper.assertTrue(store(vampire) < before && BloodlineAccess.get(p).thirst() > 0, "no blood taken: " + store(vampire) + ", thirst " + BloodlineAccess.get(p).thirst());
        helper.assertTrue(venomed(vampire), "the vampire creature has no venom");
        BiteService.release(p);
        vampire.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfInHumanFormGivesAVampireCreatureTheVenom(GameTestHelper helper) {
        ServerPlayer p = BiteWerewolfGameTests.wolf(helper);
        LivingEntity vampire = spawn(helper, "vampirism:vampire");
        int before = store(vampire);
        BiteService.Result r = BiteService.press(p, vampire.getId());
        helper.assertTrue(r.ok(), "refused: " + r.refusal());
        helper.assertTrue(venomed(vampire), "the vampire creature has no venom");
        helper.assertTrue(store(vampire) == before, "a werewolf drank blood");
        vampire.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAugustineLivesOnAVampireCreaturesBlood(GameTestHelper helper) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.AUGUSTINE).build());
        VampirismAPI.vampirePlayer(p).useBlood(15, true);
        int mine = VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
        LivingEntity vampire = spawn(helper, "vampirism:vampire");
        int before = store(vampire);
        BiteService.Result r = BiteService.press(p, vampire.getId());
        helper.assertTrue(r.ok(), "refused: " + r.refusal());
        int gained = VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel() - mine;
        int taken = before - store(vampire);
        helper.assertTrue(taken > 0 && gained > taken, "an Augustine took " + taken + " and got " + gained + " (the diet triples it)");
        BiteService.release(p);
        vampire.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    /** Owner 2026-12-10: any vampire may drink a vampire creature; without Predator's Thirst (Mikael's skill) it gets nothing from it (R20f). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainVampireDrinksAVampireCreatureButIsNotFed(GameTestHelper helper) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        VampirismAPI.vampirePlayer(p).useBlood(15, true);
        int mine = VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
        LivingEntity vampire = spawn(helper, "vampirism:vampire");
        int before = store(vampire);
        BiteService.Result r = BiteService.press(p, vampire.getId());
        helper.assertTrue(r.ok() && store(vampire) < before, "a plain vampire could not drink a vampire: " + r);
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel() <= mine, "a plain vampire was fed by vampire blood");
        BiteService.release(p);
        vampire.discard();
        helper.succeed();
    }

    /** Owner 2026-12-10: every bottle of blood can be drunk by anyone: a refused one is drunk and does nothing. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void anyoneCanDrinkAnyBottle(GameTestHelper helper) {
        ServerPlayer vampire = BiteGameTests.vampire(helper);
        ItemStack bottle = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle")));
        helper.assertTrue(BloodBottles.drinkStack(vampire, bottle) == BloodBottleRules.Effect.NO_EFFECT, "a vampire could not drink vampire blood");
        ServerPlayer human = TestPlayers.createMortal(helper);
        ItemStack blood = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:blood_bottle")));
        net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(blood).ifPresent(h -> { });
        BloodBottleRules.Effect e = BloodBottles.drinkStack(human, blood);
        helper.assertTrue(e != BloodBottleRules.Effect.REFUSED, "a human was refused a blood bottle: " + e);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void huntersHuntHybridsAndOurVampireCreatures(GameTestHelper helper) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, Species.TRIBRID, 0);
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.hybrid.HunterTargets.partVampire(p), "a tribrid is not a hunter's quarry");
        LivingEntity hybridMob = spawn(helper, "supernaturalbloodlines:hybrid_mob");
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.hybrid.HunterTargets.partVampire(hybridMob), "a Hybrid mob is not a hunter's quarry");
        ServerPlayer human = TestPlayers.createMortal(helper);
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.species.hybrid.HunterTargets.partVampire(human), "a human is a hunter's quarry");
        hybridMob.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    /** Owner 2026-12-10: a hunter's blood is vervain; an advanced hunter's adds garlic and werewolf venom. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHuntersBloodCarriesMoreAsTheyRankUp(GameTestHelper helper) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        LivingEntity basic = spawn(helper, "vampirism:hunter");
        if (basic instanceof de.teamlapen.vampirism.api.difficulty.IAdjustableLevel l) {
            l.setEntityLevel(0);
        }
        BiteService.Result r = BiteService.press(p, basic.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("hunter_blood_1") && p.hasEffect(MobEffects.WEAKNESS), "a new hunter's blood was not vervain: " + r);
        basic.discard();
        p.removeAllEffects();
        LivingEntity advanced = spawn(helper, "vampirism:advanced_hunter");
        r = BiteService.press(p, advanced.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("hunter_blood_3"), "an advanced hunter's blood was not the third rank: " + r);
        helper.assertTrue(p.hasEffect(SpeciesRegistriesVenom.venom()), "an advanced hunter's blood gave no venom");
        advanced.discard();
        helper.succeed();
    }

    /** Owner 2026-12-10: a werewolf boss is a hunter's quarry only in its wolf form. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void huntersHuntAWerewolfBossOnlyInItsWolfForm(GameTestHelper helper) {
        var deucalion = (net.ofatech.supernaturalbloodlines.parts.bosses.entity.DeucalionEntity) spawn(helper, "supernaturalbloodlines:deucalion");
        deucalion.setForm(net.ofatech.supernaturalbloodlines.core.boss.BossForm.HUMAN);
        helper.assertFalse(net.ofatech.supernaturalbloodlines.parts.bosses.entity.BossFactions.huntedWolf(deucalion), "hunted as a man");
        deucalion.setForm(net.ofatech.supernaturalbloodlines.core.boss.BossForm.BEAST);
        helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.bosses.entity.BossFactions.huntedWolf(deucalion), "not hunted as a wolf");
        deucalion.discard();
        helper.succeed();
    }

    /** The venom effect, looked up by id so this class needs no species registry import. */
    private static final class SpeciesRegistriesVenom {
        static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> venom() {
            return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hybrid_venom")).orElseThrow();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTurnedWanderingTraderKeepsItsTrades(GameTestHelper helper) {
        var t = (net.minecraft.world.entity.npc.WanderingTrader) spawn(helper, "minecraft:wandering_trader");
        int trades = t.getOffers().size();
        var w = WerewolfVillagerTurning.turn(t);
        helper.assertTrue(w != null && t.isRemoved() && w.getOffers().size() == trades, "the trader did not turn with its trades");
        helper.assertTrue(w.getType().is(net.ofatech.supernaturalbloodlines.shared.tags.OurTags.WEREWOLF_BLOODED), "no werewolf blood");
        w.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfCreaturesBloodIsVervain(GameTestHelper helper) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, Species.HYBRID, 0);
        LivingEntity wolf = spawn(helper, "werewolves:werewolf_beast");
        float health = p.getHealth();
        BiteService.Result r = BiteService.press(p, wolf.getId());
        helper.assertTrue(!r.ok() && r.refusal().endsWith("vervain_blood"), "not vervain: " + r);
        helper.assertTrue(p.getHealth() < health && p.hasEffect(MobEffects.WEAKNESS) && BloodlineAccess.get(p).thirst() == 0, "the vervain did nothing");
        wolf.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pureBloodDrinksLikeVampirismsVampireBlood(GameTestHelper helper) {
        ServerPlayer a = TestPlayers.createMortal(helper);
        ServerPlayer b = TestPlayers.createMortal(helper);
        BloodBottleRules.Effect bottle = BloodBottles.drinkStack(a, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle"))));
        BloodBottleRules.Effect pure = BloodBottles.drinkStack(b, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:pure_blood_0"))));
        helper.assertTrue(pure != BloodBottleRules.Effect.PASS && pure == bottle, "pure blood " + pure + ", vampire blood " + bottle);
        BloodlineAccess.set(a, BloodlineState.NONE);
        BloodlineAccess.set(b, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTurnedVillagerKeepsItsTradeAndHasWerewolfBlood(GameTestHelper helper) {
        Villager v = (Villager) spawn(helper, "minecraft:villager");
        v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        v.setVillagerXp(15);
        WerewolfVillager w = WerewolfVillagerTurning.turn(v);
        helper.assertTrue(w != null && v.isRemoved(), "the villager did not turn");
        helper.assertTrue(w.getVillagerData().getProfession() == VillagerProfession.FARMER && w.getVillagerData().getLevel() == 2 && w.getVillagerXp() == 15,
                "lost its trade: " + w.getVillagerData());
        helper.assertTrue(w.getType().is(net.ofatech.supernaturalbloodlines.shared.tags.OurTags.WEREWOLF_BLOODED), "a werewolf villager has no werewolf blood");
        w.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAlphasBiteSetsAVillagerTurning(GameTestHelper helper) {
        SpeciesConfig.overrideOnlyAlphasTurn(false);
        try {
            ServerPlayer p = BiteWerewolfGameTests.wolf(helper);
            Villager v = (Villager) spawn(helper, "minecraft:villager");
            var bite = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("werewolves:bite")));
            v.hurt(new DamageSource(bite, p), 1f);
            helper.assertTrue(WerewolfVillagerTurning.turning(v), "the bite did not set the villager turning");
            v.discard();
        } finally {
            SpeciesConfig.overrideOnlyAlphasTurn(null);
        }
        helper.succeed();
    }
}
