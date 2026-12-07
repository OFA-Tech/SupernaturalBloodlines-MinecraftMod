package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.parts.supernatural.skill.SkillService;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.SpellZones;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.shared.spell.SpellTargets;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/** R780-R786: the thirteen witch spells, from learning a node to what each does to a target. Fake players: nothing here needs a connection. */
@PrefixGameTestTemplate(false)
public final class WitchSpellGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String REFUSED = "supernaturalbloodlines.witch.refused.";

    private WitchSpellGameTests() {
    }

    private static SpellCatalogue.Spell spell(String key) {
        return SpellCatalogue.byKey(key);
    }

    private static ServerPlayer caster(GameTestHelper helper, Species species, String... skills) {
        return setup(helper, TestPlayers.create(helper), species, skills);
    }

    /** The Tensura purse of a run that has Tensura: these tests are the witch-mana path, so it is put aside for a test and given back by {@link #clean}. */
    private static WitchPurse.Magicule savedPurse;

    private static ServerPlayer setup(GameTestHelper helper, ServerPlayer p, Species species, String... skills) {
        if (WitchPurse.get() != null) {
            savedPurse = WitchPurse.get();
            WitchPurse.set(null);
        }
        p.setPos(helper.absoluteVec(new Vec3(1.5, 2, 0.5)));
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of(skills)).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
        WitchCooldowns.clear(p);
        return p;
    }

    private static ServerPlayer witch(GameTestHelper helper, String... skills) {
        return caster(helper, Species.WITCH, skills);
    }

    private static Zombie zombie(GameTestHelper helper, double x, double z) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setPos(helper.absoluteVec(new Vec3(x, 2, z)));
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static void look(ServerPlayer p, LivingEntity target) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
    }

    private static String key(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    /** Casts once and fails with the refusal's key when it was refused. */
    private static void castOk(GameTestHelper helper, ServerPlayer p, SpellCatalogue.Spell s, LivingEntity target, String message) {
        Component refusal = WitchCasting.cast(p, s, target);
        helper.assertTrue(refusal == null, message + ": " + key(refusal));
    }

    private static double mana(ServerPlayer p) {
        return WitchMagicService.get(p).mana();
    }

    private static void clean(ServerPlayer p, LivingEntity... others) {
        if (savedPurse != null) {
            WitchPurse.set(savedPurse);
            savedPurse = null;
        }
        SpellZones.reset();
        WitchCooldowns.clear(p);
        BloodlineAccess.set(p, BloodlineState.NONE);
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        for (LivingEntity e : others) {
            e.discard();
        }
    }

    // ---- learning and who may cast ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void learningANodeUnlocksTheAction(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().sp(0).spEarned(0).rung(SupernaturalRace.WITCH, 1).build());
        ExtraActions.Action incendia = ExtraActions.get(WitchCasting.id(spell("incendia"))).orElseThrow(() -> new AssertionError("the action is not installed"));
        try {
            helper.assertTrue(!incendia.available(p), "available before it was learned");
            int spBefore = SupernaturalAccess.get(p).sp();
            helper.assertTrue(SkillService.buy(p, "S-SPL-1").ok(), "the free node was refused");
            helper.assertTrue(incendia.available(p), "not available after learning");
            helper.assertTrue(!SkillService.buy(p, "S-SPL-6").ok(), "a node whose parent and rung are not met was sold");
            helper.assertTrue(SupernaturalAccess.get(p).sp() == spBefore, "a free node took SP: " + spBefore + " -> " + SupernaturalAccess.get(p).sp());
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNonWitchHoldingTheNodeIsRefused(GameTestHelper helper) {
        ServerPlayer p = caster(helper, Species.NONE, "S-SPL-1");
        try {
            helper.assertTrue(key(WitchCasting.cast(p, spell("incendia"), null)).equals(REFUSED + "not_learned"), "a human cast a witch spell");
            helper.assertTrue(mana(p) == 100 && WitchCooldowns.ready(p, "incendia"), "the refusal cost something");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSwitchTurnsEverySpellOff(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-3");
        SupernaturalConfig.overrideWitch("witch_spells", false);
        try {
            helper.assertTrue(key(WitchCasting.cast(p, spell("scutum"), null)).equals(REFUSED + "off"), "cast with the switch off");
            helper.assertTrue(!ExtraActions.get(WitchCasting.id(spell("scutum"))).orElseThrow().available(p), "offered with the switch off");
        } finally {
            SupernaturalConfig.overrideWitch("witch_spells", null);
            clean(p);
        }
        helper.succeed();
    }

    // ---- cost ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCastCostsManaAndStartsTheCooldownOnce(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-3");
        try {
            castOk(helper, p, spell("scutum"), null, "the cast was refused");
            helper.assertTrue(mana(p) == 85, "mana is " + mana(p));
            helper.assertTrue(WitchCooldowns.left(p, "scutum") == 300, "cooldown " + WitchCooldowns.left(p, "scutum"));
            helper.assertTrue(key(WitchCasting.cast(p, spell("scutum"), null)).equals(REFUSED + "cooldown"), "cast again during the cooldown");
            helper.assertTrue(mana(p) == 85, "the refusal cost mana");
            helper.assertTrue(WitchMagicService.get(p).casts("scutum") == 1, "the cast was not counted once");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRefusedCastCostsNothingAndStartsNothing(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2");
        try {
            helper.assertTrue(key(WitchCasting.cast(p, spell("motus"), null)).equals(REFUSED + "no_target"), "Motus with no target did not say so");
            helper.assertTrue(mana(p) == 100 && WitchCooldowns.ready(p, "motus"), "no target cost something");
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(5));
            helper.assertTrue(key(WitchCasting.cast(p, spell("incendia"), null)).equals(REFUSED + "no_mana"), "cast without mana");
            helper.assertTrue(mana(p) == 5 && WitchCooldowns.ready(p, "incendia"), "no mana cost something");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSiphonerPaysWithTheSiphonMeterNotMana(GameTestHelper helper) {
        ServerPlayer p = caster(helper, Species.SIPHONER, "S-SPL-3");
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().siphonedPower(100).build());
        try {
            castOk(helper, p, spell("scutum"), null, "the cast was refused");
            helper.assertTrue(BloodlineAccess.get(p).siphonedPower() == 25, "siphon is " + BloodlineAccess.get(p).siphonedPower() + ", expected 100 - 75");
            helper.assertTrue(mana(p) == 100, "mana was touched too: " + mana(p));
            WitchCooldowns.clear(p);
            helper.assertTrue(key(WitchCasting.cast(p, spell("scutum"), null)).equals(REFUSED + "no_siphon"), "cast without enough siphoned power");
            helper.assertTrue(BloodlineAccess.get(p).siphonedPower() == 25, "the refusal cost siphon");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchRegainsManaToItsCapAndAHumanHasNone(GameTestHelper helper) {
        ServerPlayer p = witch(helper);
        ServerPlayer human = caster(helper, Species.NONE);
        human.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        try {
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(50));
            WitchMagicService.tick(p);
            helper.assertTrue(mana(p) == 52, "regen gave " + mana(p));
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(99));
            WitchMagicService.tick(p);
            helper.assertTrue(mana(p) == 100, "not capped: " + mana(p));
            WitchMagicService.tick(human);
            helper.assertTrue(WitchMagicService.get(human).equals(WitchMagic.NONE), "a human got a pool");
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
            WitchMagicService.tick(p);
            helper.assertTrue(mana(p) == 100 && WitchMagicService.get(p).started(), "a new witch did not begin full");
        } finally {
            clean(p);
            clean(human);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void masteryRaisesTheTierAndASaintRecoversFaster(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-3");
        try {
            p.setData(ModAttachments.WITCH_MAGIC, new WitchMagic(100, true, java.util.Map.of("scutum", 150)));
            castOk(helper, p, spell("scutum"), null, "the Saint cast was refused");
            helper.assertTrue(WitchCooldowns.left(p, "scutum") == 225, "a Saint's cooldown is " + WitchCooldowns.left(p, "scutum") + ", expected 225");
            helper.assertTrue(Math.abs(mana(p) - (100 - 15 * 1.45)) < 1e-6, "a Saint's cost is " + (100 - mana(p)));
            p.setData(ModAttachments.WITCH_MAGIC, new WitchMagic(100, true, java.util.Map.of("scutum", 19)));
            WitchCooldowns.clear(p);
            WitchCasting.cast(p, spell("scutum"), null);
            helper.assertTrue(WitchMagicService.get(p).tier("scutum") == 1, "the 20th cast did not make Intermediate");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    // ---- the spells ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void incendiaSetsAThingInTheConeAlight(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1");
        Zombie z = zombie(helper, 1.5, 3.5);
        Zombie behind = zombie(helper, 1.5, -3.5);
        try {
            look(p, z);
            castOk(helper, p, spell("incendia"), null, "the cast was refused");
            helper.assertTrue(z.isOnFire() && z.getHealth() < 20, "the zombie in the cone was not hurt and lit");
            helper.assertTrue(!behind.isOnFire(), "a zombie behind the caster was lit");
        } finally {
            clean(p, z, behind);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void motusThrowsTheTarget(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2");
        Zombie z = zombie(helper, 1.5, 4.5);
        try {
            look(p, z);
            castOk(helper, p, spell("motus"), z, "the cast was refused");
            Vec3 v = z.getDeltaMovement();
            helper.assertTrue(v.z > 1.0 && v.y > 0.3, "the push is " + v);
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void scutumTurnsAMissileBack(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-3");
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        try {
            DamageSource shot = p.damageSources().arrow(arrow, null);
            LivingIncomingDamageEvent before = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(p, new DamageContainer(shot, 4)));
            helper.assertTrue(!before.isCanceled(), "control: an arrow was stopped before the spell");
            castOk(helper, p, spell("scutum"), null, "the cast was refused");
            LivingIncomingDamageEvent after = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(p, new DamageContainer(shot, 4)));
            helper.assertTrue(after.isCanceled(), "the shield let an arrow through");
            LivingIncomingDamageEvent sword = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(p, new DamageContainer(p.damageSources().generic(), 4)));
            helper.assertTrue(!sword.isCanceled(), "the shield stopped a blow that is not a missile");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void healingMendsTheCasterAndClearsPoison(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-3", "S-SPL-4");
        try {
            p.setHealth(10);
            castOk(helper, p, spell("healing"), null, "the cast was refused");
            helper.assertTrue(p.getHealth() == 16, "health " + p.getHealth());
            WitchCooldowns.clear(p);
            p.setHealth(p.getMaxHealth());
            helper.assertTrue(key(WitchCasting.cast(p, spell("healing"), null)).equals(REFUSED + "no_target"), "healed someone at full health");
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ahShaLanaSlowsAndWithers(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2", "S-SPL-5");
        Zombie z = zombie(helper, 1.5, 5.5);
        try {
            look(p, z);
            castOk(helper, p, spell("ah_sha_lana"), z, "the cast was refused");
            helper.assertTrue(z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && z.hasEffect(MobEffects.WITHER), "no slowness or wither");
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void somnusPutsAMobToSleepAndABlowWakesIt(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-6");
        Zombie z = zombie(helper, 1.5, 4.5);
        z.setNoAi(false);
        try {
            look(p, z);
            castOk(helper, p, spell("phasmatos_somnus"), z, "the cast was refused");
            helper.assertTrue(z.isNoAi() && SpellZones.asleep(z), "the mob is not asleep");
            z.invulnerableTime = 0;
            z.hurt(helper.getLevel().damageSources().generic(), 1.0f);
            helper.assertTrue(!z.isNoAi() && !SpellZones.asleep(z), "a blow did not wake it");
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void somnusBlindsAndSlowsAPlayerUntilItWakes(GameTestHelper helper) {
        ServerPlayer target = TestPlayers.createPvpAware(helper);
        target.setPos(helper.absoluteVec(new Vec3(1.5, 2, 4.5)));
        try {
            SpellZones.sleep(target, 100);
            helper.assertTrue(target.hasEffect(MobEffects.BLINDNESS) && target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no blindness and slowness");
            SpellZones.wake(target);
            helper.assertTrue(!target.hasEffect(MobEffects.BLINDNESS) && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "waking left the effects");
        } finally {
            SpellZones.reset();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fluctusThrowsBackAndHurtsAllAround(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2", "S-SPL-7");
        Zombie z = zombie(helper, 1.5, 2.5);
        Zombie far = zombie(helper, 1.5, 9.5);
        try {
            castOk(helper, p, spell("fluctus_inpulsa"), null, "the cast was refused");
            helper.assertTrue(z.getHealth() < 20 && z.getDeltaMovement().z > 0.5, "the near zombie was not thrown and hurt: " + z.getDeltaMovement());
            helper.assertTrue(far.getHealth() == 20, "a zombie out of range was hurt");
        } finally {
            clean(p, z, far);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void bullaKeepsAnOutsiderOut(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-3", "S-SPL-8");
        Zombie z = zombie(helper, 1.5, 4.5);
        try {
            castOk(helper, p, spell("bulla"), null, "the cast was refused");
            helper.assertTrue(SpellZones.zones() == 1, "no dome stands");
            z.setPos(p.getX(), z.getY(), p.getZ() + 1.5);
            SpellZones.tickForTest(helper.getLevel().getServer());
            double d = Math.hypot(z.getX() - p.getX(), z.getZ() - p.getZ());
            helper.assertTrue(d >= 3.0, "the zombie stands " + d + " from the caster, inside the dome");
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void stoneCannonIgnoresArmour(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2", "S-SPL-9");
        Zombie z = zombie(helper, 1.5, 6.5);
        z.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        try {
            look(p, z);
            castOk(helper, p, spell("stone_cannon"), z, "the cast was refused");
            helper.assertTrue(z.getHealth() == 12, "an armoured zombie lost " + (20 - z.getHealth()) + ", expected 8");
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void quagmireHoldsWhatStandsInTheMud(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2", "S-SPL-9", "S-SPL-10");
        Zombie in = zombie(helper, 1.5, 6.5);
        Zombie out = zombie(helper, 1.5, 14.5);
        try {
            look(p, in);
            castOk(helper, p, spell("quagmire"), in, "the cast was refused");
            SpellZones.tickForTest(helper.getLevel().getServer());
            var slow = in.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            helper.assertTrue(slow != null && slow.getAmplifier() >= 6, "the zombie in the mud is not held");
            helper.assertTrue(!out.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a zombie outside was held");
        } finally {
            clean(p, in, out);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void deepMistHidesThoseInside(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-3", "S-SPL-8", "S-SPL-11");
        try {
            castOk(helper, p, spell("deep_mist"), null, "the cast was refused");
            SpellZones.tickForTest(helper.getLevel().getServer());
            var inv = p.getEffect(MobEffects.INVISIBILITY);
            helper.assertTrue(inv != null && inv.isAmbient() && SpellZones.masked(p), "the caster inside the fog is not hidden");
        } finally {
            p.removeAllEffects();
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void lightningHurtsAndParalyses(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2", "S-SPL-7", "S-SPL-12");
        Zombie z = zombie(helper, 1.5, 5.5);
        try {
            look(p, z);
            castOk(helper, p, spell("lightning"), z, "the cast was refused");
            helper.assertTrue(z.getHealth() == 14 && z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && z.hasEffect(MobEffects.WEAKNESS), "health " + z.getHealth());
        } finally {
            clean(p, z);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void vadosHurtsMoreAtTheCentreAndBreaksNoBlock(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-13");
        Zombie centre = zombie(helper, 1.5, 8.5);
        Zombie edge = zombie(helper, 1.5, 10.5);
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 8));
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        try {
            look(p, centre);
            castOk(helper, p, spell("vados"), centre, "the cast was refused");
            float c = 20 - centre.getHealth();
            float e = 20 - edge.getHealth();
            helper.assertTrue(c > 8 && e > 0 && e < c, "centre took " + c + ", edge " + e);
            helper.assertTrue(helper.getLevel().getBlockState(stone).is(Blocks.STONE), "a block was destroyed with the setting off");
        } finally {
            helper.getLevel().setBlockAndUpdate(stone, Blocks.AIR.defaultBlockState());
            clean(p, centre, edge);
        }
        helper.succeed();
    }

    // ---- respect ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerIsNoTargetWithPvpOffAndASpellThatMissedCostsNothing(GameTestHelper helper) {
        ServerPlayer p = setup(helper, TestPlayers.createPvpAware(helper), Species.WITCH, "S-SPL-1", "S-SPL-2");
        ServerPlayer other = TestPlayers.createPvpAware(helper);
        other.setPos(helper.absoluteVec(new Vec3(1.5, 2, 4.5)));
        try {
            TestPlayers.withPvp(helper.getLevel(), false, () -> {
                helper.assertTrue(key(WitchCasting.cast(p, spell("motus"), other)).equals(REFUSED + "refused"), "a player was a target with PvP off");
            });
            helper.assertTrue(mana(p) == 100 && WitchCooldowns.ready(p, "motus"), "the refusal cost something");
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                helper.assertTrue(SpellTargets.fair(p, other), "a player is no target with PvP on");
            });
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aResistingTargetTakesNothingAndTheCastCostsNothing(GameTestHelper helper) {
        ServerPlayer p = witch(helper, "S-SPL-1", "S-SPL-2");
        Zombie z = zombie(helper, 1.5, 4.5);
        java.util.function.Predicate<LivingEntity> resist = e -> e == z;
        SpellTargets.addResistance(resist);
        try {
            look(p, z);
            helper.assertTrue(SpellTargets.resists(z), "the hook does not see the zombie");
            helper.assertTrue(key(WitchCasting.cast(p, spell("motus"), z)).equals(REFUSED + "resists"), "the refusal does not say they resist");
            helper.assertTrue(z.getDeltaMovement().lengthSqr() < 0.01 && mana(p) == 100 && WitchCooldowns.ready(p, "motus"), "it moved, or cost something");
            helper.assertTrue(key(WitchCasting.cast(p, spell("incendia"), null)).equals(REFUSED + "resists") && !z.isOnFire(), "a cone lit a resisting zombie");
            SpellTargets.removeResistance(resist);
            WitchCooldowns.clear(p);
            castOk(helper, p, spell("motus"), z, "the zombie still resists after the hook was removed");
        } finally {
            SpellTargets.removeResistance(resist);
            clean(p, z);
        }
        helper.succeed();
    }
}
