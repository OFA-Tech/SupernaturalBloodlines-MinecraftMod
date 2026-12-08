package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.magicgene.MagicGeneHandler;

/**
 * R873, R874: the witch family and the four rare traits are rolled once at login (after the older magic genes), never over an admin's command, and the test commands set them.
 * No Enchanted needed: a family is a gene, it only acts on a witch kind.
 */
@PrefixGameTestTemplate(false)
public final class WitchLineRollGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WitchLineRollGameTests() {
    }

    private static MagicGenes magic(ServerPlayer p) {
        return BloodlineAccess.get(p).magic();
    }

    private static void clean(ServerPlayer... players) {
        MagicGeneHandler.resetRoll();
        SpeciesConfig.overrideMagicGeneChances(null, null, null);
        for (String g : Genes.WITCH_LINE) {
            SpeciesConfig.overrideLineChance(g, null);
        }
        for (ServerPlayer p : players) {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLineIsRolledOnceAtLoginAfterTheOlderGenes(GameTestHelper helper) {
        ServerPlayer lucky = TestPlayers.create(helper);
        ServerPlayer unlucky = TestPlayers.create(helper);
        try {
            SpeciesConfig.overrideMagicGeneChances(0.0, 0.0, 0.0);
            MagicGeneHandler.useRoll(() -> 0.99);
            MagicGeneHandler.useLineRoll(() -> 0.0);
            MagicGeneHandler.onLogin(lucky);
            helper.assertTrue(!magic(lucky).lineRolled(), "the older genes' login rolled the line too: " + magic(lucky));
            MagicGeneHandler.rollLine(lucky);
            MagicGenes m = magic(lucky);
            helper.assertTrue(m.lineRolled() && m.rolled() && m.family().equals(Genes.FAMILY_BENNETT) && m.traits().equals(Set.copyOf(Genes.TRAITS)), "a roll of 0 gave " + m);
            helper.assertTrue(BloodlineAccess.get(lucky).revealedGenes().isEmpty(), "the roll must not touch the discovered set: the line is the owner's from the start");
            MagicGeneHandler.useLineRoll(() -> 0.99);
            MagicGeneHandler.rollLine(lucky);
            helper.assertTrue(magic(lucky).equals(m), "a second login rolled again");
            MagicGeneHandler.onLogin(unlucky);
            MagicGeneHandler.rollLine(unlucky);
            helper.assertTrue(magic(unlucky).lineRolled() && magic(unlucky).family().isEmpty() && magic(unlucky).traits().isEmpty(), "a high roll gave " + magic(unlucky));
        } finally {
            clean(lucky, unlucky);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerFromBeforeTheLineIsRolledAtTheNextLoginAndKeepsTheirOlderGenes(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        try {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().magic(new MagicGenes(true, false, true, true)).build());
            MagicGeneHandler.useLineRoll(() -> 0.0);
            MagicGeneHandler.rollLine(p);
            MagicGenes m = magic(p);
            helper.assertTrue(m.witch() && m.lineage() && m.rolled() && m.lineRolled() && !m.family().isEmpty(), "the older genes or the line were lost: " + m);
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLineIsNotRolledBeforeTheOlderGenesAreAndNeverOverACommand(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        try {
            MagicGeneHandler.useLineRoll(() -> 0.0);
            MagicGeneHandler.rollLine(p);
            helper.assertTrue(!magic(p).lineRolled(), "the line was rolled before the older genes: " + magic(p));
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, false, true).withLine(Genes.FAMILY_CLAIRE, Set.of())).build());
            MagicGeneHandler.rollLine(p);
            helper.assertTrue(magic(p).family().equals(Genes.FAMILY_CLAIRE) && magic(p).traits().isEmpty(), "a commanded line was rolled over: " + magic(p));
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theChancesAreConfigurableAndZeroMeansNobody(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        try {
            for (String g : Genes.WITCH_LINE) {
                SpeciesConfig.overrideLineChance(g, 0.0);
            }
            SpeciesConfig.overrideLineChance(Genes.FAMILY_LABONAIR, 1.0);
            SpeciesConfig.overrideLineChance(Genes.TRAIT_NECROMANCER, 1.0);
            MagicGeneHandler.useLineRoll(() -> 0.5);
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build());
            MagicGeneHandler.rollLine(p);
            helper.assertTrue(magic(p).family().equals(Genes.FAMILY_LABONAIR) && magic(p).traits().equals(Set.of(Genes.TRAIT_NECROMANCER)), "the config was not read: " + magic(p));
            helper.assertTrue(SpeciesConfig.lineChance(Genes.FAMILY_BENNETT) == 0.0 && SpeciesConfig.DEFAULT_LINE_CHANCES.keySet().containsAll(Genes.WITCH_LINE), "defaults are missing");
            for (String g : Genes.WITCH_LINE) {
                helper.assertTrue(SpeciesConfig.DEFAULT_LINE_CHANCES.get(g) <= 0.06, g + " is not a small default");
            }
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aParkerWithNoOtherMagicGeneRollsTheSiphonerGeneOnceMore(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        try {
            for (String g : Genes.WITCH_LINE) {
                SpeciesConfig.overrideLineChance(g, 0.0);
            }
            SpeciesConfig.overrideLineChance(Genes.FAMILY_PARKER, 1.0);
            SpeciesConfig.overrideMagicGeneChances(0.0, 0.5, 0.0);
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build());
            double[] draws = {0.5, 0.9, 0.9, 0.9, 0.9, 0.1};
            int[] i = {0};
            MagicGeneHandler.useLineRoll(() -> draws[i[0]++ % draws.length]);
            MagicGeneHandler.rollLine(p);
            helper.assertTrue(magic(p).family().equals(Genes.FAMILY_PARKER) && magic(p).siphoner(), "the second roll gave " + magic(p));
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    // ---- the test commands: /supernaturalbloodlines edit <p> gene family|trait ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTestCommandsSetAFamilyAndTraitsAndCountThemAsRolled(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene family parker") == 1 && magic(p).family().equals(Genes.FAMILY_PARKER) && magic(p).lineRolled(), out.text());
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene family claire") == 1 && magic(p).family().equals(Genes.FAMILY_CLAIRE), "one family at a time: " + magic(p));
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene trait first_born true") == 1 && TestCommandGameTests.op(p, out, "gene trait necromancer true") == 1
                    && magic(p).traits().equals(Set.of(Genes.TRAIT_FIRST_BORN, Genes.TRAIT_NECROMANCER)), "traits: " + magic(p));
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene trait first_born false") == 1 && magic(p).traits().equals(Set.of(Genes.TRAIT_NECROMANCER)), "trait off: " + magic(p));
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene family none") == 1 && magic(p).family().isEmpty() && magic(p).lineRolled(), "family none: " + magic(p));
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene family nobody") == 0, "an unknown family was accepted");
            for (int permission : new int[] {0, 1}) {
                helper.assertTrue(SirelineCommandGameTests.run(p, permission, new SirelineCommandGameTests.Capture(), "edit @s gene family bennett") == 0 && magic(p).family().isEmpty(),
                        "permission " + permission + " set a family");
            }
            MagicGeneHandler.useLineRoll(() -> 0.0);
            MagicGeneHandler.rollLine(p);
            helper.assertTrue(magic(p).traits().equals(Set.of(Genes.TRAIT_NECROMANCER)) && magic(p).family().isEmpty(), "the login roll overwrote the command: " + magic(p));
        } finally {
            clean(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void geneLineListsTheFamilyAndTheTraitsAndGeneShowStaysTheOlderSix(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(TestCommandGameTests.op(p, out, "gene family mikaelson") == 1, out.text());
            var shown = new SirelineCommandGameTests.Capture();
            helper.assertTrue(TestCommandGameTests.op(p, shown, "gene line") == Genes.WITCH_LINE.size() && shown.got.size() == Genes.WITCH_LINE.size(), "gene line: " + shown.text());
            helper.assertTrue(shown.text().contains(Genes.FAMILY_MIKAELSON) && shown.text().contains(Genes.TRAIT_POTENT_MAGIC), "the line is not listed: " + shown.text());
            var older = new SirelineCommandGameTests.Capture();
            helper.assertTrue(TestCommandGameTests.op(p, older, "gene show") == Genes.ALL.size() && older.got.size() == Genes.ALL.size(), "gene show changed: " + older.text());
        } finally {
            clean(p);
        }
        helper.succeed();
    }
}
