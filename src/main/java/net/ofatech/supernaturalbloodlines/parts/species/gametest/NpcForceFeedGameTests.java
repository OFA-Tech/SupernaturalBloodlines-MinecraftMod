package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.convertible.IConvertedCreature;
import java.util.HashMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.blood.GiveBloodAction;

/** Force-feed my blood on a villager (R540, R541). Needs Vampirism. */
@PrefixGameTestTemplate(false)
public final class NpcForceFeedGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private NpcForceFeedGameTests() {
    }

    private static TestPlayers.TalkingDuelist vampire(GameTestHelper helper) {
        TestPlayers.TalkingDuelist p = TestPlayers.createTalkingDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.NONE).build());
        return p;
    }

    private static Villager villager(GameTestHelper helper) {
        return helper.spawn(EntityType.VILLAGER, new Vec3(1.5, 1, 3.0));
    }

    private static void clean(TestPlayers.TalkingDuelist giver, Mob... mobs) {
        giver.setData(SpeciesRegistries.ACTION_READY, new HashMap<String, Long>());
        BloodlineAccess.set(giver, BloodlineState.NONE);
        if (VampirismAPI.factionPlayerHandler(giver).getCurrentFaction() != null) {
            VampirismAPI.factionPlayerHandler(giver).leaveFaction(false);
        }
        SpeciesConfig.overrideNpcForceFeed(null);
        for (Mob m : mobs) {
            m.discard();
        }
    }

    private static String key(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    private static int converted(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(16), e -> e instanceof IConvertedCreature<?>).size();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHealthyVillagerRefusesTheBlood(GameTestHelper helper) {
        TestPlayers.TalkingDuelist giver = vampire(helper);
        Villager v = villager(helper);
        try {
            helper.assertTrue(GiveBloodAction.NOT_WILLING.equals(key(GiveBloodAction.INSTANCE.trigger(giver, v))), "a healthy villager was fed");
            helper.assertTrue(!v.hasData(SpeciesRegistries.NPC_BLOOD), "a refused villager carries the blood");
        } finally {
            clean(giver, v);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffACreatureIsNotAPlayerAgain(GameTestHelper helper) {
        TestPlayers.TalkingDuelist giver = vampire(helper);
        Villager v = villager(helper);
        try {
            SpeciesConfig.overrideNpcForceFeed(false);
            v.setHealth(1f);
            helper.assertTrue(GiveBloodAction.NOT_A_PLAYER.equals(key(GiveBloodAction.INSTANCE.trigger(giver, v))) && !v.hasData(SpeciesRegistries.NPC_BLOOD), "the switch did not turn it off");
        } finally {
            clean(giver, v);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWeakVillagerFedVampireBloodRisesAsAVampireVillagerWhenItDies(GameTestHelper helper) {
        TestPlayers.TalkingDuelist giver = vampire(helper);
        Villager v = villager(helper);
        try {
            v.setHealth(v.getMaxHealth() * 0.25f);
            helper.assertTrue(GiveBloodAction.INSTANCE.trigger(giver, v) == null, "the feed was refused");
            helper.assertTrue(v.hasData(SpeciesRegistries.NPC_BLOOD), "the villager does not carry the blood");
            helper.assertTrue(converted(helper) == 0, "a converted creature was there before the death");
            v.kill();
            helper.assertTrue(converted(helper) == 1, "the villager did not rise as a converted villager: " + converted(helper));
            helper.assertTrue(!v.isAlive(), "the old villager is still alive");
        } finally {
            helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(16), e -> true).forEach(Mob::discard);
            clean(giver);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVillagerThatNeverTookTheBloodJustDies(GameTestHelper helper) {
        TestPlayers.TalkingDuelist giver = vampire(helper);
        Villager v = villager(helper);
        try {
            v.kill();
            helper.assertTrue(converted(helper) == 0 && !v.isAlive(), "an unfed villager rose");
        } finally {
            helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(16), e -> true).forEach(Mob::discard);
            clean(giver);
        }
        helper.succeed();
    }
}
