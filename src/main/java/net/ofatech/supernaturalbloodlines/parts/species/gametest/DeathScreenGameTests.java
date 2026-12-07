package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.death.FinalDeath;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;

/**
 * R740: which dying state every kind gets from a lethal blow, from the {@code /kill} command, from a plain {@code kill()} and from the void, and how each
 * way out of it ends. The vampire-faction kinds are in Vampirism's own dying state (its screen), the others in our {@link Downed}; never both.
 */
@PrefixGameTestTemplate(false)
public final class DeathScreenGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private DeathScreenGameTests() {
    }

    private enum Kind {
        VAMPIRE(Species.NONE, true, false),
        HERETIC(Species.HERETIC, true, false),
        AUGUSTINE(Species.AUGUSTINE, true, false),
        ORIGINAL(Species.ORIGINAL, true, false),
        GHOUL(Species.NONE, true, true),
        ORIGINAL_HYBRID(Species.ORIGINAL_HYBRID, false, false),
        HYBRID(Species.HYBRID, false, false),
        TRIBRID(Species.TRIBRID, false, false);

        final Species species;
        final boolean vampireFaction;
        final boolean ghoul;

        Kind(Species species, boolean vampireFaction, boolean ghoul) {
            this.species = species;
            this.vampireFaction = vampireFaction;
            this.ghoul = ghoul;
        }
    }

    private static ServerPlayer make(GameTestHelper helper, Kind k) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        if (k.vampireFaction) {
            VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1);
        }
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(k.species).ghoul(k.ghoul).build());
        return p;
    }

    private static void reset(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    private static boolean dbno(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).isDBNO();
    }

    private static Zombie zombie(GameTestHelper helper) {
        Zombie z = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        z.setNoAi(true);
        return z;
    }

    private static void call(ServerPlayer p, String method) {
        try {
            var vampire = VampirismAPI.vampirePlayer(p);
            vampire.getClass().getMethod(method).invoke(vampire);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void setDbnoTimer(ServerPlayer p, int ticks) {
        try {
            var vampire = VampirismAPI.vampirePlayer(p);
            var m = vampire.getClass().getDeclaredMethod("setDBNOTimer", int.class);
            m.setAccessible(true);
            m.invoke(vampire, ticks);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void command(GameTestHelper helper, ServerPlayer p, String command) {
        p.invulnerableTime = 0;
        var source = p.createCommandSourceStack().withPermission(2);
        helper.getLevel().getServer().getCommands().performPrefixedCommand(source, command);
    }

    /** Exactly the state this kind should be in: its own screen up and the other one down, alive. */
    private static void assertHeldBy(GameTestHelper helper, ServerPlayer p, Kind k, String what) {
        helper.assertTrue(!p.isDeadOrDying(), k + " died of " + what + " instead of going down, health " + p.getHealth());
        helper.assertTrue(dbno(p) == k.vampireFaction, k + ": Vampirism's dying state is " + dbno(p) + " after " + what);
        helper.assertTrue(Downed.isDowned(p) == !k.vampireFaction, k + ": our downed state is " + Downed.isDowned(p) + " after " + what);
    }

    private static void assertDead(GameTestHelper helper, ServerPlayer p, Kind k, String what) {
        helper.assertTrue(p.isDeadOrDying(), k + " survived " + what);
        helper.assertTrue(!Downed.isDowned(p), k + " was left downed after " + what);
    }

    // ---- a lethal blow ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLethalBlowPutsEveryKindInItsDyingState(GameTestHelper helper) {
        for (Kind k : Kind.values()) {
            ServerPlayer p = make(helper, k);
            try {
                p.hurt(helper.getLevel().damageSources().mobAttack(zombie(helper)), 1000f);
                assertHeldBy(helper, p, k, "a mob's blow");
            } finally {
                reset(p);
            }
        }
        helper.succeed();
    }

    /** The sun is not a blow Vampirism catches: a plain vampire dies of it, an Original and the kinds with our own state go down. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSunIsNotCaughtByVampirismButIsByTheOriginalAndTheHybrids(GameTestHelper helper) {
        var type = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("vampirism:sun_damage")));
        for (Kind k : Kind.values()) {
            ServerPlayer p = make(helper, k);
            try {
                p.hurt(new DamageSource(type), 1000f);
                boolean ours = k == Kind.ORIGINAL || !k.vampireFaction;
                if (ours) {
                    helper.assertTrue(!p.isDeadOrDying() && Downed.isDowned(p) && !dbno(p), k + " was not downed by the sun: dead " + p.isDeadOrDying() + ", downed " + Downed.isDowned(p));
                } else {
                    assertDead(helper, p, k, "the sun");
                }
            } finally {
                reset(p);
            }
        }
        helper.succeed();
    }

    // ---- /kill ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theKillCommandPutsEveryKindInItsDyingStateAndASecondOneFinishesThem(GameTestHelper helper) {
        for (Kind k : Kind.values()) {
            ServerPlayer p = make(helper, k);
            try {
                command(helper, p, "kill @s");
                assertHeldBy(helper, p, k, "/kill");
                command(helper, p, "kill @s");
                assertDead(helper, p, k, "a second /kill");
            } finally {
                reset(p);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainKillCallAndTheVoidStayFinalForEveryKind(GameTestHelper helper) {
        for (Kind k : Kind.values()) {
            ServerPlayer plain = make(helper, k);
            ServerPlayer inVoid = make(helper, k);
            try {
                plain.kill();
                assertDead(helper, plain, k, "kill()");
                inVoid.hurt(helper.getLevel().damageSources().fellOutOfWorld(), 1000f);
                assertDead(helper, inVoid, k, "the void");
            } finally {
                reset(plain);
                reset(inVoid);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theKillCommandOnAMortalStillKills(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        command(helper, p, "kill @s");
        helper.assertTrue(p.isDeadOrDying() && !Downed.isDowned(p) && !dbno(p), "a mortal did not die of /kill");
        helper.succeed();
    }

    // ---- Give up ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void giveUpKillsEveryKindAndNothingTakesItBack(GameTestHelper helper) {
        for (Kind k : Kind.values()) {
            ServerPlayer p = make(helper, k);
            List<Boolean> finalDeaths = new ArrayList<>();
            java.util.function.Consumer<LivingDeathEvent> spy = e -> {
                if (e.getEntity() == p) {
                    finalDeaths.add(FinalDeath.is(p));
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDeathEvent.class, spy);
            try {
                p.hurt(helper.getLevel().damageSources().mobAttack(zombie(helper)), 1000f);
                assertHeldBy(helper, p, k, "a mob's blow");
                finalDeaths.clear();
                if (k.vampireFaction) {
                    call(p, "giveUpDBNO"); // what Vampirism's own Give up button does
                } else {
                    Downed.giveUp(p);
                }
                assertDead(helper, p, k, "Give up");
                helper.assertTrue(!dbno(p), k + " kept Vampirism's dying state after Give up");
                helper.assertTrue(finalDeaths.size() == 1 && finalDeaths.get(0), k + ": the Give up death was not final for the savers: " + finalDeaths);
            } finally {
                NeoForge.EVENT_BUS.unregister(spy);
                reset(p);
            }
        }
        helper.succeed();
    }

    /** R741: white oak is final for an Original hybrid but an ordinary blow for a plain hybrid or tribrid; the line's own death is final for all of them. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void whiteOakIsAnOrdinaryBlowForAPlainHybridOnly(GameTestHelper helper) {
        for (Kind k : List.of(Kind.ORIGINAL_HYBRID, Kind.HYBRID, Kind.TRIBRID)) {
            ServerPlayer p = make(helper, k);
            ServerPlayer killer = TestPlayers.create(helper);
            killer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.ofatech.supernaturalbloodlines.parts.species.item.WhiteOak.STAKE.get()));
            try {
                LivingDeathEvent oak = new LivingDeathEvent(p, killer.damageSources().playerAttack(killer));
                NeoForge.EVENT_BUS.post(oak);
                helper.assertTrue(oak.isCanceled() == (k != Kind.ORIGINAL_HYBRID), k + ": white oak " + (oak.isCanceled() ? "was caught" : "was final"));
                helper.assertTrue(Downed.isDowned(p) == (k != Kind.ORIGINAL_HYBRID), k + ": downed " + Downed.isDowned(p) + " after white oak");
                Downed.clearForTest(p);
                LivingDeathEvent line = new LivingDeathEvent(p, p.damageSources().source(net.ofatech.supernaturalbloodlines.parts.species.line.LineDeath.DAMAGE_TYPE));
                NeoForge.EVENT_BUS.post(line);
                helper.assertTrue(!line.isCanceled() && !Downed.isDowned(p), k + ": the line's death was caught");
            } finally {
                reset(p);
            }
        }
        helper.succeed();
    }

    // ---- getting up ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void gettingUpLeavesNoStateBehind(GameTestHelper helper) {
        for (Kind k : Kind.values()) {
            ServerPlayer p = make(helper, k);
            try {
                p.hurt(helper.getLevel().damageSources().mobAttack(zombie(helper)), 1000f);
                assertHeldBy(helper, p, k, "a mob's blow");
                if (k.vampireFaction) {
                    setDbnoTimer(p, 0);
                    call(p, "tryResurrect"); // the Resurrect button of Vampirism's screen
                } else {
                    for (int i = 0; i < Downed.TICKS; i++) {
                        Downed.tick(p);
                    }
                }
                helper.assertTrue(!p.isDeadOrDying() && !dbno(p) && !Downed.isDowned(p), k + " did not get up cleanly: dead " + p.isDeadOrDying() + ", dbno " + dbno(p) + ", downed " + Downed.isDowned(p));
                helper.assertTrue(p.getHealth() > 0f, k + " got up with no health");
            } finally {
                reset(p);
            }
        }
        helper.succeed();
    }
}
