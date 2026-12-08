package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.boss.CloakAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.SpellZones;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/**
 * R879-R882: the second set of witch spells. Phasmatos Tribum holds what mountain ash holds (the ash list, bosses too) and lets witches and humans through; Pain infliction follows
 * the PvP and claim rules; Ostende mihi maleficas shows witch kinds to the caster only and never a hidden one; Revelio lunaris reads the moon; Desiccation is the Ancient magic trait's.
 * Needs Enchanted. A tagged zombie stands in for a vampire and for a creature of the ash list: nothing here needs another mod.
 */
@PrefixGameTestTemplate(false)
public final class WitchSpellSetTwoGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String REFUSED = "supernaturalbloodlines.witch.refused.";
    private static final String ASH = "sb_test_ash";
    private static final String VAMPIRE = "sb_test_vampire";
    private static boolean registered;
    private static WitchPurse.Magicule savedPurse;

    private WitchSpellSetTwoGameTests() {
    }

    private static void standIns() {
        if (!registered) {
            registered = true;
            Supernatural.register(e -> e.getTags().contains(VAMPIRE), e -> e.getTags().contains(VAMPIRE), e -> e.getTags().contains(VAMPIRE));
            Supernatural.registerAshBound(e -> e.getTags().contains(ASH));
        }
    }

    private static SpellCatalogue.Spell spell(String key) {
        return SpellCatalogue.byKey(key);
    }

    private static String key(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    private static RecordingPlayer witch(GameTestHelper helper, Species species, MagicGenes genes, double x, String... skills) {
        return configure(helper, RecordingPlayer.create(helper), species, genes, x, skills);
    }

    private static RecordingPlayer configure(GameTestHelper helper, RecordingPlayer p, Species species, MagicGenes genes, double x, String... skills) {
        standIns();
        if (WitchPurse.get() != null) {
            savedPurse = WitchPurse.get();
            WitchPurse.set(null);
        }
        p.setPos(helper.absoluteVec(new Vec3(x, 2, 0.5)));
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).magic(genes).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of(skills)).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
        WitchCooldowns.clear(p);
        return p;
    }

    private static Zombie zombie(GameTestHelper helper, double x, double z, String... tags) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setPos(helper.absoluteVec(new Vec3(x, 2, z)));
        zombie.setNoAi(true);
        for (String t : tags) {
            zombie.addTag(t);
        }
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static void look(ServerPlayer p, LivingEntity target) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
    }

    private static double mana(ServerPlayer p) {
        return WitchMagicService.get(p).mana();
    }

    private static void clean(ServerPlayer p, LivingEntity... others) {
        if (savedPurse != null) {
            WitchPurse.set(savedPurse);
            savedPurse = null;
        }
        SpellZones.reset();
        SpellZones.overridePainSpacing(null);
        WitchCooldowns.clear(p);
        CloakAccess.set(p, 0L);
        BloodlineAccess.set(p, BloodlineState.NONE);
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        for (LivingEntity e : others) {
            e.discard();
        }
    }

    private static void teleport(GameTestHelper helper, LivingEntity e, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 2, z));
        e.teleportTo(at.x, at.y, at.z);
    }

    // ---- the nodes ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theFourNodesTeachTheFourSpellsAndTheTraitGivesTheFifth(GameTestHelper helper) {
        for (String key : new String[] {"phasmatos_tribum", "pain_infliction", "ostende_mihi", "revelio_lunaris", "desiccation"}) {
            helper.assertTrue(ExtraActions.get(WitchCasting.id(spell(key))).isPresent(), key + " is not an action");
        }
        RecordingPlayer none = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5);
        RecordingPlayer learned = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-14", "S-SPL-15", "S-SPL-16", "S-SPL-17");
        try {
            for (String key : new String[] {"phasmatos_tribum", "pain_infliction", "ostende_mihi", "revelio_lunaris"}) {
                helper.assertTrue(!WitchCasting.available(none, spell(key)) && WitchCasting.available(learned, spell(key)), key + " is not gated by its node");
                helper.assertTrue(key(WitchCasting.cast(none, spell(key), null)).equals(REFUSED + "not_learned"), key + " was cast without its node");
            }
            helper.assertTrue(!WitchCasting.available(learned, spell("desiccation")), "the ancient spell is learned on a node");
        } finally {
            clean(none);
            clean(learned);
        }
        helper.succeed();
    }

    // ---- Phasmatos Tribum ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void phasmatosTribumHoldsTheAshListBothWaysAndLetsWitchesAndHumansThrough(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-14");
        RecordingPlayer sister = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5);
        RecordingPlayer human = witch(helper, Species.NONE, MagicGenes.NONE, 1.5);
        Zombie boss = zombie(helper, 1.5, 9.5, ASH);
        Zombie trapped = zombie(helper, 1.5, 2.5, ASH);
        Zombie plain = zombie(helper, 1.5, 10.5);
        try {

            helper.assertTrue(WitchCasting.cast(caster, spell("phasmatos_tribum"), null) == null, "the cast was refused");
            helper.assertTrue(Math.abs(mana(caster) - 70) < 1e-6, "Tribum cost " + (100 - mana(caster)) + ", expected 30");
            helper.assertTrue(SpellZones.zones() == 1 && SpellZones.longestZoneTicks() == 600, "the dome does not last 30 seconds: " + SpellZones.longestZoneTicks());
            // outside creatures of the ash list are held out; the one inside at the cast is held in; everyone else passes
            teleport(helper, boss, 1.5, 3.5);
            teleport(helper, plain, 1.5, 3.5);
            teleport(helper, sister, 1.5, 3.5);
            teleport(helper, human, 1.5, 3.5);
            teleport(helper, trapped, 1.5, 5.5);
            SpellZones.tickForTest(helper.getLevel().getServer());
            double radius = 5.0;
            helper.assertTrue(boss.position().distanceTo(caster.position()) > radius - 0.01, "a creature of the ash list (a boss) crossed the dome: " + boss.position().distanceTo(caster.position()));
            helper.assertTrue(trapped.position().distanceTo(caster.position()) <= radius + 0.01, "a creature of the ash list left the dome: " + trapped.position().distanceTo(caster.position()));
            helper.assertTrue(plain.position().distanceTo(caster.position()) < 4.5, "an ordinary creature was pushed by the dome: " + plain.position().distanceTo(caster.position()));
            helper.assertTrue(sister.position().distanceTo(caster.position()) < 4.5 && human.position().distanceTo(caster.position()) < 4.5, "a witch or a human was pushed by the dome");

        } finally {
            clean(caster, boss, trapped, plain);
            clean(sister);
            clean(human);
        }
        helper.succeed();
    }

    // ---- Pain infliction ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void painStunsAndHurtsOverThreePulsesAndAFiredWitchCostsNothingWithNoTarget(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-15");
        Zombie plain = zombie(helper, 1.5, 6.5);
        Zombie prey = zombie(helper, 3.5, 6.5, VAMPIRE);
        try {
            helper.assertTrue(key(WitchCasting.cast(caster, spell("pain_infliction"), null)).equals(REFUSED + "no_target") && mana(caster) == 100 && WitchCooldowns.ready(caster, "pain_infliction"),
                    "a cast with no target cost something");
            SpellZones.overridePainSpacing(0);
            look(caster, plain);
            helper.assertTrue(WitchCasting.cast(caster, spell("pain_infliction"), plain) == null, "the cast on a plain creature was refused");
            helper.assertTrue(Math.abs((20 - plain.getHealth()) - 1.5) < 1e-3, "the first pulse on a plain creature dealt " + (20 - plain.getHealth()) + ", expected 1.5");
            helper.assertTrue(plain.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && plain.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() >= 5, "the target is not stunned");
            for (int i = 0; i < 3; i++) {
                plain.invulnerableTime = 0; // the pulses are a second apart in the game: here they come in one tick
                SpellZones.tickForTest(helper.getLevel().getServer());
            }
            helper.assertTrue(Math.abs((20 - plain.getHealth()) - 4.5) < 1e-3, "three pulses dealt " + (20 - plain.getHealth()) + ", expected 4.5");
            WitchCooldowns.clear(caster);
            look(caster, prey);
            helper.assertTrue(WitchCasting.cast(caster, spell("pain_infliction"), prey) == null, "the cast on a supernatural creature was refused");
            helper.assertTrue(Math.abs((20 - prey.getHealth()) - 3) < 1e-3, "the first pulse on a supernatural creature dealt " + (20 - prey.getHealth()) + ", expected 3");
        } finally {
            clean(caster, plain, prey);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void painFollowsThePvpRulesLikeEveryAttackSpell(GameTestHelper helper) {
        RecordingPlayer caster = configure(helper, RecordingPlayer.createPvpAware(helper), Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-15");
        RecordingPlayer victim = RecordingPlayer.createPvpAware(helper);
        victim.setPos(helper.absoluteVec(new Vec3(1.5, 2, 5.5)));
        try {
            net.ofatech.supernaturalbloodlines.gametest.TestPlayers.withPvp(helper.getLevel(), false, () -> {
                helper.assertTrue(key(WitchCasting.cast(caster, spell("pain_infliction"), victim)).equals(REFUSED + "refused"), "PvP off: a player was hurt or the refusal was wrong");
            });
            helper.assertTrue(victim.getHealth() == victim.getMaxHealth() && mana(caster) == 100 && WitchCooldowns.ready(caster, "pain_infliction"), "a refused pain cost or hurt something");
            net.ofatech.supernaturalbloodlines.gametest.TestPlayers.withPvp(helper.getLevel(), true, () -> {
                look(caster, victim);
                helper.assertTrue(WitchCasting.cast(caster, spell("pain_infliction"), victim) == null, "PvP on: the cast was refused");
            });
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "PvP on: nothing was dealt");
        } finally {
            victim.discard();
            clean(caster);
            BloodlineAccess.set(victim, BloodlineState.NONE);
        }
        helper.succeed();
    }

    // ---- Ostende mihi maleficas ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sensingShowsWitchKindsToTheCasterAloneAndNeverAHiddenOne(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-16");
        RecordingPlayer witchNear = witch(helper, Species.WITCH, MagicGenes.NONE, 5.5);
        RecordingPlayer siphoner = witch(helper, Species.SIPHONER, MagicGenes.NONE, 8.5);
        RecordingPlayer tribrid = witch(helper, Species.TRIBRID, MagicGenes.NONE, 10.5);
        RecordingPlayer human = witch(helper, Species.NONE, MagicGenes.NONE, 6.5);
        RecordingPlayer cloaked = witch(helper, Species.WITCH, MagicGenes.NONE, 7.5);
        RecordingPlayer masked = witch(helper, Species.WITCH, MagicGenes.NONE, 9.5);
        RecordingPlayer invisible = witch(helper, Species.WITCH, MagicGenes.NONE, 11.5);
        RecordingPlayer far = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5);
        try {
            far.setPos(helper.absoluteVec(new Vec3(1.5, 2, 30.5)));
            masked.setPos(helper.absoluteVec(new Vec3(1.5, 2, 20.5))); // the mist hides whoever stands in it: well away from the others
            join(helper, caster, witchNear, siphoner, tribrid, human, cloaked, masked, invisible, far);
            CloakAccess.set(cloaked, cloaked.level().getGameTime() + 1000);
            invisible.setInvisible(true);
            SpellZones.zone(SpellZones.Kind.MIST, masked, masked.position(), 2.0, 200);
            SpellZones.tickForTest(helper.getLevel().getServer());
            helper.assertTrue(SpellZones.masked(masked), "setup: Deep Mist did not hide the witch");
            RecordingPlayer[] others = {witchNear, siphoner, tribrid, human, cloaked, masked, invisible, far};
            for (RecordingPlayer other : others) {
                other.clearMessages();
            }
            helper.assertTrue(WitchCasting.cast(caster, spell("ostende_mihi"), null) == null, "the cast was refused");
            helper.assertTrue(Math.abs(mana(caster) - 90) < 1e-6, "sensing cost " + (100 - mana(caster)) + ", expected 10");
            Set<java.util.UUID> seen = SpellZones.sensed(caster);
            helper.assertTrue(seen.equals(Set.of(witchNear.getUUID(), siphoner.getUUID(), tribrid.getUUID())), "the caster senses " + seen.size() + " creatures, not the three witch kinds in range and in view");
            helper.assertTrue(SpellZones.sensed(witchNear).isEmpty() && SpellZones.sensed(human).isEmpty(), "someone else was shown the outlines");
            for (RecordingPlayer other : others) {
                // The incantation is audible to nearby players; the sensing results are private.
                helper.assertTrue(other.heardKeys().isEmpty(), "a creature that was sensed (or not) was told: " + other.heard());
            }
            CloakAccess.set(witchNear, witchNear.level().getGameTime() + 1000);
            SpellZones.tickForTest(helper.getLevel().getServer());
            helper.assertTrue(!SpellZones.sensed(caster).contains(witchNear.getUUID()), "a witch who cloaked herself after the cast is still shown");
        } finally {
            leave(helper, caster, witchNear, siphoner, tribrid, human, cloaked, masked, invisible, far);
            clean(caster);
            for (RecordingPlayer other : new RecordingPlayer[] {witchNear, siphoner, tribrid, human, cloaked, masked, invisible, far}) {
                invisibleOff(other);
                clean(other);
            }
        }
        helper.succeed();
    }

    private static void invisibleOff(ServerPlayer p) {
        p.setInvisible(false);
    }

    /** FakePlayers are not in the level, which is where a sensing spell looks for players. */
    private static void join(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer p : players) {
            helper.getLevel().addNewPlayer(p);
        }
    }

    private static void leave(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer p : players) {
            helper.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sensingWithNoWitchInRangeCostsNothing(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-16");
        RecordingPlayer human = witch(helper, Species.NONE, MagicGenes.NONE, 4.5);
        try {
            join(helper, caster, human);
            helper.assertTrue(key(WitchCasting.cast(caster, spell("ostende_mihi"), null)).equals(REFUSED + "no_target"), "nothing to sense did not say so");
            helper.assertTrue(mana(caster) == 100 && WitchCooldowns.ready(caster, "ostende_mihi") && SpellZones.sensed(caster).isEmpty(), "a sensing that found nothing cost something");
        } finally {
            leave(helper, caster, human);
            clean(caster);
            clean(human);
        }
        helper.succeed();
    }

    // ---- Revelio lunaris ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void revelioTellsThePhaseAndTheDaysToTheFullMoonForAlmostNothing(GameTestHelper helper) {
        RecordingPlayer caster = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-17");
        ServerLevel level = helper.getLevel();
        long saved = level.getDayTime();
        try {
            level.setDayTime(6000 + 24000L * 3);
            helper.assertTrue(WitchCasting.cast(caster, spell("revelio_lunaris"), null) == null, "the cast was refused");
            helper.assertTrue(Math.abs(mana(caster) - 99) < 1e-6, "Revelio cost " + (100 - mana(caster)) + ", expected 1");
            Component said = caster.message("supernaturalbloodlines.witch.revelio");
            helper.assertTrue(said != null && said.getContents() instanceof TranslatableContents t && t.getArgs().length == 2 && Integer.valueOf(5).equals(t.getArgs()[1]),
                    "on a waning crescent the full moon is 5 days away: " + (said == null ? caster.heard() : said.toString()));
            WitchCooldowns.clear(caster);
            level.setDayTime(6000 + 24000L * 8);
            helper.assertTrue(WitchCasting.cast(caster, spell("revelio_lunaris"), null) == null && caster.received("supernaturalbloodlines.witch.revelio.full"), "the full moon was not announced: " + caster.heard());
        } finally {
            level.setDayTime(saved);
            clean(caster);
        }
        helper.succeed();
    }

    // ---- Desiccation: the Ancient magic spell ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void desiccationBelongsToTheAncientMagicTraitAndWeakensAVampireNotAnOriginal(GameTestHelper helper) {
        MagicGenes ancient = MagicGenes.NONE.withLine("", Set.of(Genes.TRAIT_ANCIENT_MAGIC));
        RecordingPlayer caster = witch(helper, Species.WITCH, ancient, 1.5);
        RecordingPlayer plain = witch(helper, Species.WITCH, MagicGenes.NONE, 1.5, "S-SPL-1");
        RecordingPlayer human = witch(helper, Species.NONE, ancient, 1.5);
        Zombie vampire = zombie(helper, 1.5, 6.5, VAMPIRE);
        Zombie other = zombie(helper, 3.5, 6.5);
        RecordingPlayer original = witch(helper, Species.ORIGINAL, MagicGenes.NONE, 1.5);
        original.setPos(helper.absoluteVec(new Vec3(5.5, 2, 6.5)));
        try {
            helper.assertTrue(WitchCasting.available(caster, spell("desiccation")), "a witch with Ancient magic cannot cast the ancient spell");
            helper.assertTrue(!WitchCasting.available(plain, spell("desiccation")) && !WitchCasting.available(human, spell("desiccation")), "the spell is available to a witch without the trait, or to a human with it");
            helper.assertTrue(key(WitchCasting.cast(plain, spell("desiccation"), vampire)).equals(REFUSED + "not_learned"), "a witch without the trait cast it");
            look(caster, other);
            helper.assertTrue(WitchCasting.cast(caster, spell("desiccation"), other) != null && mana(caster) == 100, "a creature that is no vampire was desiccated, or it cost something");
            look(caster, vampire);
            helper.assertTrue(WitchCasting.cast(caster, spell("desiccation"), vampire) == null, "the cast on a vampire was refused");
            helper.assertTrue(Math.abs(mana(caster) - 40) < 1e-6, "Desiccation cost " + (100 - mana(caster)) + ", expected 60");
            helper.assertTrue(vampire.hasEffect(MobEffects.WEAKNESS) && vampire.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && vampire.hasEffect(MobEffects.DIG_SLOWDOWN), "the vampire is not withered");
            WitchCooldowns.clear(caster);
            caster.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(100));
            var weakBefore = original.getEffect(MobEffects.WEAKNESS);
            float healthBefore = original.getHealth();
            Component refusal = WitchCasting.cast(caster, spell("desiccation"), original);
            helper.assertTrue(refusal != null, "an Original was desiccated by a spell");
            helper.assertTrue(original.getHealth() == healthBefore && mana(caster) == 100 && original.getEffect(MobEffects.WEAKNESS) == weakBefore, "a refused cast hurt the Original or cost: health " + original.getHealth() + " mana " + mana(caster));
        } finally {
            clean(caster, vampire, other);
            clean(plain);
            clean(human);
            clean(original);
        }
        helper.succeed();
    }
}
