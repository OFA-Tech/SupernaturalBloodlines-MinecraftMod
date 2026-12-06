package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.rite.GeneGiftRules;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.ForcedRites;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/**
 * Forced rites (R516): a rite that asks the one on the centre to sneak is worked on someone who cannot resist, for 1.5 times the power, and the victim
 * is told which rite it was. A healthy unwilling one, PvP off and the switch off are the generic refusal; the caster never learns anything of the target.
 * The Moonblood, Hybrid's Blood and Lineage are in {@link ForcedRiteWerewolfGameTests}; the closed ring is in the artifacts part's tests.
 */
@PrefixGameTestTemplate(false)
public final class ForcedRiteGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String FORCED = ForcedRites.FORCED_ON;

    private ForcedRiteGameTests() {
    }

    /** A caster and a subject on the centre, both able to be hurt by each other while PvP is on. */
    record Rig(RecordingPlayer caster, RecordingPlayer subject) {
    }

    static Rig rig(GameTestHelper helper, BloodlineState casterState, BloodlineState subjectState) {
        RecordingPlayer subject = RecordingPlayer.createPvpAware(helper);
        RecordingPlayer caster = RecordingPlayer.createPvpAware(helper);
        place(helper, subject);
        place(helper, caster);
        caster.setPos(Vec3.atBottomCenterOf(centre(helper)).add(6, 1, 0)); // off the centre: the subject is the one standing on it
        BloodlineAccess.set(caster, casterState);
        BloodlineAccess.set(subject, subjectState);
        return new Rig(caster, subject);
    }

    static void clean(GameTestHelper helper, Rig r) {
        Downed.clearForTest(r.subject());
        r.subject().setShiftKeyDown(false);
        remove(helper, r.caster());
        remove(helper, r.subject());
        BloodlineAccess.set(r.caster(), BloodlineState.NONE);
        BloodlineAccess.set(r.subject(), BloodlineState.NONE);
        SpeciesConfig.overrideForcedRites(null);
        clearDropped(helper);
    }

    static BloodlineState with(Species species, MagicGenes magic) {
        return BloodlineState.NONE.toBuilder().species(species).witchLayer(species == Species.WITCH).magic(magic).build();
    }

    static boolean skip(GameTestHelper helper, String rite) {
        if (type(helper, rite) == null) {
            helper.succeed(); // gated on the species rites part
            return true;
        }
        return false;
    }

    private static List<ItemStack> kindredItems() {
        return List.of(new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 4), new ItemStack(item("minecraft:diamond"), 2));
    }

    private static List<ItemStack> vesselItems() {
        return List.of(new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 2),
                new ItemStack(item("minecraft:fermented_spider_eye"), 2));
    }

    private static List<ItemStack> oldBloodItems() {
        ItemStack blood = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        BloodStamp.write(blood, new BloodSource(UUID.randomUUID(), "Source", false, BloodKind.ORIGINAL));
        return List.of(blood, new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 6), new ItemStack(item("minecraft:diamond"), 4));
    }

    private static List<ItemStack> bottle() {
        return List.of(new ItemStack(Items.GLASS_BOTTLE));
    }

    private static double factor(GameTestHelper helper, Rig r, String rite) {
        return ForcedRites.costFactor(helper.getLevel(), centre(helper), r.caster().getUUID(), rite);
    }

    // ---- who can be forced, and what it costs ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kindredMagicIsForcedOnSomeoneAtTheHealthLimitAndCostsOneAndAHalf(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, MagicGenes.NONE.withRolled(true)));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                r.subject().setHealth((float) (r.subject().getMaxHealth() * SpeciesConfig.forceFeedHealthLimit()));
                helper.assertTrue(factor(helper, r, "rite_of_kindred_magic") == SpeciesConfig.forcedRiteCostMultiplier() && SpeciesConfig.forcedRiteCostMultiplier() == 1.5,
                        "the cost factor was " + factor(helper, r, "rite_of_kindred_magic"));
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                BloodlineState s = BloodlineAccess.get(r.subject());
                helper.assertTrue(s.magic().witch() && s.revealedGenes().contains(Genes.WITCH), "the gene was not forced on them: " + s.magic());
                helper.assertTrue(r.subject().received(FORCED), "the victim was not told: " + r.subject().heard());
                helper.assertTrue(r.subject().received(net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.GeneGiftRiteFactory.GIVEN + Genes.WITCH), "the victim was not told of the gene");
                helper.assertTrue(!r.caster().received(FORCED), "the caster was handed the victim's line: " + r.caster().heard());
                helper.assertTrue(dropped(helper, "minecraft:diamond") == 0, "the diamonds came back from a good rite");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theDrainedVesselAndTheOldBloodAreForcedOnADownedPlayerAtFullHealth(GameTestHelper helper) {
        if (skip(helper, "rite_of_the_old_blood")) {
            return;
        }
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, MagicGenes.NONE.withRolled(true)));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                helper.assertTrue(Downed.isDowned(r.subject()) && r.subject().getHealth() == r.subject().getMaxHealth(), "setup: down at full health");
                start(helper, "rite_of_the_drained_vessel", r.caster(), vesselItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).magic().siphoner() && r.subject().received(FORCED), "the Drained Vessel was not forced: " + r.subject().heard());
                start(helper, "rite_of_the_old_blood", r.caster(), oldBloodItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).magic().lineage() && r.subject().countInChat(FORCED) == 2, "the Old Blood was not forced: " + r.subject().heard());
                helper.assertTrue(!r.caster().received(FORCED), "the caster was handed the victim's line");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHealthyUnwillingPlayerIsTheGenericRefusalAndTheCostStaysPlain(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, MagicGenes.NONE.withRolled(true)));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                BloodlineState before = BloodlineAccess.get(r.subject());
                r.subject().setHealth((float) (r.subject().getMaxHealth() * (SpeciesConfig.forceFeedHealthLimit() + 0.05)));
                helper.assertTrue(factor(helper, r, "rite_of_kindred_magic") == 1.0, "a healthy one would be charged the force");
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).equals(before), "a healthy unwilling player was given a gene");
                helper.assertTrue(r.caster().heard().equals(RiteTargets_NO_EFFECT), "the caster heard " + r.caster().heard());
                helper.assertTrue(r.subject().received(RiteTargets.SNEAK_TO_ACCEPT) && !r.subject().received(FORCED), "the subject was not asked to sneak: " + r.subject().heard());
                helper.assertTrue(dropped(helper, "minecraft:diamond") == 2, "the ingredients did not come back");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    private static final String RiteTargets_NO_EFFECT = net.ofatech.supernaturalbloodlines.shared.rite.RiteTell.NO_EFFECT;

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sneakingIsStillTheWillingWayAndIsNeverCharged(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, MagicGenes.NONE.withRolled(true)));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                r.subject().setShiftKeyDown(true);
                helper.assertTrue(factor(helper, r, "rite_of_kindred_magic") == 1.0, "a willing one was charged the force");
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).magic().witch() && !r.subject().received(FORCED), "the willing way was told as force: " + r.subject().heard());
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pvpOffAndTheSwitchOffRefuseAHelplessPlayer(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, MagicGenes.NONE.withRolled(true)));
        try {
            BloodlineState before = BloodlineAccess.get(r.subject());
            r.subject().setHealth(1f);
            TestPlayers.withPvp(helper.getLevel(), false, () -> {
                helper.assertTrue(factor(helper, r, "rite_of_kindred_magic") == 1.0, "PvP off: the force was charged");
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).equals(before) && r.caster().heard().equals(RiteTargets_NO_EFFECT), "PvP off: " + r.caster().heard());
                helper.assertTrue(dropped(helper, "minecraft:diamond") == 2, "PvP off: the ingredients did not come back");
            });
            clearDropped(helper);
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                SpeciesConfig.overrideForcedRites(false);
                helper.assertTrue(factor(helper, r, "rite_of_kindred_magic") == 1.0, "switch off: the force was charged");
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).equals(before), "switch off: a gene was forced");
                helper.assertTrue(r.subject().received(RiteTargets.SNEAK_TO_ACCEPT), "switch off: the subject was not asked to sneak");
                SpeciesConfig.overrideForcedRites(null);
                clearDropped(helper);
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).magic().witch(), "control: switched on again it works");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aForcedRefusalTellsTheCasterNothingOfTheVictimAndIsNotToldAsForce(GameTestHelper helper) {
        if (skip(helper, "rite_of_kindred_magic")) {
            return;
        }
        // the victim carries the Siphoner gene, so Kindred Magic refuses: the victim hears why, the caster the one generic line, and nobody is told of a force
        Rig r = rig(helper, with(Species.WITCH, MagicGenes.NONE.withRolled(true)), with(Species.NONE, new MagicGenes(false, true, false, true)));
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                BloodlineState before = BloodlineAccess.get(r.subject());
                Downed.startSnapped(r.subject(), 600);
                start(helper, "rite_of_kindred_magic", r.caster(), kindredItems());
                helper.assertTrue(BloodlineAccess.get(r.subject()).equals(before), "the refused gene changed them");
                helper.assertTrue(r.caster().heard().equals(RiteTargets_NO_EFFECT), "the caster learned something: " + r.caster().heard());
                helper.assertTrue(r.subject().countInChat(GeneGiftRules.EXCLUDED) == 1 && !r.subject().received(FORCED), "the victim heard " + r.subject().heard());
                helper.assertTrue(dropped(helper, "minecraft:diamond") == 2, "the ingredients did not come back");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRiteThatAsksNoConsentIsNeverChargedTheForce(GameTestHelper helper) {
        Rig r = rig(helper, BloodlineState.NONE, BloodlineState.NONE);
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                for (String rite : List.of("immortality", "cleansing_blood", "silver_moon", "rite_of_lineage_reveal", "augustine")) {
                    helper.assertTrue(factor(helper, r, rite) == 1.0, rite + " was charged the force");
                }
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    // ---- the blood rites ----

    private static List<ItemStack> bottlesOnTheCircle(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre(helper)).inflate(1.5)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(SpeciesRegistries.VAMPIRE_BLOOD.get())).toList();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void originalsBloodIsForcedFromADownedOriginalAndTheVictimIsTold(GameTestHelper helper) {
        if (skip(helper, "original_blood")) {
            return;
        }
        Rig r = rig(helper, BloodlineState.NONE, BloodlineState.NONE.toBuilder().species(Species.ORIGINAL).build());
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                helper.assertTrue(factor(helper, r, "original_blood") == 1.0, "a healthy Original was charged the force");
                start(helper, "original_blood", r.caster(), bottle());
                helper.assertTrue(bottlesOnTheCircle(helper).isEmpty() && r.caster().heard().equals(RiteTargets_NO_EFFECT), "a healthy Original gave blood: " + r.caster().heard());
                clearDropped(helper);
                Downed.startSnapped(r.subject(), 600);
                helper.assertTrue(factor(helper, r, "original_blood") == 1.5, "the force was not charged");
                start(helper, "original_blood", r.caster(), bottle());
                List<ItemStack> made = bottlesOnTheCircle(helper);
                helper.assertTrue(made.size() == 1 && BloodStamp.kindOf(made.get(0)) == BloodKind.ORIGINAL, "no bottle sealed as an Original's: " + made);
                helper.assertTrue(r.subject().received(FORCED), "the victim was not told: " + r.subject().heard());
                helper.assertTrue(!r.caster().received(FORCED), "the caster was handed the victim's line");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDownedHumanForcedForOriginalsBloodGivesNothingAndTheCasterHearsTheGenericLine(GameTestHelper helper) {
        if (skip(helper, "original_blood")) {
            return;
        }
        Rig r = rig(helper, BloodlineState.NONE, BloodlineState.NONE);
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                Downed.startSnapped(r.subject(), 600);
                start(helper, "original_blood", r.caster(), bottle());
                helper.assertTrue(bottlesOnTheCircle(helper).isEmpty(), "a human gave an Original's blood");
                helper.assertTrue(r.caster().heard().equals(RiteTargets_NO_EFFECT), "the caster learned what the victim is: " + r.caster().heard());
                helper.assertTrue(!r.subject().received(FORCED), "a failed rite was told as worked on them");
                helper.assertTrue(dropped(helper, "minecraft:glass_bottle") == 1, "the bottle did not come back");
            });
        } finally {
            clean(helper, r);
        }
        helper.succeed();
    }

    // ---- an NPC Original ----

    /** A creature that is an NPC Original to every rule (the data the boss entities set), desiccated or not, on the centre block. */
    private static LivingEntity npc(GameTestHelper helper, NpcOriginal which, boolean open) {
        LivingEntity npc = helper.spawn(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        ((net.minecraft.world.entity.Mob) npc).setNoAi(true);
        npc.setData(SpeciesRegistries.ORIGINAL_ROOT, which.id());
        npc.setData(SpeciesRegistries.NPC_OPEN, open);
        return npc;
    }

    private static void offCentre(GameTestHelper helper, RecordingPlayer caster) {
        place(helper, caster);
        caster.setPos(Vec3.atBottomCenterOf(centre(helper)).add(6, 1, 0));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void originalsBloodIsForcedFromADesiccatedNpcOriginalAndSealedAsThatOriginal(GameTestHelper helper) {
        if (skip(helper, "original_blood")) {
            return;
        }
        RecordingPlayer caster = RecordingPlayer.createPvpAware(helper);
        offCentre(helper, caster);
        LivingEntity mikael = npc(helper, NpcOriginal.MIKAEL, true);
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), caster.getUUID(), "original_blood") == 1.5, "the force was not charged");
                start(helper, "original_blood", caster, bottle());
                List<ItemStack> made = bottlesOnTheCircle(helper);
                helper.assertTrue(made.size() == 1, "no bottle: " + caster.heard());
                BloodSource source = BloodStamp.read(made.get(0)).orElse(null);
                helper.assertTrue(source != null && source.kind() == BloodKind.ORIGINAL && source.id().equals(NpcOriginal.MIKAEL.uuid()) && source.npc(),
                        "the bottle is not sealed as Mikael's: " + source);
                helper.assertTrue(caster.heard().isEmpty(), "the caster was told something: " + caster.heard());
            });
        } finally {
            mikael.discard();
            remove(helper, caster);
            BloodlineAccess.set(caster, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHealthyNpcOriginalAndTheSwitchOffGiveNothingAndTheCasterHearsTheGenericLine(GameTestHelper helper) {
        if (skip(helper, "original_blood")) {
            return;
        }
        RecordingPlayer caster = RecordingPlayer.createPvpAware(helper);
        offCentre(helper, caster);
        LivingEntity standing = npc(helper, NpcOriginal.KLAUS, false);
        try {
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), caster.getUUID(), "original_blood") == 1.0, "a healthy one was charged the force");
                start(helper, "original_blood", caster, bottle());
                helper.assertTrue(bottlesOnTheCircle(helper).isEmpty() && caster.heard().equals(RiteTargets_NO_EFFECT), "a healthy NPC Original gave blood: " + caster.heard());
                helper.assertTrue(dropped(helper, "minecraft:glass_bottle") == 1, "the bottle did not come back");
                clearDropped(helper);
                standing.setData(SpeciesRegistries.NPC_OPEN, true);
                SpeciesConfig.overrideForcedRites(false);
                start(helper, "original_blood", caster, bottle());
                helper.assertTrue(bottlesOnTheCircle(helper).isEmpty(), "switch off: a downed NPC Original gave blood");
            });
        } finally {
            SpeciesConfig.overrideForcedRites(null);
            standing.discard();
            remove(helper, caster);
            BloodlineAccess.set(caster, BloodlineState.NONE);
        }
        helper.succeed();
    }
}
