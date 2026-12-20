package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.ability.skill.intrinsic.PossessionSkill;
import io.github.manasmods.tensura.event.TensuraEntityEvents;
import io.github.manasmods.tensura.registry.entity.HumanEntityTypes;
import io.github.manasmods.tensura.registry.skill.IntrinsicSkills;
import io.github.manasmods.tensura.storage.TensuraStorages;
import java.lang.reflect.Field;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionBodies;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** Tensura's real Possession: the player keeps the taken mob's type, data and box, and loses them when the possession ends. */
@PrefixGameTestTemplate(false)
public final class PossessionBodyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private PossessionBodyGameTests() {
    }

    private static ServerPlayer daemon(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lesser_daemon"), false);
        TensuraStorages.getExistenceFrom(p).setSpiritualForm(true);
        FormService.refresh(p);
        return p;
    }

    /** What Tensura's skill does when the key is pressed on a target, then a tick. */
    private static void possess(ServerPlayer p, LivingEntity target) {
        PossessionSkill.possess(IntrinsicSkills.POSSESSION.get().createDefaultInstance(), p, TensuraStorages.getExistenceFrom(p), target, 1.0, 1.0);
        PossessionBodies.settle(p);
    }

    private static PossessedBody body(ServerPlayer p) {
        return p.getData(RaceFormSaved.POSSESSED);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void possessingAZombieKeepsItsTypeDataAndBox(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        zombie.setBaby(true);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        var expected = zombie.getDimensions(Pose.STANDING);
        possess(p, zombie);
        PossessedBody b = body(p);
        helper.assertTrue(!zombie.isAlive(), "setup: Tensura did not kill the zombie");
        helper.assertTrue(b.type().equals(java.util.Optional.of(ResourceLocation.parse("minecraft:zombie"))), "the type: " + b);
        helper.assertTrue(b.data().getBoolean("IsBaby"), "a baby zombie lost its age: " + b.data());
        helper.assertTrue(b.data().getList("ArmorItems", 10).toString().contains("iron_helmet"), "the helmet is gone: " + b.data());
        helper.assertTrue(!b.data().contains("UUID") && !b.data().contains("DeathTime"), "the data names the dead mob: " + b.data());
        helper.assertTrue(Math.abs(p.getBbHeight() - expected.height()) < 1e-3 && Math.abs(p.getBbWidth() - expected.width()) < 1e-3,
                "the hitbox is " + p.getBbWidth() + "x" + p.getBbHeight() + ", the zombie's " + expected);
        helper.assertTrue(Math.abs(p.getEyeHeight() - expected.eyeHeight()) < 1e-3, "the eye is " + p.getEyeHeight() + ", the zombie's " + expected.eyeHeight());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void possessingAWolfKeepsItsVariantAndCollar(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        Wolf wolf = helper.spawn(EntityType.WOLF, 2, 2, 2);
        net.minecraft.nbt.CompoundTag look = wolf.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        look.putByte("CollarColor", (byte) DyeColor.LIME.getId());
        wolf.load(look);
        String variant = look.getString("variant");
        possess(p, wolf);
        PossessedBody b = body(p);
        helper.assertTrue(b.type().equals(java.util.Optional.of(ResourceLocation.parse("minecraft:wolf"))), "the type: " + b);
        helper.assertTrue(b.data().getString("variant").equals(variant) && b.data().getByte("CollarColor") == DyeColor.LIME.getId(), "the look: " + b.data());
        helper.assertTrue(Math.abs(p.getBbHeight() - EntityType.WOLF.getHeight()) < 1e-3, "the hitbox is " + p.getBbHeight());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void leavingTheBodyReturnsTheRaceForm(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        possess(p, helper.spawn(EntityType.ZOMBIE, 2, 2, 2));
        helper.assertTrue(body(p).active(), "setup: no body");
        PossessionSkill.turnSpiritual(IntrinsicSkills.POSSESSION.get().createDefaultInstance(), p, TensuraStorages.getExistenceFrom(p), 100);
        PossessionBodies.settle(p);
        helper.assertTrue(body(p).equals(PossessedBody.NONE), "the body outlived the spirit leaving it: " + body(p));
        float raceHeight = FormService.view(p).dims().map(d -> d.height()).orElse(p.getDefaultDimensions(Pose.STANDING).height());
        helper.assertTrue(Math.abs(p.getBbHeight() - raceHeight) < 1e-3, "the box is " + p.getBbHeight() + ", the race's " + raceHeight);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPossessionAnotherListenerRefusedKeepsNothing(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, 2, 2, 2);
        // the event fired, but the possession did not happen: the zombie is still there
        TensuraEntityEvents.POSSESSION_EVENT.invoker().possess(zombie, p);
        PossessionBodies.settle(p);
        helper.assertTrue(body(p).equals(PossessedBody.NONE), "a refused possession kept " + body(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBoneGolemStaysOnItsRoute(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        LivingEntity golem = (LivingEntity) helper.spawn(HumanEntityTypes.BONE_GOLEM.get(), 2, 2, 2);
        possess(p, golem);
        FormService.refresh(p);
        helper.assertTrue(body(p).equals(PossessedBody.NONE), "the golem was kept as a body: " + body(p));
        helper.assertTrue(FormService.view(p).form() == Form.HUMAN, "the golem is not the human form: " + FormService.view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSecondPossessionReplacesTheFirst(GameTestHelper helper) {
        ServerPlayer p = daemon(helper);
        possess(p, helper.spawn(EntityType.ZOMBIE, 2, 2, 2));
        possess(p, helper.spawn(EntityType.SPIDER, 3, 2, 3));
        helper.assertTrue(body(p).type().equals(java.util.Optional.of(ResourceLocation.parse("minecraft:spider"))), "the second body: " + body(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theBodyIsSyncedSavedAndNotKeptThroughDeath(GameTestHelper helper) throws ReflectiveOperationException {
        AttachmentType<?> type = RaceFormSaved.POSSESSED.get();
        Field sync = AttachmentType.class.getDeclaredField("syncHandler");
        sync.setAccessible(true);
        Field death = AttachmentType.class.getDeclaredField("copyOnDeath");
        death.setAccessible(true);
        helper.assertTrue(sync.get(type) != null, "trackers do not learn the body");
        helper.assertTrue(!death.getBoolean(type), "a respawned player is still in the mob");
        helper.succeed();
    }
}
