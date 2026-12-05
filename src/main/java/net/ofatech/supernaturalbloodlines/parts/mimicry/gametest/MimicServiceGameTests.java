package net.ofatech.supernaturalbloodlines.parts.mimicry.gametest;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.FormBox;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicRules.Assume;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryConfig;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MistShield;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.LooksHuman;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/** The server's judge of a held form: taking and ending it, the mist and the cooldown clock, the box, the traits, passing and kin. */
@PrefixGameTestTemplate(false)
public final class MimicServiceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String[] FORMS = {"minecraft:zombie", "minecraft:bat", "minecraft:iron_golem", "minecraft:villager", "minecraft:creeper"};

    private MimicServiceGameTests() {
    }

    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static void own(GameTestHelper helper, ServerPlayer p, String skillId) {
        var skill = SkillAPI.getSkillRegistry().get(ResourceLocation.parse(skillId));
        helper.assertTrue(skill != null && SkillOwners.grant(p, skill), skillId + " could not be granted");
    }

    /** A player who owns Predator and has every form but the last of {@link #FORMS} in the list. */
    private static ServerPlayer ready(GameTestHelper helper, boolean vulnerable) {
        ServerPlayer p = vulnerable ? TestPlayers.createVulnerable(helper) : TestPlayers.create(helper);
        own(helper, p, "tensura:predator");
        MimicBook b = MimicBook.NONE;
        for (int i = 0; i < FORMS.length - 1; i++) {
            b = b.withAbsorbed(key(FORMS[i]), 50).withAnalysed(key(FORMS[i]), 50);
        }
        p.setData(MimicSaved.BOOK, b);
        return p;
    }

    private static MimicState state(ServerPlayer p) {
        return p.getData(MimicSaved.STATE);
    }

    /** Pins when the mist last dissolved; 0 means never, so a time that would be 0 is moved one tick (the test world is only a few ticks old). */
    private static void setClock(ServerPlayer p, long mistEndedAt) {
        p.setData(MimicSaved.STATE, state(p).withShield(state(p).shield(), mistEndedAt));
    }

    private static long ago(ServerPlayer p, long ticks) {
        long at = p.level().getGameTime() - ticks;
        // 0 means "never", so a deadline that would be 0 moves one tick to the side that keeps the test's answer (inside the 400 tick cooldown or past it)
        return at == 0 ? (ticks < 400 ? 1 : -1) : at;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void assumeNeedsAListedForm(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        helper.assertTrue(MimicService.assume(p, key("minecraft:creeper")) == Assume.UNKNOWN, "a form that is not in the list was taken");
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "the refusal changed the view");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void assumeNeedsPredatorOrGluttony(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        p.setData(MimicSaved.BOOK, MimicBook.NONE.withAbsorbed(key("minecraft:zombie"), 5).withAnalysed(key("minecraft:zombie"), 5));
        helper.assertTrue(MimicService.assume(p, key("minecraft:zombie")) == Assume.NO_SKILL, "a player with no Predator took a form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void assumeSetsViewStateShieldAndBox(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        helper.assertTrue(MimicService.assume(p, key("minecraft:zombie")) == Assume.OK, "the first form was refused");
        MimicView v = p.getData(MimicSaved.VIEW);
        var type = EntityType.ZOMBIE.getDimensions();
        helper.assertTrue(v.form().equals(Optional.of(key("minecraft:zombie"))), "the view does not hold the form: " + v);
        helper.assertTrue(v.dims().equals(Optional.of(FormBox.of(type.width(), type.height(), type.eyeHeight(), false))), "the box is not the zombie's: " + v.dims());
        helper.assertTrue(!v.human(), "a zombie passes as human");
        helper.assertTrue(state(p).shield() == MimicryConfig.mistShield() && state(p).current().equals(v.form()) && state(p).last().equals(v.form()), "the state is not set: " + state(p));
        helper.assertTrue(p.getBbHeight() == type.height(), "the hitbox is not the zombie's: " + p.getBbHeight());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void returnRestoresTheOwnShape(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:bat"));
        helper.assertTrue(p.getBbHeight() == 0.9f, "the bat's height is not used: " + p.getBbHeight());
        MimicService.release(p);
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "the view stayed");
        helper.assertTrue(state(p).current().isEmpty() && state(p).shield() == 0, "the state stayed: " + state(p));
        helper.assertTrue(p.getBbHeight() == 1.8f, "the player's own height is not back: " + p.getBbHeight());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void cooldownRunsFromTheMistDissolvingToTheTick(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        MimicService.release(p);
        long now = p.level().getGameTime();
        helper.assertTrue(state(p).mistEndedAt() == now, "returning with the mist up did not start the cooldown: " + state(p));
        setClock(p, ago(p, 399));
        helper.assertTrue(MimicService.assume(p, key("minecraft:bat")) == Assume.COOLDOWN, "399 ticks after the mist is not still cooling down");
        setClock(p, ago(p, 400));
        helper.assertTrue(MimicService.assume(p, key("minecraft:bat")) == Assume.OK, "400 ticks after the mist is still cooling down");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void returningToOwnShapeIsNeverBlocked(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        MimicService.release(p);
        helper.assertTrue(MimicService.assume(p, key("minecraft:zombie")) == Assume.COOLDOWN, "setup: not cooling down");
        MimicService.release(p);
        helper.assertTrue(state(p).current().isEmpty(), "release did something odd");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void returnWithTheMistGoneKeepsTheOldCooldown(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        MistShield.soak(p, helper.getLevel().damageSources().generic(), 100f);
        long brokenAt = state(p).mistEndedAt();
        helper.assertTrue(brokenAt == p.level().getGameTime() && state(p).shield() == 0, "the broken mist did not start the clock: " + state(p));
        long earlier = ago(p, 50);
        setClock(p, earlier);
        MimicService.release(p);
        helper.assertTrue(state(p).mistEndedAt() == earlier, "returning later moved the clock: " + state(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void breakingTheShieldKeepsTheFormAndStartsTheCooldown(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        float rest = MistShield.soak(p, helper.getLevel().damageSources().generic(), 25f);
        helper.assertTrue(rest == 25f - (float) MimicryConfig.mistShield(), "the rest of the blow is " + rest);
        helper.assertTrue(p.getData(MimicSaved.VIEW).form().isPresent() && state(p).current().isPresent(), "the form left with the mist");
        helper.assertTrue(MimicService.assume(p, key("minecraft:bat")) == Assume.COOLDOWN, "a new form was taken the moment the mist dissolved");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shieldSoaksBeforeHealth(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        DamageSource hit = helper.getLevel().damageSources().generic();
        helper.assertTrue(MistShield.soak(p, hit, 4f) == 0f, "a blow smaller than the mist reached the player");
        helper.assertTrue(state(p).shield() == MimicryConfig.mistShield() - 4, "the shield is " + state(p).shield());
        helper.assertTrue(MistShield.soak(p, hit, 15f) == 15f - (float) (MimicryConfig.mistShield() - 4), "the overflow is wrong");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theVoidBypassesTheShield(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        float rest = MistShield.soak(p, helper.getLevel().damageSources().fellOutOfWorld(), 4f);
        helper.assertTrue(rest == 4f && state(p).shield() == MimicryConfig.mistShield(), "the void was soaked");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRealHitIsSoakedThroughTheEvent(GameTestHelper helper) {
        ServerPlayer p = ready(helper, true);
        MimicService.assume(p, key("minecraft:zombie"));
        float before = p.getHealth();
        p.hurt(helper.getLevel().damageSources().generic(), 4f);
        helper.assertTrue(p.getHealth() == before, "the hit reached health: " + p.getHealth());
        helper.assertTrue(state(p).shield() == MimicryConfig.mistShield() - 4, "the shield is " + state(p).shield());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void droppingTheSkillEndsTheForm(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        var skills = SkillAPI.getSkillsFrom(p);
        skills.getSkill(ResourceLocation.parse("tensura:predator")).ifPresent(skills::forgetSkill);
        MimicService.refresh(p);
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE) && state(p).current().isEmpty(), "the form outlived the skill: " + state(p));
        helper.assertTrue(p.getData(MimicSaved.BOOK).mimicable().size() == FORMS.length - 1, "the book was touched");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFormLeavingTheListEndsIt(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        p.setData(MimicSaved.BOOK, MimicBook.NONE);
        MimicService.refresh(p);
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE) && state(p).current().isEmpty(), "the form outlived its place in the list");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnknownEntityTypeEndsTheFormQuietly(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicKey gone = key("nosuchmod:thing");
        p.setData(MimicSaved.BOOK, MimicBook.NONE.withAbsorbed(gone, 5).withAnalysed(gone, 5));
        helper.assertTrue(MimicService.assume(p, gone) == Assume.UNKNOWN, "an entity type that is not registered was taken");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void deathEndsTheFormAndKeepsTheBook(GameTestHelper helper) {
        ServerPlayer old = ready(helper, false);
        MimicService.assume(old, key("minecraft:zombie"));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(old, false);
        helper.assertTrue(state(reborn).current().isEmpty() && state(reborn).shield() == 0, "a death kept the form: " + state(reborn));
        helper.assertTrue(state(reborn).last().equals(Optional.of(key("minecraft:zombie"))), "a death forgot the last form: " + state(reborn));
        helper.assertTrue(reborn.getData(MimicSaved.BOOK).equals(old.getData(MimicSaved.BOOK)), "a death changed the book");
        helper.assertTrue(reborn.getData(MimicSaved.VIEW).equals(MimicView.NONE), "a respawned player is not in their own shape");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOffSwitchEndsFormsAndRefusesNewOnes(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        MimicryConfig.override("enabled", false);
        try {
            helper.assertTrue(MimicService.assume(p, key("minecraft:bat")) == Assume.OFF, "a form was taken with the part off");
            MimicService.refresh(p);
            helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "the form outlived the off switch");
            helper.assertTrue(p.getData(MimicSaved.BOOK).mimicable().size() == FORMS.length - 1, "the off switch touched the book");
        } finally {
            MimicryConfig.override("enabled", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void smallFormIsLightAndHeavyOneResists(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        AttributeInstance fall = p.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        AttributeInstance knock = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        double fall0 = fall.getValue();
        double knock0 = knock.getValue();
        MimicService.assume(p, key("minecraft:bat"));
        helper.assertTrue(fall.getValue() == fall0 + 3.0 && knock.getValue() == knock0, "a bat is not light: fall " + fall.getValue() + " knock " + knock.getValue());
        MimicService.release(p);
        helper.assertTrue(fall.getValue() == fall0, "the light trait stayed after the return: " + fall.getValue());
        setClock(p, ago(p, 1000));
        MimicService.assume(p, key("minecraft:iron_golem"));
        helper.assertTrue(knock.getValue() == knock0 + 0.3 && fall.getValue() == fall0, "an iron golem is not heavy: fall " + fall.getValue() + " knock " + knock.getValue());
        MimicService.release(p);
        helper.assertTrue(knock.getValue() == knock0, "the heavy trait stayed: " + knock.getValue());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void traitsOffGivesNone(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicryConfig.override("traits", false);
        try {
            double fall0 = p.getAttribute(Attributes.SAFE_FALL_DISTANCE).getValue();
            MimicService.assume(p, key("minecraft:bat"));
            helper.assertTrue(p.getAttribute(Attributes.SAFE_FALL_DISTANCE).getValue() == fall0, "a trait was given with traits off");
        } finally {
            MimicryConfig.override("traits", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVillagerPassesAsHumanAndAZombieDoesNot(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:villager"));
        helper.assertTrue(p.getData(MimicSaved.VIEW).human(), "a villager does not pass as human");
        helper.assertTrue(LooksHuman.of(p, false), "a goblin as a villager does not look human");
        MimicService.release(p);
        setClock(p, 0);
        MimicService.assume(p, key("minecraft:zombie"));
        helper.assertTrue(!LooksHuman.of(p, true), "a human as a zombie still looks human");
        MimicService.release(p);
        helper.assertTrue(LooksHuman.of(p, true) && !LooksHuman.of(p, false), "with no form the race decides again");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void monstersIgnoreTheirOwnKind(GameTestHelper helper) {
        ServerPlayer p = ready(helper, false);
        MimicService.assume(p, key("minecraft:zombie"));
        Zombie stranger = EntityType.ZOMBIE.create(helper.getLevel());
        stranger.setTarget(p);
        helper.assertTrue(stranger.getTarget() == null, "a zombie targeted a player who is a zombie");
        Mob skeleton = EntityType.SKELETON.create(helper.getLevel());
        skeleton.setTarget(p);
        helper.assertTrue(skeleton.getTarget() == p, "a skeleton ignored a zombie it is not kin to");
        stranger.setLastHurtByMob(p);
        stranger.setTarget(p);
        helper.assertTrue(stranger.getTarget() == p, "a zombie the player hurt let it be");
        MimicryConfig.override("kin_ignore", false);
        try {
            Zombie another = EntityType.ZOMBIE.create(helper.getLevel());
            another.setTarget(p);
            helper.assertTrue(another.getTarget() == p, "kin_ignore off still protected the player");
        } finally {
            MimicryConfig.override("kin_ignore", null);
        }
        helper.succeed();
    }
}
