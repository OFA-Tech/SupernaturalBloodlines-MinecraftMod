package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;

/**
 * A vampire can feed on Tensura's creatures of flesh and blood (R481). Vampirism takes a mob's blood from its {@code entity_blood} data map and
 * works out a value only for an Animal that is not in the monster or water categories, which leaves every Tensura monster at 0.
 */
@PrefixGameTestTemplate(false)
public final class TensuraMobBloodGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** Alive but not a body to feed on: a part that trails the head of a serpent. */
    private static final Set<String> NOT_A_BODY = Set.of("tensura:tempest_serpent_body");

    private TensuraMobBloodGameTests() {
    }

    private static int maxBlood(PathfinderMob mob) {
        return VampirismAPI.getExtendedCreatureVampirism(mob).map(c -> c.getMaxBlood()).orElse(0);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyTensuraCreatureOfFleshHasBloodAndTheRestHasNone(GameTestHelper helper) {
        TagKey<EntityType<?>> noBlood = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse("tensura:no_blood"));
        List<String> wrong = new ArrayList<>();
        int flesh = 0;
        int bloodless = 0;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (!key.getNamespace().equals("tensura") || type.getCategory() == MobCategory.MISC || NOT_A_BODY.contains(key.toString())) {
                continue;
            }
            Entity e = type.create(helper.getLevel());
            if (!(e instanceof PathfinderMob mob)) {
                continue;
            }
            int blood = maxBlood(mob);
            if (type.is(noBlood)) {
                bloodless++;
                if (blood > 0) { // Vampirism stores "not bitable" as 0 or -1
                    wrong.add(key + " is bloodless but has " + blood);
                }
            } else {
                flesh++;
                if (blood <= 0) {
                    wrong.add(key + " has no blood");
                }
            }
        }
        helper.assertTrue(flesh > 30 && bloodless > 20, "only " + flesh + " flesh and " + bloodless + " bloodless Tensura creatures found");
        helper.assertTrue(wrong.isEmpty(), "Tensura creatures with the wrong blood: " + wrong);
        helper.succeed();
    }

    /** Vampirism keeps blood only for a PathfinderMob: the Tensura creatures that are not one use our store, the only pool for them. Listed in the log. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTensuraCreaturesVampirismKeepsNoBloodForAreListed(GameTestHelper helper) {
        List<String> ours = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (key.getNamespace().equals("tensura") && type.getCategory() != MobCategory.MISC
                    && type.create(helper.getLevel()) instanceof net.minecraft.world.entity.LivingEntity e && !(e instanceof PathfinderMob)) {
                ours.add(key.toString());
            }
        }
        net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.info("MOBBLOOD our store only: {} {}", ours.size(), ours);
        helper.succeed();
    }

    private static PathfinderMob spawn(GameTestHelper helper, String id) {
        PathfinderMob mob = (PathfinderMob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)).create(helper.getLevel());
        mob.setNoAi(true);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2, 1.5));
        mob.moveTo(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void biteFeeds(GameTestHelper helper, String id) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        PathfinderMob mob = spawn(helper, id);
        helper.assertTrue(VampirismAPI.vampirePlayer(p).useBlood(15, true), "could not empty the vampire's blood");
        int mine = VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
        int before = BiteGameTests.blood(mob);
        helper.assertTrue(before > 0, id + " has no blood");
        helper.assertTrue(VampirismAPI.vampirePlayer(p).determineBiteType(mob) == IVampirePlayer.BITE_TYPE.SUCK_BLOOD_CREATURE,
                "Vampirism's own bite on " + id + " is " + VampirismAPI.vampirePlayer(p).determineBiteType(mob));
        BiteService.Result r = BiteService.press(p, mob.getId());
        helper.assertTrue(r.ok(), "the bite on " + id + " was refused: " + r.refusal());
        for (int i = 0; i < 60 && VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel() <= mine; i++) {
            Feeding.tick(p);
        }
        BiteService.release(p);
        helper.assertTrue(BiteGameTests.blood(mob) < before, id + " kept its blood: " + BiteGameTests.blood(mob));
        helper.assertTrue(VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel() > mine, "the vampire's blood stayed " + mine);
        mob.discard();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireFeedsOnADirewolf(GameTestHelper helper) {
        biteFeeds(helper, "tensura:direwolf");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireFeedsOnAnOrc(GameTestHelper helper) {
        biteFeeds(helper, "tensura:orc");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireCannotFeedOnASlime(GameTestHelper helper) {
        ServerPlayer p = BiteGameTests.vampire(helper);
        PathfinderMob slime = spawn(helper, "tensura:slime");
        helper.assertTrue(VampirismAPI.vampirePlayer(p).determineBiteType(slime) == IVampirePlayer.BITE_TYPE.NONE,
                "a slime can be bitten: " + VampirismAPI.vampirePlayer(p).determineBiteType(slime));
        slime.discard();
        helper.succeed();
    }
}
