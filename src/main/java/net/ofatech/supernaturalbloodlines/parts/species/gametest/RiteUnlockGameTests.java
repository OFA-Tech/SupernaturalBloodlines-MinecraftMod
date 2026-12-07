package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.rite.RiteAdvancements;
import net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockTable;
import net.ofatech.supernaturalbloodlines.parts.species.unlock.RiteUnlockCommand;
import net.ofatech.supernaturalbloodlines.parts.species.unlock.RitePageItem;
import net.ofatech.supernaturalbloodlines.parts.species.unlock.RiteUnlocks;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport;
import net.ofatech.supernaturalbloodlines.shared.species.RiteLearned;

/** Plan rites-unlock: what a player knows of the rites is two advancements per rite, and exactly one of them is done. */
@PrefixGameTestTemplate(false)
public final class RiteUnlockGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RiteUnlockGameTests() {}

    private static LineTestPlayer player(GameTestHelper helper, Species species) {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        return p;
    }

    private static boolean known(ServerPlayer p, String rite) {
        return RiteUnlocks.done(p, RiteAdvancements.known(rite));
    }

    private static boolean sealed(ServerPlayer p, String rite) {
        return RiteUnlocks.done(p, RiteAdvancements.sealed(rite));
    }

    /** How many of {@code rites} are present: a rite of a part that is off is not loaded, so it is neither taught nor sealed (its progress is kept). */
    public static int present(ServerPlayer p, String... rites) {
        return (int) Arrays.stream(rites).filter(r -> RiteUnlocks.present(p, r)).count();
    }

    /** A rite that should be known now: known and not sealed when present; when not present (its part is off), not taught and not sealed. */
    private static boolean knownIfPresent(ServerPlayer p, String rite) {
        return RiteUnlocks.present(p, rite) ? known(p, rite) && !sealed(p, rite) : !known(p, rite) && !sealed(p, rite);
    }

    private static AdvancementHolder holder(ServerPlayer p, String id) {
        return p.server.getAdvancements().get(ResourceLocation.parse(id));
    }

    /** The invariant, for every gated rite: known xor sealed. */
    private static String broken(ServerPlayer p) {
        for (String rite : RiteUnlocks.presentRites(p)) {
            if (known(p, rite) == sealed(p, rite)) {
                return rite + " known=" + known(p, rite) + " sealed=" + sealed(p, rite);
            }
        }
        return null;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theAdvancementsAreLoaded(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        for (String rite : RiteUnlockTable.GATED.keySet()) {
            // both advancements are always loaded, whatever is off: an advancement that is not loaded drops the players' progress on the next save
            helper.assertTrue(holder(p, RiteAdvancements.known(rite)) != null && holder(p, RiteAdvancements.sealed(rite)) != null, rite + ": an advancement is not loaded");
            // what decides whether the rite is there is the rite itself
            boolean riteLoaded = RiteTestSupport.type(helper, rite) != null;
            helper.assertTrue(RiteUnlocks.present(p, rite) == (riteLoaded && !RiteUnlockTable.dormant.test(rite)), rite + ": present " + RiteUnlocks.present(p, rite) + " but rite loaded " + riteLoaded);
        }
        helper.succeed();
    }

    /** A known rite whose part goes off for a while (here: its rite counts as not there) is out of view, its progress is saved and loaded, and it is back after. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aKnownRiteSurvivesItsPartBeingOff(GameTestHelper helper) throws IOException {
        LineTestPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        if (RiteUnlocks.presentRites(p).isEmpty()) {
            helper.succeed();
            return;
        }
        String rite = RiteUnlocks.presentRites(p).get(0);
        helper.assertTrue(RiteUnlocks.learn(p, rite, false) && known(p, rite), "control: " + rite + " was not learned");
        var before = RiteUnlockTable.dormant;
        try {
            RiteUnlockTable.dormant = r -> r.equals(rite) || before.test(r);
            RiteUnlocks.reconcile(p);
            helper.assertTrue(!RiteUnlocks.present(p, rite) && !RiteUnlocks.known(p).contains(rite) && !sealed(p, rite), rite + " is still in view while it is off");
            helper.assertTrue(!RiteUnlocks.learn(p, rite, false), "a rite that is off was learnable");
            p.reloadAdvancements();
            helper.assertTrue(known(p, rite), "the progress of a known rite was dropped while its part was off");
        } finally {
            RiteUnlockTable.dormant = before;
        }
        RiteUnlocks.reconcile(p);
        helper.assertTrue(RiteUnlocks.known(p).contains(rite) && !sealed(p, rite), rite + " did not come back known");
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNewPlayerIsSealedOutOfEveryGatedRite(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        for (String rite : RiteUnlocks.presentRites(p)) {
            helper.assertTrue(!known(p, rite), rite + " is known to a plain human");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void becomingAKindTeachesItsRites(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(!known(p, "rite_of_severance"), "control: Severance known before being a witch");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        RiteUnlocks.reconcile(p);
        // Ward of Return and the Cure are the artifacts part's: with it off they are not there to learn
        helper.assertTrue(knownIfPresent(p, "rite_of_severance") && knownIfPresent(p, "ward_of_return") && knownIfPresent(p, "rite_of_the_cure"), "a witch does not know the witch rites");
        helper.assertTrue(!sealed(p, "rite_of_severance"), "a known rite is still sealed");
        helper.assertTrue(knownIfPresent(p, "rite_of_cloaking"), "a witch does not know the Cloaking she casts (R610)");
        helper.assertTrue(!known(p, "rite_of_the_broken_line") && sealed(p, "rite_of_the_broken_line") == RiteUnlocks.present(p, "rite_of_the_broken_line"), "a witch learned a lore rite by being a witch");
        helper.assertTrue(!known(p, "alpha_trial"), "a witch learned a werewolf rite");
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    /** R610: whoever casts a rite can learn it before needing its result. A rite of a part that is off is neither known nor sealed (known-if-present). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyWitchTypeKnowsTheRitesItCasts(GameTestHelper helper) {
        List<String> casts = List.of("immortality", "rite_of_cloaking", "original_blood", "hybrid_blood", "cleansing_blood", "silver_moon", "rite_of_lineage_awaken", "rite_of_the_cure",
                "rite_of_the_valet_pike", "ward_of_return", "rite_of_linking", "ward_of_daylight", "rite_of_lineage_reveal", "ward_of_the_moon", "rite_of_elemental_communion_fire", "rite_of_elemental_communion_dark", "rite_of_the_hero_egg");
        for (Species species : List.of(Species.WITCH, Species.SIPHONER, Species.HERETIC, Species.TRIBRID)) {
            ServerPlayer p = player(helper, species);
            RiteUnlocks.reconcile(p);
            for (String rite : casts) {
                helper.assertTrue(knownIfPresent(p, rite), species + " does not know " + rite);
            }
            // the eclipse rites stay behind Finn's Notes or a page
            helper.assertTrue(!known(p, "rite_of_the_broken_line") && !known(p, "evolve_raphael"), species + " learned an eclipse rite by being " + species);
            helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyHybridTypeKnowsTheMoonThatFreesItAndAHumanDoesNot(GameTestHelper helper) {
        for (Species species : List.of(Species.ORIGINAL, Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID)) {
            ServerPlayer p = player(helper, species);
            RiteUnlocks.reconcile(p);
            helper.assertTrue(knownIfPresent(p, "rite_of_the_moon"), species + " does not know the Rite of the Moon");
        }
        ServerPlayer human = player(helper, Species.NONE);
        RiteUnlocks.reconcile(human);
        helper.assertTrue(!known(human, "rite_of_the_moon"), "a human knows the Rite of the Moon");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loreTeachesItsRitesOnce(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        // the two Finn rites need the artifacts part too; the Blood Sovereign is there where Ascension is installed; the seven rites of the Greater Spirits (plan 25) where Enchanted and Tensura are
        int expected = present(p, "rite_of_the_broken_line", "rite_of_the_imprisoned_original", "evolve_blood_sovereign",
                "rite_of_elemental_communion_fire", "rite_of_elemental_communion_water", "rite_of_elemental_communion_wind", "rite_of_elemental_communion_earth", "rite_of_elemental_communion_light", "rite_of_elemental_communion_dark", "rite_of_the_hero_egg");
        helper.assertTrue(RiteUnlocks.learnLore(p, RiteUnlockTable.FINN) == expected, "Finn's Notes did not teach " + expected + " rites");
        helper.assertTrue(knownIfPresent(p, "rite_of_the_broken_line") && knownIfPresent(p, "rite_of_the_imprisoned_original"), "the rites are not known (or a rite that is off was taught)");
        helper.assertTrue(!known(p, "rite_of_the_cure"), "another lore's rite was taught");
        helper.assertTrue(!known(p, "immortality"), "Finn's notes taught the old rites' Immortality");
        helper.assertTrue(RiteUnlocks.learnLore(p, RiteUnlockTable.FINN) == 0, "a second reading taught again");
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void performingARiteTeachesIt(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(!known(p, "immortality"), "control");
        RiteLearned.performed(p, NS + ":immortality");
        helper.assertTrue(known(p, "immortality") && !sealed(p, "immortality"), "the performer did not learn the rite");
        RiteLearned.performed(p, NS + ":purification"); // an open rite teaches nothing and is not an error
        RiteLearned.performed(p, "enchanted:something"); // another mod's rite likewise
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAdminsGrantOrRevokeCannotLeaveBothOrNeither(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        String rite = "immortality";
        // /advancement grant on the sealed one of a rite that is known
        RiteUnlocks.learn(p, rite, false);
        p.getAdvancements().award(holder(p, RiteAdvancements.sealed(rite)), RiteAdvancements.CRITERION);
        helper.assertTrue(known(p, rite) && !sealed(p, rite), "both: the sealed one was kept for a known rite");
        // /advancement revoke on the known one: it is not known, so it is sealed again
        p.getAdvancements().revoke(holder(p, RiteAdvancements.known(rite)), RiteAdvancements.CRITERION);
        helper.assertTrue(!known(p, rite) && sealed(p, rite), "neither: the rite is neither known nor sealed");
        // /advancement revoke on the sealed one of a rite that is not known
        p.getAdvancements().revoke(holder(p, RiteAdvancements.sealed(rite)), RiteAdvancements.CRITERION);
        helper.assertTrue(sealed(p, rite), "neither: the sealed one was not put back");
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void knowledgeIsKeptWhenTheKindIsLost(GameTestHelper helper) {
        // Severance: a witch rite of the species part itself, so it is there whenever this test runs
        ServerPlayer p = player(helper, Species.WITCH);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(known(p, "rite_of_severance"), "control");
        BloodlineAccess.set(p, BloodlineState.NONE);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(known(p, "rite_of_severance") && !sealed(p, "rite_of_severance"), "a rite was forgotten with the kind");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTornPageTeachesEveryTimeAndIsNeverUsedUp(GameTestHelper helper) {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        RiteUnlocks.reconcile(p);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        // Esther's page: Severance is the species part's own, so the page has a rite to teach whatever else is off
        var page = RitePageItem.of(RiteUnlockTable.ESTHER);
        p.setItemInHand(hand, page);
        page.getItem().use(helper.getLevel(), p, hand);
        helper.assertTrue(known(p, "rite_of_severance"), "the page did not teach Severance");
        helper.assertTrue(!p.getItemInHand(hand).isEmpty(), "the page was used up");
        // a page that was read for a player who forgot teaches again, like a grimoire
        RiteUnlocks.forget(p, "rite_of_severance");
        page.getItem().use(helper.getLevel(), p, hand);
        helper.assertTrue(known(p, "rite_of_severance") && !p.getItemInHand(hand).isEmpty(), "a kept page did not teach a second time");
        // read when there is nothing new, it says so
        page.getItem().use(helper.getLevel(), p, hand);
        helper.assertTrue(p.received("supernaturalbloodlines.rites.nothing_new"), "a page with nothing new did not say so: " + p.heard());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBlankPageSaysItHasNothing(GameTestHelper helper) {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        RiteUnlocks.reconcile(p);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var blank = new net.minecraft.world.item.ItemStack(net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries.RITE_PAGE.get());
        p.setItemInHand(hand, blank);
        blank.getItem().use(helper.getLevel(), p, hand);
        helper.assertTrue(p.received("supernaturalbloodlines.rites.nothing_new"), "a blank page said nothing: " + p.heard());
        helper.assertTrue(!p.getItemInHand(hand).isEmpty() && RiteUnlocks.known(p).isEmpty(), "a blank page did something");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void severalRitesLearnedAtOnceAreOneLine(GameTestHelper helper) {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        RiteUnlocks.reconcile(p);
        // Linking is the bosses part's: with it off Esther teaches Severance alone, still one line
        int esther = present(p, "rite_of_linking", "rite_of_severance");
        helper.assertTrue(RiteUnlocks.learnLore(p, RiteUnlockTable.ESTHER) == esther, "control: Esther teaches " + esther);
        helper.assertTrue(p.count("supernaturalbloodlines.rites.learned") == 1, "the rites were several lines: " + p.heard());
        for (String rite : List.of("rite_of_linking", "rite_of_severance")) {
            helper.assertTrue(p.heard().contains("rite.supernaturalbloodlines." + rite) == RiteUnlocks.present(p, rite), "the line does not name exactly the present rites: " + p.heard());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void becomingAKindSaysSoOnlyWhenAskedAndOnlyWhenThereIsNews(GameTestHelper helper) {
        LineTestPlayer p = player(helper, Species.NONE);
        helper.assertTrue(RiteUnlocks.reconcile(p, true) == 0 && !p.received("supernaturalbloodlines.rites.new_kind"), "nothing is new for a human: " + p.heard());
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        // the change itself already taught them, quietly (a player who has just joined is not told about the login catching up)
        helper.assertTrue(known(p, "rite_of_severance"), "a witch learned nothing");
        helper.assertTrue(!p.received("supernaturalbloodlines.rites.new_kind"), "the login said it: " + p.heard());
        RiteUnlocks.forget(p, "rite_of_severance");
        helper.assertTrue(RiteUnlocks.reconcile(p, true) == 1 && p.count("supernaturalbloodlines.rites.new_kind") == 1, "a rite that came back by kind was not announced once: " + p.heard());
        helper.assertTrue(RiteUnlocks.reconcile(p, true) == 0 && p.count("supernaturalbloodlines.rites.new_kind") == 1, "an unchanged player was announced again");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMovedNoticeIsForTheFirstLoginOnly(GameTestHelper helper) {
        LineTestPlayer p = player(helper, Species.NONE);
        helper.assertTrue(RiteUnlocks.firstTime(p), "a new player was not first");
        helper.assertTrue(!RiteUnlocks.firstTime(p), "the same player was first twice");
        helper.assertTrue(RiteUnlocks.firstTime(player(helper, Species.NONE)), "another player shares the flag");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSpeciesPartOffEveryRiteIsKnown(GameTestHelper helper) {
        LineTestPlayer p = LineTestPlayer.createWithAdvancements(helper);
        RiteUnlocks.reconcile(p);
        helper.assertTrue(RiteUnlocks.known(p).isEmpty(), "control: a human knows a gated rite");
        net.ofatech.supernaturalbloodlines.core.rite.RiteUnlockFallback.knowAll(p);
        helper.assertTrue(RiteUnlocks.known(p).size() == RiteUnlocks.presentRites(p).size(), "not every rite is known: " + RiteUnlocks.known(p));
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theCommandTeachesAndForgets(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.NONE);
        RiteUnlocks.reconcile(p);
        var source = p.createCommandSourceStack().withPermission(2);
        // Linking is the bosses part's: with it off "esther" teaches Severance alone
        int esther = present(p, "rite_of_linking", "rite_of_severance");
        helper.assertTrue(RiteUnlockCommand.change(source, p, "esther", true) == esther, "learning Esther's rites changed " + RiteUnlocks.known(p));
        helper.assertTrue(knownIfPresent(p, "rite_of_linking") && known(p, "rite_of_severance"), "not learned");
        helper.assertTrue(RiteUnlockCommand.change(source, p, "rite_of_severance", false) == 1, "forgetting one rite");
        helper.assertTrue(!known(p, "rite_of_severance") && sealed(p, "rite_of_severance") && knownIfPresent(p, "rite_of_linking"), "the wrong rite was forgotten");
        helper.assertTrue(RiteUnlockCommand.change(source, p, "all", true) == RiteUnlocks.presentRites(p).size() - (esther - 1), "all did not teach the rest");
        helper.assertTrue(RiteUnlockCommand.change(source, p, "nonsense", true) == 0, "an unknown rite changed something");
        helper.assertTrue(RiteUnlockCommand.change(source, p, "all", false) == RiteUnlocks.presentRites(p).size(), "forgetting all");
        helper.assertTrue(broken(p) == null, "known and sealed disagree: " + broken(p));
        helper.assertTrue(RiteUnlockCommand.list(source, p) == 0, "the list of a player who knows nothing");
        helper.succeed();
    }
}
