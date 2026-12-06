package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.core.rite.GeneGiftRules;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.parts.species.magicgene.MagicGeneHandler;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.GeneGiftRiteFactory;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/** The parts of the magic genes that need Werewolves: the lineage death that makes a tribrid (R512) and the Rite of the Moonblood (R513). */
@PrefixGameTestTemplate(false)
public final class MagicGeneWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final WolfState WOLF = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).lineage(WolfState.Lineage.BORN).build();

    private MagicGeneWerewolfGameTests() {
    }

    private static BloodlineState witchWerewolf(boolean lineage) {
        return BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).wolf(WOLF)
                .magic(new MagicGenes(true, false, lineage, true)).build();
    }

    private static void die(RecordingPlayer p) {
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(p, p.damageSources().generic()));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchWerewolfWithTheLineageGeneWhoDiesIsATribrid(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "the test wolf could not join the werewolves");
            BloodlineAccess.set(p, witchWerewolf(true));
            die(p);
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(s.species() == Species.TRIBRID && s.witchLayer(), "they came back as " + s.species());
            helper.assertTrue(!s.inTransition() && s.wolf().latentGene(), "the transition state or the werewolf side is wrong: " + s);
            helper.assertTrue(s.revealedGenes().contains(Genes.VAMPIRE_LINEAGE), "the waking did not show the gene");
            helper.assertTrue(p.received(MagicGeneHandler.WOKE), "the player was not told: " + p.heard());
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == WReference.WEREWOLF_FACTION, "a tribrid is a werewolf-side hybrid and stays in the werewolves");
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLineageGeneAloneAndWithoutItDoNothingAtDeath(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "the test wolf could not join the werewolves");
            BloodlineState noGene = witchWerewolf(false);
            BloodlineAccess.set(p, noGene);
            die(p);
            helper.assertTrue(BloodlineAccess.get(p).equals(noGene), "a witch-werewolf with no lineage gene changed at death: " + BloodlineAccess.get(p).species());

            BloodlineState lineageOnly = BloodlineState.NONE.toBuilder().wolf(WOLF).magic(new MagicGenes(false, false, true, true)).build();
            BloodlineAccess.set(p, lineageOnly);
            die(p);
            helper.assertTrue(BloodlineAccess.get(p).equals(lineageOnly), "the lineage gene alone changed a werewolf at death: " + BloodlineAccess.get(p).species());
        } finally {
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchCarrierWhoTurnsVampireStillLosesMagic(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            BloodlineAccess.set(p, witchWerewolf(true));
            BloodlineAccess.applyEvent(p, net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.JOINED_VAMPIRE,
                    net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext.of(p, null));
            helper.assertTrue(BloodlineAccess.get(p).species() == Species.NONE && !BloodlineAccess.get(p).witchLayer(), "a witch who joined the vampires kept magic: " + BloodlineAccess.get(p).species());
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    // ---- the Rite of the Moonblood ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMoonbloodGivesAndRevealsTheWerewolfGeneFromAWerewolfsBlood(GameTestHelper helper) {
        if (type(helper, "rite_of_the_moonblood") == null) {
            helper.succeed();
            return;
        }
        RecordingPlayer caster = RecordingPlayer.create(helper);
        RecordingPlayer giver = RecordingPlayer.create(helper);
        place(helper, caster);
        helper.getLevel().addNewPlayer(giver);
        SireCall.overridePlayerLookup(id -> id.equals(giver.getUUID()) ? giver : null); // a fake player is not in the player list
        try {
            BloodlineAccess.set(caster, BloodlineState.NONE.toBuilder().wolf(WolfState.NONE.toBuilder().lineage(WolfState.Lineage.BITTEN).build()).build());
            BloodlineAccess.set(giver, BloodlineState.NONE.toBuilder().wolf(WOLF).build());
            start(helper, "rite_of_the_moonblood", caster, items(giver));
            BloodlineState s = BloodlineAccess.get(caster);
            helper.assertTrue(s.wolf().latentGene() && s.wolf().geneRolled() && s.revealedGenes().contains(Genes.WEREWOLF), "the gene was not given and shown");
            helper.assertTrue(caster.receivedOnActionBar(GeneGiftRiteFactory.GIVEN + Genes.WEREWOLF), "the subject was not told");
            helper.assertTrue(s.species() == Species.NONE, "a gene is not a species");

            // the same rite again: already carried, refused, ingredients back
            clearDropped(helper);
            start(helper, "rite_of_the_moonblood", caster, items(giver));
            helper.assertTrue(caster.countInChat(GeneGiftRules.ALREADY) == 1 && dropped(helper, "minecraft:bone") == 4, "a second gift: " + caster.heard());
        } finally {
            SireCall.overridePlayerLookup(null);
            remove(helper, caster);
            giver.discard();
            BloodlineAccess.set(caster, BloodlineState.NONE);
            BloodlineAccess.set(giver, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMoonbloodRefusesAHumansBloodAndACasterWhoIsNoWerewolf(GameTestHelper helper) {
        if (type(helper, "rite_of_the_moonblood") == null) {
            helper.succeed();
            return;
        }
        RecordingPlayer caster = RecordingPlayer.create(helper);
        RecordingPlayer human = RecordingPlayer.create(helper);
        place(helper, caster);
        helper.getLevel().addNewPlayer(human);
        try {
            BloodlineAccess.set(caster, BloodlineState.NONE.toBuilder().wolf(WolfState.NONE.toBuilder().lineage(WolfState.Lineage.BITTEN).build()).build());
            start(helper, "rite_of_the_moonblood", caster, items(human));
            helper.assertTrue(!BloodlineAccess.get(caster).wolf().latentGene() && caster.refusedOnBothChannels(GeneGiftRules.NO_BLOOD), "a human's blood worked: " + caster.heard());
            helper.assertTrue(dropped(helper, "minecraft:bone") == 4, "the ingredients did not come back");
            clearDropped(helper);

            RecordingPlayer wolf = RecordingPlayer.create(helper);
            helper.getLevel().addNewPlayer(wolf);
            try {
                BloodlineAccess.set(wolf, BloodlineState.NONE.toBuilder().wolf(WOLF).build());
                BloodlineAccess.set(caster, BloodlineState.NONE);
                start(helper, "rite_of_the_moonblood", caster, items(wolf));
                helper.assertTrue(!BloodlineAccess.get(caster).wolf().latentGene() && caster.refusedOnBothChannels(GeneGiftRules.WRONG_CASTER), "a human worked it: " + caster.heard());
            } finally {
                wolf.discard();
                BloodlineAccess.set(wolf, BloodlineState.NONE);
            }
        } finally {
            remove(helper, caster);
            human.discard();
            BloodlineAccess.set(caster, BloodlineState.NONE);
        }
        helper.succeed();
    }

    private static List<ItemStack> items(RecordingPlayer giver) {
        return List.of(SiresBloodItem.of(giver.getUUID(), "Giver"), new ItemStack(item("minecraft:bone"), 4), new ItemStack(item("minecraft:amethyst_shard"), 2));
    }
}
