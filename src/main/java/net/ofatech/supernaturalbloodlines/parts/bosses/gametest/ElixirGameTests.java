package net.ofatech.supernaturalbloodlines.parts.bosses.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.function.Consumer;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.boss.RingProbe;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossItems;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.Venom;
import net.ofatech.supernaturalbloodlines.parts.species.item.WhiteOak;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineTestPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineDeath;

/** The Elixir (plan 17d, R168): a second life from any death but a line death, /kill and the end of an Original, and the Resurrection Ring first. */
@PrefixGameTestTemplate(false)
public final class ElixirGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String USED = "supernaturalbloodlines.boss.elixir.used";

    private ElixirGameTests() {
    }

    private static LineTestPlayer holder(GameTestHelper helper, int elixirs) {
        LineTestPlayer p = LineTestPlayer.create(helper);
        for (int i = 0; i < elixirs; i++) {
            p.getInventory().add(new ItemStack(BossItems.THE_ELIXIR.get()));
        }
        return p;
    }

    private static int elixirs(ServerPlayer p) {
        return p.getInventory().items.stream().filter(s -> s.is(BossItems.THE_ELIXIR.get())).mapToInt(ItemStack::getCount).sum();
    }

    /** Whether the Elixir (and nothing else) cancelled this death. */
    private static boolean saved(ServerPlayer p, DamageSource source) {
        LivingDeathEvent e = new LivingDeathEvent(p, source);
        NeoForge.EVENT_BUS.post(e);
        return e.isCanceled();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void itBringsTheHolderBackFromLavaOnceAtTheConfiguredShareOfHealth(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 1);
        helper.assertTrue(saved(p, helper.getLevel().damageSources().lava()), "the Elixir did not save from lava");
        helper.assertTrue(elixirs(p) == 0, "the Elixir was not spent");
        helper.assertTrue(Math.abs(p.getHealth() - p.getMaxHealth() * BossesConfig.elixirHealFraction()) < 0.01, "health is " + p.getHealth());
        helper.assertTrue(p.received(USED), "no word of it: " + p.heard());
        helper.assertTrue(!saved(p, helper.getLevel().damageSources().lava()), "a second death was saved with nothing left");
        helper.succeed();
    }

    /**
     * R206: the venom's last pulse is an ordinary death the Elixir takes back; the fallback kill must not undo the save (the Elixir cleared the venom).
     * Vanilla's invulnerability window would block that second blow by itself, so a mod that removes it is modelled: the window is zeroed right after the save.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void itSavesAVampireFromTheLastPulseOfTheVenom(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 1);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        Consumer<LivingDeathEvent> noIFrames = e -> {
            if (e.getEntity() == p && e.isCanceled()) {
                p.invulnerableTime = 0;
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, LivingDeathEvent.class, noIFrames);
        try {
            p.addEffect(new MobEffectInstance(SpeciesRegistries.HYBRID_VENOM, 1));
            Venom.pulse(p, 1);
            helper.assertTrue(!p.isDeadOrDying(), "the venom killed the holder of an Elixir");
            helper.assertTrue(elixirs(p) == 0 && p.received(USED), "the Elixir was not the one that saved them: " + elixirs(p));
            helper.assertTrue(!p.hasEffect(SpeciesRegistries.HYBRID_VENOM), "the venom outlived the Elixir");
            p.addEffect(new MobEffectInstance(SpeciesRegistries.HYBRID_VENOM, 1));
            Venom.pulse(p, 1);
            helper.assertTrue(p.isDeadOrDying(), "with the Elixir spent the venom did not kill");
        } finally {
            NeoForge.EVENT_BUS.unregister(noIFrames);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void itSpendsOnlyOneOfTwo(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 2);
        helper.assertTrue(saved(p, helper.getLevel().damageSources().fall()), "the Elixir did not save from a fall");
        helper.assertTrue(elixirs(p) == 1, "two Elixirs: " + elixirs(p) + " left, expected 1");
        helper.succeed();
    }

    /** Give up is final: a death the player chose is not one the Elixir takes back (the guard, and the whole way through the dying state). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void itDoesNotTakeBackAChosenDeath(GameTestHelper helper) {
        LineTestPlayer holder = holder(helper, 1);
        net.ofatech.supernaturalbloodlines.core.death.FinalDeath.run(holder, () ->
                helper.assertTrue(!saved(holder, helper.getLevel().damageSources().lava()), "the Elixir saved a chosen death"));
        helper.assertTrue(elixirs(holder) == 1, "the Elixir was spent on a chosen death");
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        p.getInventory().add(new ItemStack(BossItems.THE_ELIXIR.get()));
        try {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().vampireBloodUntil(helper.getLevel().getGameTime() + 1000).build());
            p.hurt(helper.getLevel().damageSources().lava(), 1000f);
            helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.original.Downed.isDyingForTurning(p), "setup: not dying");
            net.ofatech.supernaturalbloodlines.parts.species.original.Downed.giveUp(p);
            helper.assertTrue(p.isDeadOrDying() && elixirs(p) == 1, "Give up was taken back by the Elixir: dead " + p.isDeadOrDying() + ", elixirs " + elixirs(p));
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    /** A Ghoul whom Vampirism's dying state does not catch is taken by the turning before the Elixir is asked: the Elixir is not spent on a death that starts the turning. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGhoulVampirismDidNotCatchKeepsItsElixirToTheTurning(GameTestHelper helper) {
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        p.getInventory().add(new ItemStack(BossItems.THE_ELIXIR.get()));
        try {
            helper.assertTrue(de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().ghoul(true).vampireBloodUntil(helper.getLevel().getGameTime() + 1000).build());
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                    .getHolder(net.minecraft.resources.ResourceLocation.parse("vampirism:neonatal")).orElseThrow(), 1000)); // Vampirism puts no neonatal vampire in its dying state
            p.hurt(helper.getLevel().damageSources().lava(), 1000f);
            helper.assertTrue(!de.teamlapen.vampirism.api.VampirismAPI.vampirePlayer(p).isDBNO(), "setup: Vampirism caught the blow");
            helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.original.Downed.isDyingForTurning(p) && elixirs(p) == 1, "the Elixir was spent on a death the turning takes: dying "
                    + net.ofatech.supernaturalbloodlines.parts.species.original.Downed.isDyingForTurning(p) + ", elixirs " + elixirs(p));
        } finally {
            p.removeAllEffects();
            de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void itDoesNotSaveFromALineDeathOrTheKillCommand(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 1);
        helper.assertTrue(!saved(p, helper.getLevel().damageSources().source(LineDeath.DAMAGE_TYPE)), "the Elixir saved from a line death");
        helper.assertTrue(!saved(p, helper.getLevel().damageSources().genericKill()), "the Elixir saved from /kill");
        helper.assertTrue(elixirs(p) == 1, "the Elixir was spent on a death it does not save");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void itDoesNotKeepAnOriginalFromAWhiteOakEndButSavesAnotherFromTheSameBlow(GameTestHelper helper) {
        LineTestPlayer original = holder(helper, 1);
        LineTestPlayer human = holder(helper, 1);
        LineTestPlayer killer = LineTestPlayer.create(helper);
        try {
            BloodlineAccess.set(original, BloodlineState.NONE.toBuilder().species(Species.ORIGINAL).build());
            killer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(WhiteOak.STAKE.get()));
            DamageSource stake = killer.damageSources().playerAttack(killer);
            helper.assertTrue(!saved(original, stake), "the Elixir kept an Original from the white oak end that starts a line death");
            helper.assertTrue(elixirs(original) == 1, "the Elixir was spent on it");
            helper.assertTrue(saved(human, stake), "the Elixir did not save a human from a stake");
        } finally {
            BloodlineAccess.set(original, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void itDoesNotUndoATurningOrATransitionOrTheVoid(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        DamageSource mob = helper.getLevel().damageSources().lava();
        LineTestPlayer p = holder(helper, 1);
        try {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().vampireBloodUntil(now + 1000).build());
            saved(p, mob); // the turning stands them up (it cancels the death itself): the Elixir must not be what did it
            helper.assertTrue(elixirs(p) == 1 && !p.received(USED), "the Elixir undid the death that turns someone who drank vampire blood");
            helper.assertTrue(net.ofatech.supernaturalbloodlines.parts.species.original.Downed.isDyingForTurning(p), "the turning did not start");
            net.ofatech.supernaturalbloodlines.parts.species.original.Downed.clearForTest(p);
            p.setHealth(p.getMaxHealth());
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().vampireBloodUntil(Math.max(1, now - 1)).build());
            helper.assertTrue(saved(p, mob), "an old, ended vampire blood window kept the Elixir from working");
            p.getInventory().add(new ItemStack(BossItems.THE_ELIXIR.get()));
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().inTransition(true).unstable(true).build());
            helper.assertTrue(!saved(p, mob), "the Elixir undid an unstable hybrid transition");
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().inTransition(true).unstable(false).build());
            helper.assertTrue(saved(p, mob), "a steady transition kept the Elixir from working");
            p.getInventory().add(new ItemStack(BossItems.THE_ELIXIR.get()));
            BloodlineAccess.set(p, BloodlineState.NONE);
            if (net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries.ORIGINAL_BLOOD_EFFECT.isBound()) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries.ORIGINAL_BLOOD_EFFECT, 1000));
                helper.assertTrue(!saved(p, mob), "the Elixir undid a death with Original blood in the veins");
                p.removeAllEffects();
            }
            helper.assertTrue(!saved(p, helper.getLevel().damageSources().fellOutOfWorld()), "the Elixir rescued someone from the void, to drop them again");
            helper.assertTrue(elixirs(p) >= 1, "an Elixir was spent on a death it does not save");
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDeathTheResurrectionRingWouldSaveIsLeftToTheRing(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 1);
        try {
            RingProbe.pin((who, source) -> true);
            helper.assertTrue(!saved(p, helper.getLevel().damageSources().lava()), "the Elixir went before the ring");
            helper.assertTrue(elixirs(p) == 1, "the Elixir was spent although the ring would save");
            RingProbe.pin((who, source) -> false);
            helper.assertTrue(saved(p, helper.getLevel().damageSources().lava()), "with no ring the Elixir did not save");
        } finally {
            RingProbe.pin(null);
        }
        helper.succeed();
    }

    @SuppressWarnings("unchecked")
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRealResurrectionRingGoesBeforeTheElixirAndTheElixirTakesOverWhenTheRingIsEmpty(GameTestHelper helper) {
        if (!net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("artifacts")) {
            helper.succeed(); // no ring in this run
            return;
        }
        ServerPlayer victim = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        net.minecraft.world.entity.Mob vampire = helper.spawnWithNoFreeWill(
                (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(
                        net.minecraft.resources.ResourceLocation.parse("vampirism:vampire")), new net.minecraft.core.BlockPos(1, 1, 1));
        ItemStack ring = new ItemStack(net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems.RESURRECTION_RING.get());
        ring.set(net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems.CHARGES.get(), 1);
        ring.set(net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems.BOUND_TO.get(), victim.getUUID());
        victim.getInventory().items.set(5, ring);
        victim.getInventory().items.set(6, new ItemStack(BossItems.THE_ELIXIR.get()));
        victim.invulnerableTime = 0;
        victim.hurt(victim.damageSources().mobAttack(vampire), 1000f);
        helper.assertTrue(victim.isAlive() && elixirs(victim) == 1, "the ring did not go first: alive " + victim.isAlive() + ", Elixirs " + elixirs(victim));
        helper.assertTrue(ring.getOrDefault(net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems.CHARGES.get(), -1) == 0, "the ring was not spent");
        victim.invulnerableTime = 0;
        victim.setHealth(victim.getMaxHealth());
        victim.hurt(victim.damageSources().mobAttack(vampire), 1000f);
        helper.assertTrue(victim.isAlive() && elixirs(victim) == 0, "with the ring empty the Elixir did not take over: alive " + victim.isAlive() + ", Elixirs " + elixirs(victim));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withoutAnElixirNothingIsSaved(GameTestHelper helper) {
        LineTestPlayer p = holder(helper, 0);
        helper.assertTrue(!saved(p, helper.getLevel().damageSources().lava()), "something saved a player with no Elixir");
        helper.succeed();
    }
}