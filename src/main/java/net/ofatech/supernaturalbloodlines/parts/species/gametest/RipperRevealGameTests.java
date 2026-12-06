package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperReveal;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.RevelationRiteFactory;

import static net.ofatech.supernaturalbloodlines.parts.species.gametest.DoppelgangerRiteGameTests.taglock;
import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/** How the Ripper gene is discovered (R394, R474): the Rite of Revelation reveals and reports it like any gene, a hunter's sense tells the Ripper, nobody else hears anything. */
@PrefixGameTestTemplate(false)
public final class RipperRevealGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final RipperState CARRIER = new RipperState(true, true, false, true, 0);
    private static final RipperState ROLLED_NO = new RipperState(false, true, false, true, 0);

    private RipperRevealGameTests() {
    }

    private static boolean told(BloodlineState s, String key) {
        net.minecraft.network.chat.Component report = net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.RevelationRiteFactory.report(s, null);
        return report.getSiblings().stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals(key));
    }

    private static boolean discovered(ServerPlayer p) {
        return BloodlineAccess.get(p).revealedGenes().contains(Genes.RIPPER);
    }

    private static boolean skip(GameTestHelper helper) {
        if (type(helper, "rite_of_revelation") == null) {
            helper.succeed(); // gated on the species part
            return true;
        }
        return false;
    }

    private static RecordingPlayer subject(GameTestHelper helper, RipperState state) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        place(helper, p);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().ripper(state).build());
        return p;
    }

    private static void reveal(GameTestHelper helper, ServerPlayer caster, ServerPlayer owner) {
        start(helper, "rite_of_revelation", caster, List.of(taglock(owner.getUUID())));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRiteRevealsTheRipperToItsSubjectAndOnlyTheSubject(GameTestHelper helper) {
        if (!net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("speciesRites")) { // the rite is Enchanted data of the species rites part
            helper.succeed();
            return;
        }
        if (skip(helper)) {
            return;
        }
        RecordingPlayer caster = RecordingPlayer.create(helper);
        place(helper, caster);
        RecordingPlayer carrier = subject(helper, CARRIER);
        RecordingPlayer notCarrier = subject(helper, ROLLED_NO);
        RecordingPlayer never = subject(helper, RipperState.NONE);
        try {
            reveal(helper, caster, carrier);
            helper.assertTrue(carrier.received(RevelationRiteFactory.HEADER) && told(BloodlineAccess.get(carrier), RipperReveal.YES), "the carrier was not told yes");
            helper.assertTrue(discovered(carrier), "a carrier did not discover the gene");
            helper.assertTrue(!caster.received(RevelationRiteFactory.HEADER) && !discovered(caster), "the caster was told or discovered something: " + caster.heard());
            reveal(helper, caster, notCarrier);
            helper.assertTrue(told(BloodlineAccess.get(notCarrier), RipperReveal.NO) && !told(BloodlineAccess.get(notCarrier), RipperReveal.YES), "a rolled non-carrier was not told no");
            helper.assertTrue(discovered(notCarrier), "a rolled non-carrier did not discover the gene (as a No)");
            reveal(helper, caster, never);
            helper.assertTrue(!told(BloodlineAccess.get(never), RipperReveal.YES) && !told(BloodlineAccess.get(never), RipperReveal.NO), "a player who was never rolled got a Ripper line");
            helper.assertTrue(!discovered(never), "a gene nobody rolled was revealed");
            helper.assertTrue(!caster.received(RevelationRiteFactory.HEADER) && !discovered(caster), "the caster was told by a later rite: " + caster.heard());
        } finally {
            remove(helper, caster);
            remove(helper, carrier);
            remove(helper, notCarrier);
            remove(helper, never);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theRiteSaysNothingOfTheRipperWhileTheSettingIsOff(GameTestHelper helper) {
        if (!net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("speciesRites")) { // the rite is Enchanted data of the species rites part
            helper.succeed();
            return;
        }
        if (skip(helper)) {
            return;
        }
        RecordingPlayer carrier = subject(helper, CARRIER);
        SpeciesConfig.overrideRipperEnabled(false);
        try {
            reveal(helper, carrier, carrier);
            helper.assertTrue(!told(BloodlineAccess.get(carrier), RipperReveal.YES), "told with the setting off");
            helper.assertTrue(!discovered(carrier), "revealed with the setting off");
            helper.assertTrue(BloodlineAccess.get(carrier).ripper().equals(CARRIER), "the state changed with the setting off");
        } finally {
            SpeciesConfig.overrideRipperEnabled(null);
            remove(helper, carrier);
        }
        helper.succeed();
    }

    private static RecordingPlayer inLevel(GameTestHelper helper, RecordingPlayer p) {
        helper.getLevel().addNewPlayer(p);
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHuntersSenseTellsTheRipperOnceAndTheHunterNothing(GameTestHelper helper) {
        RecordingPlayer hunter = RecordingPlayer.create(helper);
        BloodlineAccess.set(hunter, BloodlineState.NONE.toBuilder().species(Species.HUNTER_OF_THE_FIVE).markKills(5).build());
        RecordingPlayer ripper = subject(helper, new RipperState(true, true, true, false, 0));
        RecordingPlayer bystander = subject(helper, ROLLED_NO);
        RecordingPlayer known = subject(helper, new RipperState(true, true, true, true, 0));
        BloodlineAccess.reveal(known, Genes.RIPPER);
        inLevel(helper, hunter);
        inLevel(helper, ripper);
        inLevel(helper, bystander);
        inLevel(helper, known);
        try {
            List<Integer> ids = List.of(ripper.getId(), bystander.getId(), known.getId());
            RipperReveal.sensed(hunter, ids);
            helper.assertTrue(ripper.count(RipperReveal.INSTINCT) == 1 && discovered(ripper), "the Ripper was not told once: " + ripper.heard());
            RipperReveal.sensed(hunter, ids);
            helper.assertTrue(ripper.count(RipperReveal.INSTINCT) == 1, "the Ripper was told twice");
            helper.assertTrue(hunter.heardKeys().isEmpty(), "the hunter was told something: " + hunter.heard());
            helper.assertTrue(bystander.heardKeys().isEmpty() && known.heardKeys().isEmpty(), "someone else was told: " + bystander.heard() + " / " + known.heard());
            helper.assertTrue(BloodlineAccess.get(hunter).ripper().equals(RipperState.NONE) && BloodlineAccess.get(hunter).revealedGenes().isEmpty(), "the hunter's own data changed");
            helper.assertTrue(!discovered(bystander), "a rolled non-carrier discovered the gene by a hunter's sense");
        } finally {
            for (Entity e : new Entity[] {hunter, ripper, bystander, known}) {
                helper.getLevel().removePlayerImmediately((ServerPlayer) e, Entity.RemovalReason.DISCARDED);
            }
        }
        helper.succeed();
    }

    /** The wiring: a real sense tick of a hunter with the kills reaches the Ripper through {@code HunterInstinct.onSense}, so deleting the registration fails this. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSenseTickReachesTheRipperThroughTheRegisteredHook(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ServerPlayer hunter = HunterMarkGameTests.marked(helper, 5);
        ServerPlayer ripper = HunterMarkGameTests.vampire(helper);
        net.minecraft.world.phys.Vec3 home = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5));
        hunter.setPos(home);
        ripper.setPos(home.add(3, 0, 0));
        BloodlineAccess.set(ripper, BloodlineAccess.get(ripper).toBuilder().ripper(new RipperState(true, true, true, false, 0)).build());
        helper.getLevel().addNewPlayer(ripper);
        try {
            HunterMarkGameTests.online(hunter);
            net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterInstinct.overrideRange(8.0);
            net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterInstinct.tick(server, 40);
            helper.assertTrue(discovered(ripper), "the sense tick never reached the Ripper: " + BloodlineAccess.get(ripper).ripper());
            helper.assertTrue(BloodlineAccess.get(hunter).ripper().equals(RipperState.NONE), "the hunter's own data changed");
        } finally {
            net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterInstinct.overrideRange(null);
            HunterMarkGameTests.clearHooks();
            helper.getLevel().removePlayerImmediately(ripper, Entity.RemovalReason.DISCARDED);
            HunterMarkGameTests.reset(hunter, ripper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHuntersSenseTellsNobodyWhileTheSettingIsOff(GameTestHelper helper) {
        RecordingPlayer hunter = RecordingPlayer.create(helper);
        RecordingPlayer ripper = subject(helper, new RipperState(true, true, true, false, 0));
        inLevel(helper, hunter);
        inLevel(helper, ripper);
        SpeciesConfig.overrideRipperEnabled(false);
        try {
            RipperReveal.sensed(hunter, List.of(ripper.getId()));
            helper.assertTrue(ripper.heardKeys().isEmpty() && !discovered(ripper), "told with the setting off");
        } finally {
            SpeciesConfig.overrideRipperEnabled(null);
            helper.getLevel().removePlayerImmediately(hunter, Entity.RemovalReason.DISCARDED);
            helper.getLevel().removePlayerImmediately(ripper, Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }
}
