package net.ofatech.supernaturalbloodlines.parts.bosses.gametest;

import de.teamlapen.werewolves.effects.WolfsbaneEffect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.boss.BossForm;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains;
import net.ofatech.supernaturalbloodlines.parts.artifacts.werewolves.WolfsbaneStrains.Strain;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossRegistries;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.BeastEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.ShiftBody;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;

/**
 * Item 8 (owner 2026-12-19): the werewolf and hybrid bosses and NPCs are werewolf types in both forms, so every wolfsbane reaches them: our three strains, the
 * common plant of both mods, a coated weapon and Werewolves' own effect (which on them is the common strain). Links Werewolves; registered only with it and the
 * artifacts and species parts on.
 */
@PrefixGameTestTemplate(false)
public final class BossWolfsbaneGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BossWolfsbaneGameTests() {
    }

    private static List<Mob> wolves(GameTestHelper helper) {
        List<Mob> out = new ArrayList<>();
        int x = 1;
        for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(BossRegistries.PETER_HALE.get(), BossRegistries.DEUCALION.get(),
                BossRegistries.KLAUS.get(), BossRegistries.BEAST.get(), HybridMobs.HYBRID_MOB.get(), HybridMobs.WEREWOLF_VILLAGER.get())) {
            out.add(helper.spawnWithNoFreeWill(type, new BlockPos(x, 2, 1)));
            x += 1;
        }
        return out;
    }

    private static void eat(LivingEntity who, Item item) {
        ItemStack stack = new ItemStack(item);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(who, stack, 0, stack));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static boolean commonOn(LivingEntity e) {
        return e.hasEffect(MobEffects.WEAKNESS) && e.hasEffect(MobEffects.CONFUSION);
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void werewolfBossesAreWerewolfTypesInBothForms(GameTestHelper helper) {
        for (Mob m : wolves(helper)) {
            helper.assertTrue(WolfsbaneStrains.isWerewolfType(m), m.getType() + " is not a werewolf type");
            if (m instanceof ShiftBody s) {
                s.setForm(BossForm.BEAST);
                helper.assertTrue(WolfsbaneStrains.isWerewolfType(m), m.getType() + " in its wolf form is not a werewolf type");
            }
        }
        // the vampire Originals and the Beast's human host and spirit stay out
        for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(BossRegistries.ELIJAH.get(), BossRegistries.GEVAUDAN_HOST.get())) {
            Mob m = helper.spawnWithNoFreeWill(type, new BlockPos(1, 2, 3));
            helper.assertTrue(!WolfsbaneStrains.isWerewolfType(m), type + " became a werewolf type");
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void everyStrainAndBothCommonPlantsReachTheBosses(GameTestHelper helper) {
        for (Mob m : wolves(helper)) {
            for (Strain s : new Strain[] {Strain.YELLOW, Strain.NORTHERN_BLUE, Strain.LICHEN}) {
                Item plant = s == Strain.YELLOW ? WolfsbaneStrains.YELLOW_PLANT.get() : s == Strain.NORTHERN_BLUE ? WolfsbaneStrains.NORTHERN_BLUE_PLANT.get() : WolfsbaneStrains.LICHEN.get();
                eat(m, plant);
                helper.assertTrue(m.hasEffect(s.effect()), m.getType() + " eating " + plant + " has no " + s);
            }
            m.removeAllEffects();
            eat(m, item("werewolves:wolfsbane"));
            helper.assertTrue(commonOn(m), m.getType() + ": Werewolves' wolfsbane gave no Weakness and Nausea");
            if (ModList.get().isLoaded("enchanted")) {
                m.removeAllEffects();
                eat(m, item("enchanted:wolfsbane_flower"));
                helper.assertTrue(commonOn(m), m.getType() + ": Enchanted's wolfsbane gave no Weakness and Nausea");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aCoatedWeaponPoisonsTheBosses(GameTestHelper helper) {
        var anvil = new AnvilUpdateEvent(new ItemStack(Items.IRON_SWORD), new ItemStack(WolfsbaneStrains.YELLOW_PLANT.get()), "", 0, TestPlayers.create(helper));
        NeoForge.EVENT_BUS.post(anvil);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, anvil.getOutput());
        for (Mob m : wolves(helper)) {
            m.invulnerableTime = 0;
            zombie.setPos(m.getX() + 0.5, m.getY(), m.getZ() + 0.5);
            zombie.doHurtTarget(m);
            helper.assertTrue(m.hasEffect(WolfsbaneStrains.YELLOW_EFFECT), m.getType() + " hit by a coated sword has no yellow strain");
            var left = zombie.getMainHandItem().get(WolfsbaneStrains.COATING.get());
            if (left == null) {
                zombie.setItemSlot(EquipmentSlot.MAINHAND, anvil.getOutput().copy());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void werewolvesOwnEffectIsTheCommonStrainOnTheBossesAndStopsTheBeastHealing(GameTestHelper helper) {
        for (Mob m : wolves(helper)) {
            m.addEffect(WolfsbaneEffect.createWolfsbaneEffect(m, 45, 1));
            helper.assertTrue(commonOn(m), m.getType() + ": werewolves:wolfsbane gave no Weakness and Nausea");
            if (m instanceof BeastEntity b) {
                helper.assertTrue(b.underWolfsbane(), "the Beast does not count Werewolves' wolfsbane");
            }
        }
        // Werewolves' effect alone counts (item 2), without the common strain's pair
        BeastEntity beast = helper.spawnWithNoFreeWill(BossRegistries.BEAST.get(), new BlockPos(1, 2, 4));
        beast.addEffect(WolfsbaneEffect.createWolfsbaneEffect(beast, 45, 1));
        beast.removeEffect(MobEffects.WEAKNESS);
        beast.removeEffect(MobEffects.CONFUSION);
        helper.assertTrue(beast.hasEffect(de.teamlapen.werewolves.core.ModEffects.WOLFSBANE), "werewolves:wolfsbane did not stay on the Beast");
        helper.assertTrue(beast.underWolfsbane(), "the Beast ignores werewolves:wolfsbane");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void northernBlueDoesNotEndABossFight(GameTestHelper helper) {
        int bosses = 0;
        for (Mob m : wolves(helper)) {
            if (!m.getType().is(WolfsbaneStrains.BOSSES)) {
                continue;
            }
            bosses++;
            m.setHealth(m.getMaxHealth());
            m.invulnerableTime = 0;
            WolfsbaneStrains.pulse(m, Strain.NORTHERN_BLUE, 1);
            helper.assertTrue(m.isAlive() && m.getHealth() >= m.getMaxHealth() - 1.01F, m.getType() + " was killed by northern blue's last pulse: " + m.getHealth());
        }
        helper.assertTrue(bosses == 4, "the boss tag holds " + bosses + " of Peter Hale, Deucalion, Klaus and the Beast");
        helper.succeed();
    }
}
