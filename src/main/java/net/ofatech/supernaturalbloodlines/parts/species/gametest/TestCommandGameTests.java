package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.doppelganger.DoppelgangerGene;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.SiresBloodItem;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle;

/**
 * {@code /supernaturalbloodlines edit @s ...} (the operator's test tree), driven through the dispatcher on a test player, who is the {@code @s} target. Runs with Vampirism alone:
 * what needs Werewolves is in {@link TestCommandWerewolfGameTests}, and here the same commands must be missing without it.
 */
@PrefixGameTestTemplate(false)
public final class TestCommandGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TestCommandGameTests() {
    }

    static int op(ServerPlayer p, SirelineCommandGameTests.Capture out, String command) {
        return SirelineCommandGameTests.run(p, 2, out, "edit @s " + command);
    }

    static void reset(ServerPlayer p) {
        var h = VampirismAPI.factionPlayerHandler(p);
        if (h.getCurrentFaction() != null) {
            h.leaveFaction(false);
        }
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    static boolean has(ServerPlayer p, net.minecraft.world.item.Item item) {
        return find(p, item) != null;
    }

    static ItemStack find(ServerPlayer p, net.minecraft.world.item.Item item) {
        List<ItemStack> all = new ArrayList<>(p.getInventory().items);
        all.addAll(p.getInventory().offhand);
        return all.stream().filter(s -> s.is(item)).findFirst().orElse(null);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWhoIsNotAnOperatorIsRefused(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        try {
            for (int permission : new int[]{0, 1}) {
                var out = new SirelineCommandGameTests.Capture();
                int r = SirelineCommandGameTests.run(p, permission, out, "edit @s gene werewolf true");
                helper.assertTrue(r == 0 && !BloodlineAccess.get(p).wolf().latentGene(), "permission " + permission + " ran a test command: " + out.text());
                helper.assertTrue(SirelineCommandGameTests.run(p, permission, new SirelineCommandGameTests.Capture(), "edit @s species vampire") == 0
                        && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null, "permission " + permission + " changed the species");
            }
            var out = new SirelineCommandGameTests.Capture();
            helper.assertTrue(op(p, out, "gene werewolf true") == 1 && BloodlineAccess.get(p).wolf().latentGene(), "an operator was refused: " + out.text());
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void genesAreSetRevealedAndHiddenAndTheLoginRollKeepsThem(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "gene werewolf true") == 1 && op(p, out, "gene doppelganger true") == 1 && op(p, out, "gene ripper true") == 1, out.text());
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(s.wolf().latentGene() && s.wolf().geneRolled(), "the werewolf gene is not set and rolled");
            helper.assertTrue(s.doppelgangerGene() && s.doppelgangerRolled(), "the doppelgänger gene is not set and rolled");
            helper.assertTrue(s.ripper().gene() && s.ripper().rolled(), "the Ripper gene is not set and rolled");
            helper.assertTrue(s.revealedGenes().isEmpty(), "setting a gene revealed it");
            // the roll at login must not overwrite what the command set
            DoppelgangerGene.useRoll(() -> 0.99);
            RipperLifecycle.useRoll(() -> 0.99);
            try {
                DoppelgangerGene.onLogin(p);
                RipperLifecycle.recheck(p);
            } finally {
                DoppelgangerGene.resetRoll();
                RipperLifecycle.resetRoll();
            }
            s = BloodlineAccess.get(p);
            helper.assertTrue(s.doppelgangerGene() && s.ripper().gene(), "the login roll overwrote a gene set by the command");

            helper.assertTrue(op(p, out, "gene reveal ripper") == 1 && BloodlineAccess.get(p).revealedGenes().equals(java.util.Set.of(Genes.RIPPER)), "reveal ripper: " + BloodlineAccess.get(p).revealedGenes());
            helper.assertTrue(op(p, out, "gene reveal all") == 1 && BloodlineAccess.get(p).revealedGenes().containsAll(Genes.ALL), "reveal all");
            helper.assertTrue(op(p, out, "gene hide werewolf") == 1 && !BloodlineAccess.get(p).revealedGenes().contains(Genes.WEREWOLF), "hide werewolf");
            helper.assertTrue(op(p, out, "gene hide all") == 1 && BloodlineAccess.get(p).revealedGenes().isEmpty(), "hide all");
            helper.assertTrue(op(p, out, "gene doppelganger false") == 1 && !BloodlineAccess.get(p).doppelgangerGene(), "doppelganger false");
            var shown = new SirelineCommandGameTests.Capture();
            helper.assertTrue(op(p, shown, "gene show") == Genes.ALL.size() && shown.got.size() == Genes.ALL.size(), "gene show: " + shown.text());
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void speciesIsMadeThroughTheOutcomePaths(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        var handler = VampirismAPI.factionPlayerHandler(p);
        try {
            helper.assertTrue(op(p, out, "species vampire") == 1 && handler.getCurrentFaction() == VReference.VAMPIRE_FACTION
                    && BloodlineAccess.get(p).species() == Species.NONE, "vampire: " + out.text());
            helper.assertTrue(op(p, out, "species original") == 1 && BloodlineAccess.get(p).species() == Species.ORIGINAL
                    && handler.getCurrentFaction() == VReference.VAMPIRE_FACTION, "original: " + out.text());
            helper.assertTrue(BloodlineAccess.get(p).turnedAt() > 0, "the species was not stamped by the rules (a raw write)");
            helper.assertTrue(op(p, out, "species human") == 1 && handler.getCurrentFaction() == null && BloodlineAccess.get(p).species() == Species.NONE, "human: " + out.text());
            helper.assertTrue(op(p, out, "species witch") == 1 && BloodlineAccess.get(p).species() == Species.WITCH && BloodlineAccess.get(p).witchLayer(), "witch: " + out.text());
            helper.assertTrue(op(p, out, "species heretic") == 1 && BloodlineAccess.get(p).species() == Species.HERETIC
                    && handler.getCurrentFaction() == VReference.VAMPIRE_FACTION, "heretic: " + out.text());
            helper.assertTrue(op(p, out, "species augustine") == 1 && BloodlineAccess.get(p).species() == Species.AUGUSTINE, "augustine: " + out.text());
            helper.assertTrue(op(p, out, "species ghoul") == 1 && BloodlineAccess.get(p).ghoul(), "ghoul: " + out.text());
            helper.assertTrue(op(p, out, "species hunter") == 1 && handler.getCurrentFaction() == VReference.HUNTER_FACTION, "hunter: " + out.text());
            helper.assertTrue(op(p, out, "species hunter_of_the_five") == 1 && BloodlineAccess.get(p).species() == Species.HUNTER_OF_THE_FIVE, "hunter of the five: " + out.text());
            helper.assertTrue(op(p, out, "species show") == 1, "species show");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theTurningStartsAndCompletesAndFails(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        ServerPlayer doomed = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "turning start klaus") == 1, "turning start: " + out.text());
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(s.inTurning() && NpcOriginal.KLAUS.uuid().equals(s.pendingSire()), "the turning did not start with Klaus as the sire to be: " + s);
            helper.assertTrue(op(p, out, "turning time 123") == 1 && BloodlineAccess.get(p).turningTicksLeft() == 123, "turning time");
            helper.assertTrue(op(p, out, "turning complete") == 1 && !BloodlineAccess.get(p).inTurning()
                    && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION, "turning complete: " + out.text());

            helper.assertTrue(op(doomed, out, "turning start") == 1 && BloodlineAccess.get(doomed).inTurning(), "turning start for the second");
            helper.assertTrue(op(doomed, out, "turning fail") == 1 && !BloodlineAccess.get(doomed).inTurning() && doomed.isDeadOrDying(), "turning fail: " + out.text());
            helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "turning complete") == 0, "completing a turning that is not running did not refuse");
        } finally {
            reset(p);
            reset(doomed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void bloodBottlesAreSealedWithTheKindAndSireBloodWithTheSource(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "blood give klaus") == 1, out.text());
            BloodSource klaus = BloodStamp.read(find(p, SpeciesRegistries.VAMPIRE_BLOOD.get())).orElseThrow();
            helper.assertTrue(klaus.kind() == BloodKind.ORIGINAL_HYBRID && klaus.id().equals(NpcOriginal.KLAUS.uuid()) && klaus.npc(), "Klaus's bottle: " + klaus);
            p.getInventory().clearContent();
            for (String kind : List.of("tribrid", "hybrid", "heretic", "original", "common", "elijah")) {
                helper.assertTrue(op(p, out, "blood give " + kind) == 1, kind + ": " + out.text());
            }
            BloodKind[] kinds = p.getInventory().items.stream().filter(s -> s.is(SpeciesRegistries.VAMPIRE_BLOOD.get()))
                    .map(s -> BloodStamp.read(s).orElseThrow().kind()).toArray(BloodKind[]::new);
            helper.assertTrue(List.of(kinds).equals(List.of(BloodKind.TRIBRID, BloodKind.HYBRID, BloodKind.HERETIC, BloodKind.ORIGINAL, BloodKind.COMMON_VAMPIRE, BloodKind.ORIGINAL)),
                    "the kinds sealed: " + List.of(kinds));
            helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "blood give potion") == 0, "an unknown kind was given");

            helper.assertTrue(op(p, out, "blood sires elijah") == 1, out.text());
            ItemStack sires = find(p, SpeciesRegistries.SIRES_BLOOD.get());
            UUID source = SiresBloodItem.sourceOf(sires);
            helper.assertTrue(NpcOriginal.ELIJAH.uuid().equals(source) && SiresBloodItem.isDrinkable(sires), "Sire's Blood of Elijah: " + source);

            long now = p.level().getGameTime();
            helper.assertTrue(op(p, out, "blood effect 30") == 1, out.text());
            long until = BloodlineAccess.get(p).vampireBloodUntil();
            helper.assertTrue(until >= now + 600 && until <= now + 602, "vampire blood until " + until + " at " + now);
            helper.assertTrue(op(p, out, "blood effect 0") == 1 && BloodlineAccess.get(p).vampireBloodUntil() == 0, "blood effect 0");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRipperWakesSleepsAndRegretsOnCommand(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "gene ripper true") == 1 && op(p, out, "species vampire") == 1, out.text());
            helper.assertTrue(op(p, out, "ripper wake") == 1 && BloodlineAccess.get(p).ripper().awake(), "ripper wake: " + out.text());
            helper.assertTrue(op(p, out, "ripper sleep") == 1 && !BloodlineAccess.get(p).ripper().awake() && BloodlineAccess.get(p).ripper().gene(), "ripper sleep");
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(BloodlineAccess.get(p).ripper().withAnimalSince(77)).build());
            helper.assertTrue(op(p, out, "ripper animalclock reset") == 1 && BloodlineAccess.get(p).ripper().animalSince() == 0, "animal clock");
            helper.assertTrue(op(p, out, "ripper remorse") == 1 && p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "remorse");
            helper.assertTrue(op(p, out, "ripper show") == 1, "ripper show");
        } finally {
            reset(p);
            p.removeAllEffects();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSireIsSetShownAndCleared(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "sire set klaus") == 1 && NpcOriginal.KLAUS.uuid().equals(BloodlineAccess.get(p).sire()), "sire set: " + out.text());
            var shown = new SirelineCommandGameTests.Capture();
            helper.assertTrue(op(p, shown, "sire show") == 1 && shown.text().contains("sire.show") && shown.text().contains("Klaus"), "sire show: " + shown.text());
            helper.assertTrue(op(p, out, "sire clear") == 1 && BloodlineAccess.get(p).sire() == null, "sire clear");
            helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "sire set nobody_is_called_this") == 0 && BloodlineAccess.get(p).sire() == null, "an unknown sire was set");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void groupTypeRitesAndSkillPointsAnswer(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        var out = new SirelineCommandGameTests.Capture();
        try {
            helper.assertTrue(op(p, out, "group type show") == 1 && out.text().contains("group.type"), "group type show: " + out.text());
            var rites = new SirelineCommandGameTests.Capture();
            op(p, rites, "rite list");
            helper.assertTrue(rites.text().contains("rites.command.list"), "rite list: " + rites.text());
            var bad = new SirelineCommandGameTests.Capture();
            helper.assertTrue(op(p, bad, "rite learn no_such_rite") == 0 && bad.text().contains("rites.command.unknown"), "rite learn of nothing: " + bad.text());
            if (EnabledParts.isEnabled("supernatural")) {
                int before = SupernaturalAccess.get(p).sp();
                helper.assertTrue(op(p, out, "sp add 5") == 1 && SupernaturalAccess.get(p).sp() == before + 5, "sp add");
            }
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theWerewolfCommandsAreMissingWithoutWerewolves(GameTestHelper helper) {
        if (ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.createMortal(helper);
        for (String command : List.of("species hybrid", "species tribrid", "species werewolf", "species original_hybrid", "transition start", "rank alpha", "spark give")) {
            var out = new SirelineCommandGameTests.Capture();
            helper.assertTrue(op(p, out, command) == 0 && out.text().contains("SYNTAX"), "edit @s " + command + " exists without Werewolves: " + out.text());
        }
        helper.assertTrue(op(p, new SirelineCommandGameTests.Capture(), "species vampire") == 1, "the Vampirism commands are missing");
        reset(p);
        helper.succeed();
    }
}
