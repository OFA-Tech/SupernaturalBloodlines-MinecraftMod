package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.rite.GeneGiftRules;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.magicgene.MagicGeneHandler;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.AncestralCallingRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.GeneGiftRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/**
 * The Witch, Siphoner and Vampire lineage genes (R510-R513): the login roll, the Rite of Ancestral Calling for a carrier and for everyone else
 * (a gene is a bonus path, never a lock), and the rites that give a gene. Runs without Werewolves; the Moonblood and the lineage death are in
 * {@link MagicGeneWerewolfGameTests}.
 */
@PrefixGameTestTemplate(false)
public final class MagicGeneGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MagicGeneGameTests() {
    }

    private static boolean skip(GameTestHelper helper, String rite) {
        if (type(helper, rite) == null) {
            helper.succeed(); // gated on the species rites part
            return true;
        }
        return false;
    }

    private static BloodlineState with(Species species, MagicGenes magic) {
        return BloodlineState.NONE.toBuilder().species(species).witchLayer(species == Species.WITCH).magic(magic).build();
    }

    private static List<ItemStack> kindredItems() {
        return List.of(new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 4), new ItemStack(item("minecraft:diamond"), 2));
    }

    private static List<ItemStack> vesselItems() {
        return List.of(new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 2),
                new ItemStack(item("minecraft:fermented_spider_eye"), 2));
    }

    // ---- the login roll ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRollIsMadeOnceAtLoginAndNeverOverwritesAGeneOrACommand(GameTestHelper helper) {
        RecordingPlayer lucky = RecordingPlayer.create(helper);
        RecordingPlayer unlucky = RecordingPlayer.create(helper);
        try {
            SpeciesConfig.overrideMagicGeneChances(0.10, 0.03, 0.02);
            MagicGeneHandler.useRoll(() -> 0.0);
            MagicGeneHandler.onLogin(lucky);
            MagicGenes made = BloodlineAccess.get(lucky).magic();
            helper.assertTrue(made.rolled() && made.witch() && !made.siphoner() && made.lineage(), "a roll of 0 gave " + made);
            helper.assertTrue(BloodlineAccess.get(lucky).revealedGenes().isEmpty(), "the roll must not show the gene");
            MagicGeneHandler.useRoll(() -> 0.99);
            MagicGeneHandler.onLogin(lucky);
            helper.assertTrue(BloodlineAccess.get(lucky).magic().equals(made), "a second login rolled again");
            MagicGeneHandler.onLogin(unlucky);
            helper.assertTrue(BloodlineAccess.get(unlucky).magic().equals(new MagicGenes(false, false, false, true)), "a high roll gave " + BloodlineAccess.get(unlucky).magic());
            BloodlineAccess.set(unlucky, BloodlineAccess.get(unlucky).toBuilder().magic(new MagicGenes(false, true, false, true)).build());
            MagicGeneHandler.useRoll(() -> 0.0);
            MagicGeneHandler.onLogin(unlucky);
            helper.assertTrue(BloodlineAccess.get(unlucky).magic().siphoner() && !BloodlineAccess.get(unlucky).magic().witch(), "a commanded gene was rolled over");
        } finally {
            MagicGeneHandler.resetRoll();
            SpeciesConfig.overrideMagicGeneChances(null, null, null);
            BloodlineAccess.set(lucky, BloodlineState.NONE);
            BloodlineAccess.set(unlucky, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anExistingWitchSiphonerHereticAndTribridGetTheirGeneKnownAtLogin(GameTestHelper helper) {
        RecordingPlayer witch = RecordingPlayer.create(helper);
        RecordingPlayer heretic = RecordingPlayer.create(helper);
        RecordingPlayer tribrid = RecordingPlayer.create(helper);
        try {
            MagicGeneHandler.useRoll(() -> 0.99);
            BloodlineAccess.set(witch, BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).build());
            BloodlineAccess.set(heretic, BloodlineState.NONE.toBuilder().species(Species.HERETIC).build());
            BloodlineAccess.set(tribrid, BloodlineState.NONE.toBuilder().species(Species.TRIBRID).witchLayer(true).build());
            for (RecordingPlayer p : List.of(witch, heretic, tribrid)) {
                MagicGeneHandler.onLogin(p);
                MagicGeneHandler.onLogin(p); // twice: the second changes nothing
            }
            helper.assertTrue(BloodlineAccess.get(witch).magic().witch() && BloodlineAccess.get(witch).revealedGenes().contains(Genes.WITCH), "the witch");
            helper.assertTrue(BloodlineAccess.get(heretic).magic().siphoner() && BloodlineAccess.get(heretic).revealedGenes().contains(Genes.SIPHONER), "the heretic");
            MagicGenes t = BloodlineAccess.get(tribrid).magic();
            helper.assertTrue(t.witch() && t.lineage() && BloodlineAccess.get(tribrid).revealedGenes().containsAll(List.of(Genes.WITCH, Genes.VAMPIRE_LINEAGE)), "the tribrid: " + t);
        } finally {
            MagicGeneHandler.resetRoll();
            for (RecordingPlayer p : List.of(witch, heretic, tribrid)) {
                BloodlineAccess.set(p, BloodlineState.NONE);
            }
        }
        helper.succeed();
    }

    // ---- the Rite of Ancestral Calling: a gene is a bonus, never a lock ----

    private static BloodlineState call(GameTestHelper helper, BloodlineState from, double siphonerChance) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        try {
            SpeciesConfig.overrideSiphonerChance(siphonerChance);
            BloodlineAccess.set(p, from);
            start(helper, "ancestral_calling", p, List.of());
            return BloodlineAccess.get(p);
        } finally {
            SpeciesConfig.overrideSiphonerChance(null);
            remove(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWithNoMagicGeneStillBecomesAWitchByTheRite(GameTestHelper helper) {
        if (skip(helper, "ancestral_calling")) {
            return;
        }
        BloodlineState witch = call(helper, BloodlineState.NONE, 0.0);
        helper.assertTrue(witch.species() == Species.WITCH && witch.witchLayer(), "no gene, chance 0: " + witch.species());
        helper.assertTrue(witch.magic().witch() && witch.revealedGenes().contains(Genes.WITCH), "the rite did not give and show the Witch gene");
        BloodlineState siphoner = call(helper, BloodlineState.NONE, 1.0);
        helper.assertTrue(siphoner.species() == Species.SIPHONER, "no gene, chance 1: " + siphoner.species());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchGeneCarrierIsAlwaysAWitchAndAMagicGeneCarrierGetsTheBonus(GameTestHelper helper) {
        if (skip(helper, "ancestral_calling")) {
            return;
        }
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        try {
            SpeciesConfig.overrideSiphonerChance(1.0); // the roll alone would make a siphoner every time
            BloodlineAccess.set(p, with(Species.NONE, new MagicGenes(true, false, false, true)));
            int sp = EnabledParts.isEnabled("supernatural") ? SupernaturalAccess.get(p).sp() : 0;
            start(helper, "ancestral_calling", p, List.of());
            helper.assertTrue(BloodlineAccess.get(p).species() == Species.WITCH, "a Witch carrier became " + BloodlineAccess.get(p).species());
            if (EnabledParts.isEnabled("supernatural")) {
                helper.assertTrue(SupernaturalAccess.get(p).sp() == sp + AncestralCallingRiteFactory.CARRIER_SP, "the carrier's bonus was " + (SupernaturalAccess.get(p).sp() - sp));
            }
        } finally {
            SpeciesConfig.overrideSiphonerChance(null);
            remove(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        BloodlineState noGene = call(helper, BloodlineState.NONE, 1.0);
        helper.assertTrue(noGene.species() == Species.SIPHONER, "control: with no gene the roll still decides");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSiphonerGeneCarrierIsAlwaysASiphoner(GameTestHelper helper) {
        if (skip(helper, "ancestral_calling")) {
            return;
        }
        BloodlineState s = call(helper, with(Species.NONE, new MagicGenes(false, true, false, true)), 0.0); // the roll alone would make a witch every time
        helper.assertTrue(s.species() == Species.SIPHONER && !s.witchLayer(), "a Siphoner carrier became " + s.species());
        helper.assertTrue(s.magic().siphoner() && s.revealedGenes().contains(Genes.SIPHONER), "the gene is not set and known");
        helper.succeed();
    }

    // ---- the rites that give a gene ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kindredMagicGivesAndRevealsTheWitchGene(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        RecordingPlayer witch = RecordingPlayer.create(helper);
        place(helper, witch);
        try {
            BloodlineAccess.set(witch, with(Species.WITCH, new MagicGenes(false, false, false, true)));
            start(helper, "rite_of_kindred_magic", witch, kindredItems());
            BloodlineState s = BloodlineAccess.get(witch);
            helper.assertTrue(s.magic().witch() && s.revealedGenes().contains(Genes.WITCH), "the gene was not given and shown: " + s.magic());
            helper.assertTrue(witch.receivedOnActionBar(GeneGiftRiteFactory.GIVEN + Genes.WITCH), "the subject was not told");
            helper.assertTrue(dropped(helper, "minecraft:diamond") == 0, "the diamonds came back from a good rite");
        } finally {
            remove(helper, witch);
            BloodlineAccess.set(witch, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kindredMagicRefusesTheSiphonerGeneAnExistingWitchGeneAndAWrongCaster(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        try {
            BloodlineState siphonerGene = with(Species.WITCH, new MagicGenes(false, true, false, true));
            BloodlineAccess.set(p, siphonerGene);
            start(helper, "rite_of_kindred_magic", p, kindredItems());
            helper.assertTrue(BloodlineAccess.get(p).equals(siphonerGene), "a Siphoner carrier was given the Witch gene");
            helper.assertTrue(p.refusedOnBothChannels(GeneGiftRules.EXCLUDED), "the refusal was not told: " + p.heard());
            helper.assertTrue(dropped(helper, "minecraft:diamond") == 2, "the ingredients did not come back");
            clearDropped(helper);

            BloodlineState has = with(Species.WITCH, new MagicGenes(true, false, false, true));
            BloodlineAccess.set(p, has);
            start(helper, "rite_of_kindred_magic", p, kindredItems());
            helper.assertTrue(BloodlineAccess.get(p).equals(has) && p.countInChat(GeneGiftRules.ALREADY) == 1, "a second gift: " + p.heard());
            clearDropped(helper);

            BloodlineAccess.set(p, with(Species.NONE, MagicGenes.NONE));
            start(helper, "rite_of_kindred_magic", p, kindredItems());
            helper.assertTrue(!BloodlineAccess.get(p).magic().witch() && p.refusedOnBothChannels(GeneGiftRules.WRONG_CASTER), "a human worked it: " + p.heard());
            helper.assertTrue(dropped(helper, "minecraft:diamond") == 2, "the ingredients did not come back");
        } finally {
            remove(helper, p);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theDrainedVesselGivesTheSiphonerGeneAndRefusesTheWitchGene(GameTestHelper helper) {
        if (skip(helper, "rite_of_the_drained_vessel")) {
            return;
        }
        RecordingPlayer siphoner = RecordingPlayer.create(helper);
        place(helper, siphoner);
        try {
            BloodlineAccess.set(siphoner, with(Species.SIPHONER, MagicGenes.NONE.withRolled(true)));
            start(helper, "rite_of_the_drained_vessel", siphoner, vesselItems());
            BloodlineState s = BloodlineAccess.get(siphoner);
            helper.assertTrue(s.magic().siphoner() && s.revealedGenes().contains(Genes.SIPHONER), "the gene was not given and shown");
            helper.assertTrue(siphoner.receivedOnActionBar(GeneGiftRiteFactory.GIVEN + Genes.SIPHONER), "the subject was not told");

            BloodlineState witchGene = with(Species.SIPHONER, new MagicGenes(true, false, false, true));
            BloodlineAccess.set(siphoner, witchGene);
            clearDropped(helper);
            start(helper, "rite_of_the_drained_vessel", siphoner, vesselItems());
            helper.assertTrue(BloodlineAccess.get(siphoner).equals(witchGene), "a Witch carrier was given the Siphoner gene");
            helper.assertTrue(siphoner.refusedOnBothChannels(GeneGiftRules.EXCLUDED), "the refusal was not told: " + siphoner.heard());
            helper.assertTrue(dropped(helper, "minecraft:amethyst_shard") == 2, "the ingredients did not come back");
        } finally {
            remove(helper, siphoner);
            BloodlineAccess.set(siphoner, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGiftToSomeoneElseNeedsTheirConsentAndTellsTheCasterNothingOfThem(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        RecordingPlayer caster = RecordingPlayer.create(helper);
        RecordingPlayer subject = RecordingPlayer.create(helper);
        place(helper, subject);
        place(helper, caster);
        caster.setPos(Vec3.atBottomCenterOf(centre(helper)).add(6, 1, 0)); // off the centre: the subject is the one standing on it
        try {
            BloodlineAccess.set(caster, with(Species.WITCH, MagicGenes.NONE.withRolled(true)));
            BloodlineAccess.set(subject, with(Species.NONE, new MagicGenes(false, true, false, true)));
            start(helper, "rite_of_kindred_magic", caster, kindredItems());
            helper.assertTrue(subject.receivedOnActionBar(RiteTargets.SNEAK_TO_ACCEPT), "the subject was not asked to sneak");
            helper.assertTrue(!BloodlineAccess.get(subject).magic().witch(), "a gift was given without consent");
            clearDropped(helper);
            subject.setShiftKeyDown(true);
            start(helper, "rite_of_kindred_magic", caster, kindredItems());
            // consented, but a Siphoner carrier: refused, and the caster hears only the generic line
            helper.assertTrue(subject.countInChat(GeneGiftRules.EXCLUDED) == 1, "the subject was not told why: " + subject.heard());
            helper.assertTrue(!caster.received(GeneGiftRules.EXCLUDED), "the caster learned what the subject carries: " + caster.heard());
        } finally {
            remove(helper, caster);
            remove(helper, subject);
            BloodlineAccess.set(caster, BloodlineState.NONE);
            BloodlineAccess.set(subject, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noRiteGivesTheDoppelgangerOrTheRipperGene(GameTestHelper helper) {
        for (String lockedGene : List.of(Genes.DOPPELGANGER, Genes.RIPPER)) {
            helper.assertTrue(!GeneGiftRules.giftable(lockedGene), lockedGene + " is giftable");
            helper.assertTrue(GeneGiftRules.give(lockedGene, BloodlineState.NONE).equals(BloodlineState.NONE), lockedGene + " changed a state");
        }
        helper.succeed();
    }
}
