package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.core.ModEntities;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.blood.GiveBloodAction;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcPackSpawner;

/** Force-feed my blood on a werewolf, and the Hybrid mob it can become (R540-R543). Needs Vampirism and Werewolves. */
@PrefixGameTestTemplate(false)
public final class NpcForceFeedWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private NpcForceFeedWerewolfGameTests() {
    }

    private static TestPlayers.TalkingDuelist vampire(GameTestHelper helper, Species species) {
        TestPlayers.TalkingDuelist p = TestPlayers.createTalkingDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        return p;
    }

    private static Mob wolf(GameTestHelper helper) {
        Mob m = NpcPackSpawner.place(helper.getLevel(), NpcPackSpawner.asMob(ModEntities.WEREWOLF_SURVIVALIST.get()), helper.absolutePos(new BlockPos(1, 1, 3)), NpcPackSpawner.HALF_LEVEL);
        helper.assertTrue(m != null, "the werewolf did not join the world");
        m.setNoAi(true);
        m.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 3.0)));
        return m;
    }

    private static List<HybridMob> hybrids(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(HybridMob.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16));
    }

    private static void clean(TestPlayers.TalkingDuelist giver) {
        giver.setData(SpeciesRegistries.ACTION_READY, new HashMap<String, Long>());
        BloodlineAccess.set(giver, BloodlineState.NONE);
        if (VampirismAPI.factionPlayerHandler(giver).getCurrentFaction() != null) {
            VampirismAPI.factionPlayerHandler(giver).leaveFaction(false);
        }
        SpeciesConfig.overrideNpcForceFeed(null);
        SpeciesConfig.overrideKlausMakesHybrids(null);
        SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
    }

    private static String key(net.minecraft.network.chat.Component c) {
        return c != null && c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    private static net.minecraft.network.chat.Component trigger(TestPlayers.TalkingDuelist giver, Mob w) {
        giver.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, w.getBoundingBox().getCenter());
        return GiveBloodAction.INSTANCE.trigger(giver, w);
    }

    private static void sweep(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16), e -> true).forEach(Mob::discard);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHealthyWerewolfRefusesTheBlood(GameTestHelper helper) {
        TestPlayers.TalkingDuelist giver = vampire(helper, Species.ORIGINAL_HYBRID);
        Mob w = wolf(helper);
        try {
            helper.assertTrue(GiveBloodAction.NOT_WILLING.equals(key(trigger(giver, w))), "a healthy werewolf was fed");
        } finally {
            sweep(helper);
            clean(giver);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWeakWerewolfFedAnOriginalHybridsBloodRisesAsAHybridSiredToTheGiver(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        TestPlayers.TalkingDuelist giver = vampire(helper, Species.ORIGINAL_HYBRID);
        Mob w = wolf(helper);
        try {
            w.setHealth(1f);
            helper.assertTrue(trigger(giver, w) == null, "the feed was refused");
            helper.assertTrue(hybrids(helper).isEmpty(), "a hybrid stood there before the death");
            w.kill();
            List<HybridMob> found = hybrids(helper);
            helper.assertTrue(found.size() == 1 && !w.isAlive(), "no hybrid rose: " + found.size());
            helper.assertTrue(giver.getUUID().equals(found.get(0).getData(SpeciesRegistries.SIRE)), "the sire was not recorded");
        } finally {
            sweep(helper);
            clean(giver);
        }
        helper.succeed();
    }

    /** R541: a tribrid's blood does what an Original hybrid's does, under both settings. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWeakWerewolfFedATribridsBloodRisesAsAHybridSiredToTheTribrid(GameTestHelper helper) {
        for (boolean anyOriginal : new boolean[] {false, true}) {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(anyOriginal);
            TestPlayers.TalkingDuelist giver = vampire(helper, Species.TRIBRID);
            Mob w = wolf(helper);
            try {
                w.setHealth(1f);
                helper.assertTrue(trigger(giver, w) == null, "the feed was refused, any_original=" + anyOriginal);
                w.kill();
                List<HybridMob> found = hybrids(helper);
                helper.assertTrue(found.size() == 1 && !w.isAlive(), "no hybrid rose, any_original=" + anyOriginal + ": " + found.size());
                helper.assertTrue(giver.getUUID().equals(found.get(0).getData(SpeciesRegistries.SIRE)), "the tribrid is not the sire, any_original=" + anyOriginal);
            } finally {
                sweep(helper);
                clean(giver);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWeakWerewolfFedAPlainHybridsBloodRisesAsNothing(GameTestHelper helper) {
        for (boolean anyOriginal : new boolean[] {false, true}) {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(anyOriginal);
            TestPlayers.TalkingDuelist giver = vampire(helper, Species.HYBRID);
            Mob w = wolf(helper);
            try {
                w.setHealth(1f);
                helper.assertTrue(trigger(giver, w) == null, "the feed was refused, any_original=" + anyOriginal);
                w.kill();
                helper.assertTrue(hybrids(helper).isEmpty() && !w.isAlive(), "a plain hybrid's blood made a hybrid, or the werewolf did not die, any_original=" + anyOriginal);
            } finally {
                sweep(helper);
                clean(giver);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void plainVampireBloodOnAWerewolfDoesNothing(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        TestPlayers.TalkingDuelist giver = vampire(helper, Species.NONE);
        Mob w = wolf(helper);
        try {
            w.setHealth(1f);
            helper.assertTrue(trigger(giver, w) == null, "the feed was refused");
            w.kill();
            helper.assertTrue(hybrids(helper).isEmpty() && !w.isAlive(), "plain vampire blood made a hybrid, or the werewolf did not die");
        } finally {
            sweep(helper);
            clean(giver);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridMobDoesNotAttackItsPlayerSireButAttacksOthers(GameTestHelper helper) {
        TestPlayers.TalkingDuelist sire = vampire(helper, Species.ORIGINAL_HYBRID);
        TestPlayers.TalkingDuelist other = TestPlayers.createTalkingDuelist(helper);
        HybridMob h = HybridMobs.HYBRID_MOB.get().create(helper.getLevel());
        try {
            helper.assertTrue(h != null, "no hybrid");
            h.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 3.0)));
            helper.getLevel().addFreshEntity(h);
            h.setData(SpeciesRegistries.SIRE, sire.getUUID());
            h.setTarget(sire);
            helper.assertTrue(h.getTarget() == null && !h.canAttack(sire), "the hybrid took its sire as a target");
            h.setTarget(other);
            helper.assertTrue(h.getTarget() == other && h.canAttack(other), "the hybrid does not attack anyone else");
        } finally {
            sweep(helper);
            clean(sire);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfKlausKillsRisesAsAHybridSiredToHim(GameTestHelper helper) {
        EntityType<?> klausType = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(NS, "klaus")).orElse(null);
        if (klausType == null) {
            helper.succeed(); // the bosses part is off in this set
            return;
        }
        TestPlayers.TalkingDuelist giver = vampire(helper, Species.NONE);
        Mob w = wolf(helper);
        Mob klaus = (Mob) klausType.create(helper.getLevel());
        try {
            klaus.moveTo(helper.absoluteVec(new Vec3(3.5, 1, 3.0)));
            klaus.setNoAi(true);
            helper.getLevel().addFreshEntity(klaus);
            SpeciesConfig.overrideKlausMakesHybrids(false);
            Mob control = wolf(helper);
            control.hurt(klaus.damageSources().mobAttack(klaus), 1000f);
            helper.assertTrue(hybrids(helper).isEmpty(), "the switch off did not stop it");
            SpeciesConfig.overrideKlausMakesHybrids(true);
            w.hurt(klaus.damageSources().mobAttack(klaus), 1000f);
            List<HybridMob> found = hybrids(helper);
            helper.assertTrue(found.size() == 1, "a werewolf Klaus killed did not rise: " + found.size());
            helper.assertTrue(NpcOriginal.KLAUS.uuid().equals(found.get(0).getData(SpeciesRegistries.SIRE)), "Klaus is not its sire");
        } finally {
            sweep(helper);
            clean(giver);
        }
        helper.succeed();
    }
}
