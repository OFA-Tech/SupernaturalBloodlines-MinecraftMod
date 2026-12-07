package net.ofatech.supernaturalbloodlines.parts.mimicry.gametest;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.animal.Cow;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.mimicry.Acquisition;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryConfig;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** What makes a creature a form: eaten by the mist and analysed, in either order, never one alone. */
@PrefixGameTestTemplate(false)
public final class AcquisitionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AcquisitionGameTests() {
    }

    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static ServerPlayer eater(GameTestHelper helper, String skillId) {
        ServerPlayer p = TestPlayers.create(helper);
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(skillId));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), skillId + " could not be granted");
        // above the template, whose barrier walls would stop the ray; facing south, head included (the view vector is the head's)
        p.moveTo(p.getX(), p.getY() + 40, p.getZ(), 0, 0);
        p.setYHeadRot(0);
        return p;
    }

    private static void analysing(ServerPlayer p, double level, double distance) {
        p.getAttribute(TensuraAttributes.ANALYSIS_LEVEL).setBaseValue(level);
        p.getAttribute(TensuraAttributes.ANALYSIS_DISTANCE).setBaseValue(distance);
    }

    private static Zombie zombieAhead(GameTestHelper helper, ServerPlayer p, double blocks) {
        Zombie z = EntityType.ZOMBIE.create(helper.getLevel());
        z.setNoAi(true);
        z.moveTo(p.getX(), p.getY(), p.getZ() + blocks, 0, 0);
        helper.getLevel().addFreshEntity(z);
        return z;
    }

    private static DamageSource devoured(GameTestHelper helper, ServerPlayer by) {
        return new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TensuraDamageTypes.DEVOURED), null, by);
    }

    private static MimicBook book(ServerPlayer p) {
        return p.getData(MimicSaved.BOOK);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void devouredButNotAnalysedIsNotAForm(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        Zombie z = zombieAhead(helper, p, 3);
        helper.assertTrue(Acquisition.onDevoured(p, z), "the kill was not recorded");
        helper.assertTrue(book(p).absorbed().contains(key("minecraft:zombie")), "not absorbed: " + book(p));
        helper.assertTrue(book(p).analysed().isEmpty(), "analysed with no analysis on: " + book(p));
        helper.assertTrue(book(p).mimicable().isEmpty(), "a creature that was only eaten is a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void analysedButNotDevouredIsNotAForm(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        analysing(p, 1, 24);
        zombieAhead(helper, p, 5);
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).analysed().contains(key("minecraft:zombie")), "the crosshair creature was not analysed: " + book(p));
        helper.assertTrue(book(p).mimicable().isEmpty(), "a creature that was only seen is a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void devouredThenAnalysedIsAForm(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        Zombie dead = zombieAhead(helper, p, 3);
        Acquisition.onDevoured(p, dead);
        analysing(p, 1, 24);
        zombieAhead(helper, p, 6);
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).mimicable().equals(List.of(key("minecraft:zombie"))), "eaten then analysed is not a form: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void devouredWhileAnalysingIsAFormAtOnce(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        analysing(p, 1, 24);
        Zombie z = zombieAhead(helper, p, 4);
        Acquisition.onDevoured(p, z);
        helper.assertTrue(book(p).mimicable().equals(List.of(key("minecraft:zombie"))), "a creature eaten under analysis is not a form: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void analysisNeedsLevelAndRange(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        zombieAhead(helper, p, 5);
        analysing(p, 0, 24);
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).analysed().isEmpty(), "analysed with the level at 0: " + book(p));
        analysing(p, 1, 3);
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).analysed().isEmpty(), "analysed beyond the distance: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVillagersProfessionIsItsOwnForm(GameTestHelper helper) {
        Villager smith = EntityType.VILLAGER.create(helper.getLevel());
        smith.setVillagerData(smith.getVillagerData().setProfession(VillagerProfession.WEAPONSMITH));
        Villager farmer = EntityType.VILLAGER.create(helper.getLevel());
        farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER));
        Villager plain = EntityType.VILLAGER.create(helper.getLevel());
        helper.assertTrue(Acquisition.keyOf(smith).orElseThrow().equals(key("minecraft:villager#profession=minecraft:weaponsmith")), "smith: " + Acquisition.keyOf(smith));
        helper.assertTrue(Acquisition.keyOf(farmer).orElseThrow().equals(key("minecraft:villager#profession=minecraft:farmer")), "farmer: " + Acquisition.keyOf(farmer));
        helper.assertTrue(Acquisition.keyOf(plain).orElseThrow().equals(key("minecraft:villager")), "a villager with no trade has a variant: " + Acquisition.keyOf(plain));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBabyIsItsOwnForm(GameTestHelper helper) {
        Zombie baby = EntityType.ZOMBIE.create(helper.getLevel());
        baby.setBaby(true);
        helper.assertTrue(Acquisition.keyOf(baby).orElseThrow().equals(key("minecraft:zombie#baby=1")), "baby: " + Acquisition.keyOf(baby));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void forbiddenTypesAreNeverRecorded(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        ArmorStand stand = EntityType.ARMOR_STAND.create(helper.getLevel());
        helper.assertTrue(Acquisition.keyOf(stand).isEmpty(), "an armor stand is a form");
        helper.assertTrue(Acquisition.keyOf(p).isEmpty(), "a player is a form");
        helper.assertTrue(!Acquisition.onDevoured(p, stand), "an armor stand was recorded");
        helper.assertTrue(book(p).equals(MimicBook.NONE), "the book changed: " + book(p));
        helper.succeed();
    }

    private static net.minecraft.world.entity.LivingEntity tensura(GameTestHelper helper, String id) {
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id));
        helper.assertTrue(type.create(helper.getLevel()) instanceof net.minecraft.world.entity.LivingEntity, id + " is not a living entity");
        return (net.minecraft.world.entity.LivingEntity) type.create(helper.getLevel());
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anotherModsBossIsNeverAForm(GameTestHelper helper) {
        // Tensura puts its Orc Lord on #c:bosses, as the pack's other mods put theirs
        helper.assertTrue(Acquisition.keyOf(tensura(helper, "tensura:orc_lord")).isEmpty(), "a boss of #c:bosses is a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTableEntryOnTheBossTagStaysAForm(GameTestHelper helper) {
        helper.assertTrue(Acquisition.keyOf(tensura(helper, "tensura:ifrit")).isPresent(), "the Ifrit of the Copied Abilities table is not a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noSkillNoRecord(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        analysing(p, 1, 24);
        Zombie z = zombieAhead(helper, p, 3);
        helper.assertTrue(!Acquisition.onDevoured(p, z), "recorded for a player with no Predator or Gluttony");
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).equals(MimicBook.NONE), "the book changed: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void gluttonyCountsToo(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:gluttony");
        Zombie z = zombieAhead(helper, p, 3);
        helper.assertTrue(Acquisition.onDevoured(p, z), "Gluttony's kill was not recorded");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCapStopsTheNextForm(GameTestHelper helper) {
        MimicryConfig.override("max_forms", 1);
        try {
            ServerPlayer p = eater(helper, "tensura:predator");
            analysing(p, 1, 24);
            Acquisition.onDevoured(p, zombieAhead(helper, p, 3));
            Skeleton skeleton = EntityType.SKELETON.create(helper.getLevel());
            skeleton.moveTo(p.getX(), p.getY(), p.getZ() + 3, 0, 0);
            Acquisition.onDevoured(p, skeleton);
            helper.assertTrue(book(p).mimicable().equals(List.of(key("minecraft:zombie"))), "the cap of one was passed: " + book(p));
        } finally {
            MimicryConfig.override("max_forms", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCrosshairFindsTheCreatureLookedAt(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        analysing(p, 1, 24);
        zombieAhead(helper, p, 5);
        Cow cow = EntityType.COW.create(helper.getLevel());
        cow.setNoAi(true);
        cow.moveTo(p.getX(), p.getY(), p.getZ() - 3, 0, 0);
        helper.getLevel().addFreshEntity(cow);
        Acquisition.analyseTick(p);
        helper.assertTrue(book(p).analysed().equals(java.util.Set.of(key("minecraft:zombie"))), "analysed: " + book(p).analysed());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDevouredDeathRecordsThroughTheEvent(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        analysing(p, 1, 24);
        Zombie z = zombieAhead(helper, p, 4);
        z.hurt(devoured(helper, p), 1000.0f);
        helper.assertTrue(book(p).mimicable().equals(List.of(key("minecraft:zombie"))), "a zombie killed by the Devoured damage is not a form: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void otherDamageRecordsNothing(GameTestHelper helper) {
        ServerPlayer p = eater(helper, "tensura:predator");
        analysing(p, 1, 24);
        Zombie z = zombieAhead(helper, p, 4);
        z.hurt(helper.getLevel().damageSources().playerAttack(p), 1000.0f);
        helper.assertTrue(book(p).equals(MimicBook.NONE), "a sword kill was recorded: " + book(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOffSwitchRecordsNothing(GameTestHelper helper) {
        MimicryConfig.override("enabled", false);
        try {
            ServerPlayer p = eater(helper, "tensura:predator");
            helper.assertTrue(!Acquisition.onDevoured(p, zombieAhead(helper, p, 3)), "recorded with the part switched off");
            helper.assertTrue(book(p).equals(MimicBook.NONE), "the book changed");
        } finally {
            MimicryConfig.override("enabled", null);
        }
        helper.succeed();
    }
}
