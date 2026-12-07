package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionHandler;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;

/** What a werewolf gets from a stamped bottle (R210). Needs Werewolves. {@code hybrid_transition_blood} is pinned to its default wherever a test depends on it. */
@PrefixGameTestTemplate(false)
public final class BloodBottleWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final UUID MIKAEL = NpcOriginal.MIKAEL.uuid();
    private static final UUID KLAUS = NpcOriginal.KLAUS.uuid();

    private BloodBottleWerewolfGameTests() {
    }

    private static RecordingPlayer wolf(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    private static ItemStack bottle(BloodKind kind, UUID id) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle")));
        BloodStamp.write(s, new BloodSource(id, "Source", false, kind));
        return s;
    }

    private static boolean click(ServerPlayer p) {
        var click = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        NeoForge.EVENT_BUS.post(click);
        return click.isCanceled() && click.getCancellationResult().consumesAction();
    }

    private static void reset(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    private static void inTransition(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().inTransition(true).transitionTicksLeft(5000).build());
    }

    /** A venomed werewolf who drinks a hybrid-kind bottle loses the venom and is told so, whatever the main effect says; a common kind keeps it. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVenomedWerewolfIsToldWhenAHybridKindBottleCuresIt(GameTestHelper helper) {
        RecordingPlayer cured = wolf(helper);
        RecordingPlayer kept = wolf(helper);
        RecordingPlayer ruined = wolf(helper);
        try {
            for (RecordingPlayer p : java.util.List.of(cured, kept, ruined)) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(SpeciesRegistries.HYBRID_VENOM, 6000));
            }
            inTransition(ruined);
            cured.setItemInHand(InteractionHand.MAIN_HAND, bottle(BloodKind.HYBRID, UUID.randomUUID()));
            kept.setItemInHand(InteractionHand.MAIN_HAND, bottle(BloodKind.COMMON_VAMPIRE, UUID.randomUUID()));
            ruined.setItemInHand(InteractionHand.MAIN_HAND, bottle(BloodKind.HYBRID, UUID.randomUUID()));
            helper.assertTrue(click(cured) && click(kept) && click(ruined), "a bottle was not drunk");
            helper.assertTrue(!cured.hasEffect(SpeciesRegistries.HYBRID_VENOM) && cured.receivedOnActionBar(BloodBottles.CURED) && cured.countInChat(BloodBottles.CURED) == 1, "the venom went silently: " + cured.heard());
            helper.assertTrue(!cured.receivedOnActionBar(BloodBottles.NO_EFFECT) && cured.countInChat(BloodBottles.NO_EFFECT) == 0, "the cured wolf also heard it does nothing: " + cured.heard());
            helper.assertTrue(kept.hasEffect(SpeciesRegistries.HYBRID_VENOM) && !kept.receivedOnActionBar(BloodBottles.CURED) && kept.receivedOnActionBar(BloodBottles.NO_EFFECT) && kept.countInChat(BloodBottles.NO_EFFECT) == 1, "a common bottle cured, or its line is not in both places: " + kept.heard());
            helper.assertTrue(!ruined.hasEffect(SpeciesRegistries.HYBRID_VENOM) && ruined.receivedOnActionBar(BloodBottles.CURED) && BloodlineAccess.get(ruined).unstable(), "an in-transition werewolf: " + ruined.heard());
        } finally {
            for (RecordingPlayer p : java.util.List.of(cured, kept, ruined)) {
                p.removeAllEffects();
                reset(p);
                VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            }
        }
        helper.succeed();
    }

    /** R475: Klaus's Sire's Blood is drunk by a werewolf exactly as his Vampire Blood: the transition starts in his line when the werewolf dies. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfDrinksKlausesSiresBloodDiesAndIsInTheHybridTransition(GameTestHelper helper) {
        for (boolean anyOriginal : new boolean[] {false, true}) {
            ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
            SpeciesConfig.overrideTransitionBloodAnyOriginal(anyOriginal);
            try {
                helper.assertTrue(SiresBloodDrinkGameTests.drink(helper, p, net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem.of(KLAUS, "Klaus")),
                        "the drink did not start, any_original=" + anyOriginal);
                helper.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle was not used up");
                helper.assertTrue(p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && KLAUS.equals(p.getData(SpeciesRegistries.BLOOD_SOURCE)), "the drinker is not marked with Klaus's blood");
                p.hurt(helper.getLevel().damageSources().generic(), 1000f);
                BloodlineState s = BloodlineAccess.get(p);
                helper.assertTrue(s.inTransition() && KLAUS.equals(s.pendingSire()), "no transition in Klaus's line, any_original=" + anyOriginal + ": " + s);
            } finally {
                SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
                BloodlineAccess.set(p, BloodlineState.NONE);
            }
        }
        helper.succeed();
    }

    /**
     * The hybrid transition is silent in the owner's game: the save held the transition and Klaus as the pending sire, and the player believed nothing had
     * happened. A werewolf is told at the drink that dying with it starts a change, and told at the death that the change has begun and what ends it.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfIsToldWhatTheBloodDoesAtTheDrinkAndThatTheChangeBeganAtTheDeath(GameTestHelper helper) {
        var p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createTalkingDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        try {
            helper.assertTrue(SiresBloodDrinkGameTests.drink(helper, p, net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem.of(KLAUS, "Klaus")), "the drink did not start");
            helper.assertTrue(p.heardAnywhere("supernaturalbloodlines.blood.drunk_transition") && !p.heardAnywhere("supernaturalbloodlines.blood.drunk"),
                    "the drink did not say what dying with it does: " + p.heard());
            helper.assertTrue(!p.heardAnywhere("supernaturalbloodlines.transition.started"), "told the change began before any death");
            p.kill();
            helper.assertTrue(BloodlineAccess.get(p).inTransition(), "no transition: " + BloodlineAccess.get(p));
            helper.assertTrue(p.chatKeys().stream().filter("supernaturalbloodlines.transition.started"::equals).count() == 1,
                    "the player was not told once that the change began: " + p.heard());
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfDrinksAStampedCommonBottleForNothing(GameTestHelper helper) {
        RecordingPlayer p = wolf(helper);
        try {
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle(BloodKind.COMMON_VAMPIRE, UUID.randomUUID()));
            helper.assertTrue(click(p) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle was not drunk");
            helper.assertTrue(p.receivedOnActionBar(BloodBottles.NO_EFFECT), "the werewolf was not told it did nothing");
            helper.assertTrue(!p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && BloodlineAccess.get(p).equals(BloodlineState.NONE), "it did something");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:vampire_blood_bottle"))));
            helper.assertTrue(click(p) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "an unstamped bottle is not the same as a common one");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfDrinksOriginalBloodOnlyWhenItStartsTheTransition(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        RecordingPlayer plain = wolf(helper);
        RecordingPlayer hybrid = wolf(helper);
        try {
            ItemStack plainOriginal = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
            BloodStamp.write(plainOriginal, new BloodSource(MIKAEL, "Mikael", false, BloodKind.ORIGINAL));
            plain.setItemInHand(InteractionHand.MAIN_HAND, plainOriginal);
            helper.assertTrue(plainOriginal.use(helper.getLevel(), plain, InteractionHand.MAIN_HAND).getResult().consumesAction(), "a plain Original's blood was kept (a free test of the kind)");
            plain.setItemInHand(InteractionHand.MAIN_HAND, plainOriginal.finishUsingItem(helper.getLevel(), plain));
            helper.assertTrue(plain.getMainHandItem().is(Items.GLASS_BOTTLE) && plain.receivedOnActionBar(BloodBottles.NO_EFFECT) && !plain.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT),
                    "the bottle was not used up for nothing: " + plain.heard());

            ItemStack originalHybrid = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
            BloodStamp.write(originalHybrid, new BloodSource(KLAUS, "Klaus", true, BloodKind.ORIGINAL_HYBRID));
            hybrid.setItemInHand(InteractionHand.MAIN_HAND, originalHybrid);
            helper.assertTrue(originalHybrid.use(helper.getLevel(), hybrid, InteractionHand.MAIN_HAND).getResult().consumesAction(), "an Original hybrid's blood was refused");
            hybrid.setItemInHand(InteractionHand.MAIN_HAND, originalHybrid.finishUsingItem(helper.getLevel(), hybrid));
            helper.assertTrue(hybrid.getMainHandItem().is(Items.GLASS_BOTTLE) && KLAUS.equals(hybrid.getData(SpeciesRegistries.BLOOD_SOURCE)), "the blood was not drunk");
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            reset(plain);
            reset(hybrid);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfUsesUpAnOriginalKindVampirismBottleThatDoesNotStartTheTransitionForNothing(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        RecordingPlayer p = wolf(helper);
        try {
            ItemStack plainOriginal = bottle(BloodKind.ORIGINAL, MIKAEL);
            p.setItemInHand(InteractionHand.MAIN_HAND, plainOriginal);
            helper.assertTrue(click(p) && p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle was kept (a free test of the kind)");
            helper.assertTrue(p.receivedOnActionBar(BloodBottles.NO_EFFECT), "the werewolf was not told it did nothing: " + p.heard());
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            reset(p);
        }
        helper.succeed();
    }

    /** The bottle that saves a transition and the one that ruins it look alike ("Strange blood"); the rules tell them apart. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfInTransitionIsSavedByAnAcceptedOriginalAndRuinedByAHybrid(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        RecordingPlayer saved = wolf(helper);
        RecordingPlayer ruined = wolf(helper);
        try {
            inTransition(saved);
            inTransition(ruined);
            ItemStack saving = bottle(BloodKind.ORIGINAL_HYBRID, KLAUS);
            ItemStack deadly = bottle(BloodKind.HYBRID, UUID.randomUUID());
            helper.assertTrue(BloodTestSupport.decide(saved, BloodBottles.sourceOf(helper.getLevel().getServer(), saving)) == Effect.TRANSITION_BLOOD, "an accepted Original's bottle does not hold the transition");
            helper.assertTrue(BloodTestSupport.decide(ruined, BloodBottles.sourceOf(helper.getLevel().getServer(), deadly)) == Effect.UNSTABLE, "a hybrid's bottle does not ruin the transition");
            saved.setItemInHand(InteractionHand.MAIN_HAND, saving);
            helper.assertTrue(click(saved) && !BloodlineAccess.get(saved).unstable() && KLAUS.equals(saved.getData(SpeciesRegistries.BLOOD_SOURCE)), "the saving bottle was not drunk as transition blood");
            ruined.setItemInHand(InteractionHand.MAIN_HAND, deadly);
            helper.assertTrue(click(ruined) && BloodlineAccess.get(ruined).unstable() && ruined.hasEffect(SpeciesRegistries.UNSTABLE_EFFECT), "the hybrid's bottle did not make the transition unstable");
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            reset(saved);
            reset(ruined);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfInTransitionGoesUnstableOnCommonBlood(GameTestHelper helper) {
        RecordingPlayer p = wolf(helper);
        try {
            inTransition(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle(BloodKind.COMMON_VAMPIRE, UUID.randomUUID()));
            helper.assertTrue(click(p), "the bottle was not drunk");
            helper.assertTrue(BloodlineAccess.get(p).unstable() && p.hasEffect(SpeciesRegistries.UNSTABLE_EFFECT), "other blood did not make the transition unstable: " + BloodlineAccess.get(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyKindOfBloodReachesAWerewolfThroughItsDrinker(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        RecordingPlayer p = wolf(helper);
        RecordingPlayer inTransition = wolf(helper);
        try {
            inTransition(inTransition);
            helper.assertTrue(BloodBottles.drinkerOf(p) == net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.WEREWOLF, "a werewolf is not a werewolf drinker");
            helper.assertTrue(BloodBottles.drinkerOf(inTransition) == net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker.WEREWOLF_IN_TRANSITION, "a werewolf in transition is not one");
            for (BloodKind k : new BloodKind[] {BloodKind.HYBRID, BloodKind.HERETIC, BloodKind.COMMON_VAMPIRE}) {
                BloodSource s = new BloodSource(UUID.randomUUID(), "x", false, k);
                helper.assertTrue(BloodTestSupport.decide(p, s) == Effect.NO_EFFECT, k + ": a werewolf's drink is " + BloodTestSupport.decide(p, s));
                helper.assertTrue(BloodTestSupport.decide(inTransition, s) == Effect.UNSTABLE, k + ": a werewolf in transition's drink is " + BloodTestSupport.decide(inTransition, s));
            }
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            reset(p);
            reset(inTransition);
        }
        helper.succeed();
    }

    // ---- Vampire Blood, the one bottle (R364, #13, #14) ----

    private static void joinWolves(GameTestHelper helper, ServerPlayer p) {
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
    }

    /** Drinks the way a player does (use, then the drink finishing); returns whether the drink started. */
    private static boolean drinkItem(GameTestHelper helper, ServerPlayer p, ItemStack bottle) {
        p.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        boolean started = bottle.use(helper.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction();
        if (started) {
            p.setItemInHand(InteractionHand.MAIN_HAND, bottle.finishUsingItem(helper.getLevel(), p));
        }
        return started;
    }
    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfUsesUpAnyNonStartingBottle(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            joinWolves(helper, p);
            for (BloodKind kind : new BloodKind[] {BloodKind.ORIGINAL, BloodKind.HYBRID, BloodKind.COMMON_VAMPIRE}) {
                helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(kind, MIKAEL, "x")) && p.getMainHandItem().is(Items.GLASS_BOTTLE), kind + ": the bottle was kept (a free test of the kind)");
                helper.assertTrue(p.receivedOnActionBar(BloodBottles.NO_EFFECT) && !p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT), kind + ": it did something, or said nothing: " + p.heard());
            }
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    /** A tribrid's blood starts the hybrid transition under both settings and names the tribrid as the pending sire; the completed transition keeps them as the sire. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfDrinksATribridsBloodDiesAndTheTribridIsTheSire(GameTestHelper helper) {
        for (boolean anyOriginal : new boolean[] {false, true}) {
            UUID tribrid = UUID.randomUUID();
            SpeciesConfig.overrideTransitionBloodAnyOriginal(anyOriginal);
            ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
            try {
                joinWolves(helper, p);
                helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.TRIBRID, tribrid, "Tribrid")) && p.getMainHandItem().is(Items.GLASS_BOTTLE),
                        "the drink did not start, any_original=" + anyOriginal);
                helper.assertTrue(p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && tribrid.equals(p.getData(SpeciesRegistries.BLOOD_SOURCE)), "the tribrid's blood was not recorded");
                p.hurt(helper.getLevel().damageSources().generic(), 1000f);
                BloodlineState s = BloodlineAccess.get(p);
                helper.assertTrue(s.inTransition() && tribrid.equals(s.pendingSire()), "no transition with the tribrid as the pending sire, any_original=" + anyOriginal + ": " + s);
                net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionHandler.drankDoppelganger(p);
                s = BloodlineAccess.get(p);
                helper.assertTrue(!s.inTransition() && s.species() == Species.HYBRID && tribrid.equals(s.sire()), "the finished hybrid is not sired to the tribrid: " + s);
            } finally {
                SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
                BloodlineAccess.set(p, BloodlineState.NONE);
            }
        }
        helper.succeed();
    }

    /** A plain hybrid's blood does nothing to a werewolf, today as before: the bottle is used up, no transition when they die. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfDrinksAPlainHybridsBloodForNothing(GameTestHelper helper) {
        for (boolean anyOriginal : new boolean[] {false, true}) {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(anyOriginal);
            ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
            try {
                joinWolves(helper, p);
                helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.HYBRID, UUID.randomUUID(), "Hybrid")) && p.getMainHandItem().is(Items.GLASS_BOTTLE),
                        "the bottle was kept, any_original=" + anyOriginal);
                helper.assertTrue(!p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT), "a plain hybrid's blood marked the werewolf, any_original=" + anyOriginal);
                p.hurt(helper.getLevel().damageSources().generic(), 1000f);
                helper.assertTrue(!BloodlineAccess.get(p).inTransition(), "a plain hybrid's blood started the transition, any_original=" + anyOriginal + ": " + BloodlineAccess.get(p));
            } finally {
                SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
                BloodlineAccess.set(p, BloodlineState.NONE);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfStartsTheTransitionWithOriginalHybridBlood(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        try {
            joinWolves(helper, p);
            helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.ORIGINAL_HYBRID, KLAUS, "Klaus")), "the drink did not start");
            helper.assertTrue(p.hasEffect(SpeciesRegistries.ORIGINAL_BLOOD_EFFECT) && KLAUS.equals(p.getData(SpeciesRegistries.BLOOD_SOURCE)), "the transition blood was not recorded");
            p.hurt(helper.getLevel().damageSources().generic(), 1000f);
            helper.assertTrue(BloodlineAccess.get(p).inTransition(), "dying with it did not start the transition: " + BloodlineAccess.get(p));
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void transitionIsRuinedByNonStartingOriginalBlood(GameTestHelper helper) {
        SpeciesConfig.overrideTransitionBloodAnyOriginal(false);
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        try {
            joinWolves(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().inTransition(true).pendingSire(KLAUS).transitionTicksLeft(9000).build());
            helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.ORIGINAL, MIKAEL, "Mikael")), "the drink did not start");
            helper.assertTrue(BloodlineAccess.get(p).unstable() && p.hasEffect(SpeciesRegistries.UNSTABLE_EFFECT), "an Original's blood that does not start the transition did not ruin it: " + BloodlineAccess.get(p));
        } finally {
            SpeciesConfig.overrideTransitionBloodAnyOriginal(null);
            BloodlineAccess.set(p, BloodlineState.NONE);
            p.removeAllEffects();
        }
        helper.succeed();
    }

    /** #14: a witch-werewolf drinks Original hybrid blood and dies; the Doppelganger's blood makes them a tribrid. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void witchWerewolfBecomesATribrid(GameTestHelper helper) {
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        try {
            joinWolves(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).build());
            helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.ORIGINAL_HYBRID, KLAUS, "Klaus")), "the drink did not start");
            p.hurt(helper.getLevel().damageSources().generic(), 1000f);
            helper.assertTrue(BloodlineAccess.get(p).inTransition() && BloodlineAccess.get(p).species() == Species.WITCH, "the witch did not enter the transition: " + BloodlineAccess.get(p));
            TransitionHandler.drankDoppelganger(p);
            helper.assertTrue(BloodlineAccess.get(p).species() == Species.TRIBRID && !BloodlineAccess.get(p).inTransition(), "not a tribrid: " + BloodlineAccess.get(p));
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfBecomesAHybrid(GameTestHelper helper) {
        ServerPlayer p = net.ofatech.supernaturalbloodlines.gametest.TestPlayers.createMortal(helper);
        try {
            joinWolves(helper, p);
            helper.assertTrue(drinkItem(helper, p, BloodTestSupport.vampireBlood(BloodKind.ORIGINAL_HYBRID, KLAUS, "Klaus")), "the drink did not start");
            p.hurt(helper.getLevel().damageSources().generic(), 1000f);
            helper.assertTrue(BloodlineAccess.get(p).inTransition(), "no transition: " + BloodlineAccess.get(p));
            TransitionHandler.drankDoppelganger(p);
            helper.assertTrue(BloodlineAccess.get(p).species() == Species.HYBRID && !BloodlineAccess.get(p).inTransition(), "not a hybrid: " + BloodlineAccess.get(p));
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }
}
