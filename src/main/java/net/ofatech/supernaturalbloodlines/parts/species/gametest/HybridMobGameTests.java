package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.HybridSkins;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;

/** The Hybrid mob's skin: picked once, saved, synced (R550). Needs no other mod. */
@PrefixGameTestTemplate(false)
public final class HybridMobGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private HybridMobGameTests() {
    }

    private static HybridMob hybrid(GameTestHelper helper) {
        HybridMob h = HybridMobs.HYBRID_MOB.get().create(helper.getLevel());
        helper.assertTrue(h != null, "no hybrid");
        h.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 3.0)));
        h.setNoAi(true);
        return h;
    }

    private static void sweep(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(HybridMob.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).forEach(HybridMob::discard);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridMobPicksASkinOnceAndKeepsIt(GameTestHelper helper) {
        HybridMob h = hybrid(helper);
        try {
            helper.getLevel().addFreshEntity(h);
            h.tick();
            int skin = h.skin();
            helper.assertTrue(HybridSkins.valid(skin), "no skin was picked: " + skin);
            for (int i = 0; i < 40; i++) {
                h.tick();
            }
            helper.assertTrue(h.skin() == skin, "the skin changed while the hybrid lived: " + skin + " -> " + h.skin());
        } finally {
            sweep(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridMobsSkinSurvivesSaveAndLoad(GameTestHelper helper) {
        HybridMob h = hybrid(helper);
        HybridMob loaded = hybrid(helper);
        try {
            h.chooseSkin(true);
            int skin = h.skin();
            helper.assertTrue(HybridSkins.valid(skin), "no skin was picked: " + skin);
            CompoundTag tag = new CompoundTag();
            h.saveWithoutId(tag);
            loaded.load(tag);
            helper.assertTrue(loaded.skin() == skin, "the skin was lost in the save: " + skin + " -> " + loaded.skin());
            helper.getLevel().addFreshEntity(loaded);
            loaded.tick();
            helper.assertTrue(loaded.skin() == skin, "the loaded hybrid picked a new skin: " + skin + " -> " + loaded.skin());
        } finally {
            sweep(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridMobSavedWithoutASkinOrWithAnUnknownOneGetsAValidOne(GameTestHelper helper) {
        for (int saved : new int[] {HybridSkins.UNSET, 999, -7}) {
            HybridMob h = hybrid(helper);
            HybridMob loaded = hybrid(helper);
            try {
                CompoundTag tag = new CompoundTag();
                h.saveWithoutId(tag);
                tag.putInt("sb_hybrid_skin", saved);
                loaded.load(tag);
                helper.assertTrue(loaded.skin() == HybridSkins.UNSET, "a saved " + saved + " was kept: " + loaded.skin());
                helper.getLevel().addFreshEntity(loaded);
                loaded.tick();
                helper.assertTrue(HybridSkins.valid(loaded.skin()), "no skin after the first tick for a saved " + saved);
            } finally {
                sweep(helper);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSkinChosenForAConvertedWerewolfIsAlwaysAValidOne(GameTestHelper helper) {
        for (int i = 0; i < 30; i++) {
            HybridMob h = hybrid(helper);
            h.chooseSkin(true);
            helper.assertTrue(HybridSkins.valid(h.skin()), "a converted werewolf got no valid skin: " + h.skin());
            int first = h.skin();
            h.chooseSkin(true);
            helper.assertTrue(h.skin() == first, "a second pick replaced the skin");
        }
        helper.succeed();
    }
}
