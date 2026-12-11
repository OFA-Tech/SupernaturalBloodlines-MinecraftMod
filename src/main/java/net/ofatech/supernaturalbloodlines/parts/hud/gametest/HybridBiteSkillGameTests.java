package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;

/**
 * R613: a hybrid type's human-form Bite runs Keen Fangs (S-VAM-1) and Predator's Thirst (S-VAM-6) as a Vampirism feed does. Needs the species and supernatural
 * parts, Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class HybridBiteSkillGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HybridBiteSkillGameTests() {
    }

    private static ServerPlayer hybridWith(GameTestHelper helper, String... skills) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, Species.HYBRID, 0);
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().rung(SupernaturalRace.HYBRID, 4).skills(Set.of(skills)).build());
        return p;
    }

    private static LivingEntity vampire(GameTestHelper helper) {
        Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")).create(helper.getLevel());
        mob.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 1.5));
        mob.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void keenFangsAddsToAHybridsHumanFormFeed(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, "S-VAM-1");
        int extra = (int) LadderQuery.value(p, "S-VAM-1", "extra_blood", 0);
        helper.assertTrue(extra > 0, "setup: the hybrid does not own Keen Fangs (extra_blood " + extra + ")");
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int blood = BiteGameTests.blood(v);
        BiteService.Result r = BiteService.press(p, v.getId());
        helper.assertTrue(r.ok(), "the feed was refused: " + r.refusal());
        int lost = blood - BiteGameTests.blood(v);
        helper.assertTrue(BloodlineAccess.get(p).thirst() == HybridFeed.thirstFor(lost + extra),
                "thirst " + BloodlineAccess.get(p).thirst() + " for " + lost + " blood and " + extra + " from Keen Fangs");
        BiteService.release(p);
        v.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridWithoutKeenFangsGetsOnlyTheBloodItTook(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper);
        PathfinderMob v = BiteGameTests.villager(helper, 2.5);
        int blood = BiteGameTests.blood(v);
        helper.assertTrue(BiteService.press(p, v.getId()).ok(), "the feed was refused");
        helper.assertTrue(BloodlineAccess.get(p).thirst() == HybridFeed.thirstFor(blood - BiteGameTests.blood(v)), "thirst " + BloodlineAccess.get(p).thirst());
        BiteService.release(p);
        v.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void predatorsThirstDrainsAVampireAHybridBites(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, "S-VAM-6");
        helper.assertTrue(LadderQuery.owns(p, "S-VAM-6"), "setup: the hybrid does not own Predator's Thirst");
        LivingEntity victim = vampire(helper);
        helper.assertTrue(BiteService.press(p, victim.getId()).ok(), "the bite was refused");
        helper.assertTrue(victim.hasEffect(MobEffects.WEAKNESS), "the vampire is not drained (no Weakness)");
        BiteService.release(p);
        victim.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridWithoutPredatorsThirstDoesNotDrainAVampire(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper);
        LivingEntity victim = vampire(helper);
        helper.assertTrue(BiteService.press(p, victim.getId()).ok(), "the bite was refused");
        helper.assertTrue(!victim.hasEffect(MobEffects.WEAKNESS), "the vampire was drained without the skill");
        BiteService.release(p);
        victim.discard();
        BloodlineAccess.set(p, BloodlineState.NONE);
        helper.succeed();
    }
}
