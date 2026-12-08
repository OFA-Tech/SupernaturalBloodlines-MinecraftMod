package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLink;
import net.ofatech.supernaturalbloodlines.core.witch.WitchMagic;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.SpellZones;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCasting;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchCooldowns;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchLinks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/** R878: Link magic. Two witches pool their mana and cast 10% harder for a minute; a refusal is one line whatever the cause and never tells what the target is. Needs Enchanted. */
@PrefixGameTestTemplate(false)
public final class WitchLinkGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String REFUSED = "supernaturalbloodlines.witch.refused.link";
    private static final String STARTED = "supernaturalbloodlines.witch.link.started";
    private static WitchPurse.Magicule savedPurse;

    private WitchLinkGameTests() {
    }

    private static RecordingPlayer player(GameTestHelper helper, Species species, double x, double mana, String... skills) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        if (WitchPurse.get() != null) {
            savedPurse = WitchPurse.get();
            WitchPurse.set(null);
        }
        p.setPos(helper.absoluteVec(new Vec3(x, 2, 0.5)));
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of(skills)).build());
        p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE.begun(mana));
        WitchCooldowns.clear(p);
        return p;
    }

    private static ExtraActions.Action action() {
        return ExtraActions.get(WitchLinks.ACTION_ID).orElseThrow(() -> new AssertionError("the Link magic action is not installed"));
    }

    private static String key(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    private static void clean(GameTestHelper helper, ServerPlayer... players) {
        if (savedPurse != null) {
            WitchPurse.set(savedPurse);
            savedPurse = null;
        }
        WitchLinks.reset();
        WitchLinks.overrideDuration(null);
        SpellZones.reset();
        for (ServerPlayer p : players) {
            WitchCooldowns.clear(p);
            p.setShiftKeyDown(false);
            BloodlineAccess.set(p, BloodlineState.NONE);
            SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
            p.setData(ModAttachments.WITCH_MAGIC, WitchMagic.NONE);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchLinksWithASneakingWitchAndOnlyThoseTwoAreToldWhoWithTheCooldownOnTheCaster(GameTestHelper helper) {
        RecordingPlayer a = player(helper, Species.WITCH, 1.5, 100);
        RecordingPlayer b = player(helper, Species.WITCH, 4.5, 100);
        RecordingPlayer outsider = player(helper, Species.WITCH, 2.5, 100);
        try {
            b.setShiftKeyDown(true);
            helper.assertTrue(action().available(a) && action().available(b), "the action is not offered to a witch");
            outsider.clearMessages();
            Component refusal = action().trigger(a, b);
            helper.assertTrue(refusal == null, "the link was refused: " + key(refusal));
            helper.assertTrue(WitchLinks.linked(a) && WitchLinks.linked(b) && WitchLinks.partner(a) == b && WitchLinks.partner(b) == a, "the two are not linked to each other");
            helper.assertTrue(a.received(STARTED) && b.received(STARTED), "the two were not told: " + a.heard() + " / " + b.heard());
            helper.assertTrue(!outsider.heardAnyMessage() && !WitchLinks.linked(outsider), "a third witch heard of the link: " + outsider.heard());
            helper.assertTrue(WitchCooldowns.left(a, "link_magic") == WitchLink.COOLDOWN_TICKS && WitchCooldowns.left(b, "link_magic") == 0, "the cooldown is not 5 minutes on the caster alone");
            helper.assertTrue(action().cooldownLeft(a) == WitchLink.COOLDOWN_TICKS && action().cooldownTicks(a) == WitchLink.COOLDOWN_TICKS, "the wheel does not show the cooldown");
        } finally {
            clean(helper, a, b, outsider);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyRefusedLinkIsTheSameLineCostsNothingAndTellsNoOneWhatTheTargetIs(GameTestHelper helper) {
        RecordingPlayer a = player(helper, Species.WITCH, 1.5, 100);
        RecordingPlayer sneakingHuman = player(helper, Species.NONE, 3.5, 0);
        RecordingPlayer notSneaking = player(helper, Species.WITCH, 4.5, 100);
        RecordingPlayer far = player(helper, Species.WITCH, 12.5, 100);
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setPos(helper.absoluteVec(new Vec3(2.5, 2, 0.5)));
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        try {
            sneakingHuman.setShiftKeyDown(true);
            far.setShiftKeyDown(true);
            RecordingPlayer[] others = {sneakingHuman, notSneaking, far};
            for (RecordingPlayer other : others) {
                other.clearMessages();
            }
            Set<String> lines = new java.util.HashSet<>();
            LivingEntity[] targets = {null, sneakingHuman, notSneaking, far, zombie, a};
            for (LivingEntity t : targets) {
                lines.add(key(action().trigger(a, t)));
                helper.assertTrue(!WitchLinks.linked(a) && WitchCooldowns.ready(a, "link_magic"), "a refused link left a mark (target " + t + ")");
            }
            helper.assertTrue(lines.equals(Set.of(REFUSED)), "the refusals differ by cause, so one tells what the target is: " + lines);
            for (RecordingPlayer other : others) {
                helper.assertTrue(!other.heardAnyMessage() && !WitchLinks.linked(other), "the target of a refused link was told or linked: " + other.heard());
            }
            helper.assertTrue(action().trigger(sneakingHuman, a) != null && !WitchLinks.linked(a), "a human started a link");
        } finally {
            zombie.discard();
            clean(helper, a, sneakingHuman, notSneaking, far);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void linkedWitchesPayFromBothPoolsTheCastersFirst(GameTestHelper helper) {
        RecordingPlayer a = player(helper, Species.WITCH, 1.5, 5, "S-SPL-3");
        RecordingPlayer b = player(helper, Species.WITCH, 3.5, 50, "S-SPL-3");
        try {
            helper.assertTrue(key(WitchCasting.cast(a, SpellCatalogue.byKey("scutum"), null)).equals("supernaturalbloodlines.witch.refused.no_mana"), "control: 5 mana paid a 15 mana spell");
            b.setShiftKeyDown(true);
            helper.assertTrue(action().trigger(a, b) == null, "the link was refused");
            helper.assertTrue(WitchCasting.cast(a, SpellCatalogue.byKey("scutum"), null) == null, "the pooled mana did not pay");
            helper.assertTrue(WitchMagicService.get(a).mana() == 0 && Math.abs(WitchMagicService.get(b).mana() - 40) < 1e-6,
                    "the pools are " + WitchMagicService.get(a).mana() + " and " + WitchMagicService.get(b).mana() + ", expected 0 and 40");
            WitchCooldowns.clear(a);
            helper.assertTrue(WitchCasting.cast(a, SpellCatalogue.byKey("scutum"), null) == null && Math.abs(WitchMagicService.get(b).mana() - 25) < 1e-6, "the second pooled cast was not paid from the partner's pool: " + WitchMagicService.get(b).mana());
            WitchMagicService.set(b, WitchMagicService.get(b).withMana(0));
            WitchCooldowns.clear(a);
            helper.assertTrue(key(WitchCasting.cast(a, SpellCatalogue.byKey("scutum"), null)).equals("supernaturalbloodlines.witch.refused.no_mana") && WitchMagicService.get(a).mana() == 0,
                    "a cast the two pools could not pay was not refused or cost something");
        } finally {
            clean(helper, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLinkMakesBothWitchesSpellsHitTenPercentHarder(GameTestHelper helper) {
        RecordingPlayer a = player(helper, Species.WITCH, 1.5, 100, "S-SPL-9");
        RecordingPlayer b = player(helper, Species.WITCH, 3.5, 100, "S-SPL-9");
        Zombie z1 = zombie(helper, 1.5, 6.5);
        Zombie z2 = zombie(helper, 3.5, 6.5);
        Zombie z3 = zombie(helper, 5.5, 6.5);
        try {
            helper.assertTrue(WitchCasting.cast(a, SpellCatalogue.byKey("stone_cannon"), z1) == null, "the unlinked cast was refused");
            helper.assertTrue(Math.abs((20 - z1.getHealth()) - 8) < 1e-3, "control: an unlinked Stone Cannon dealt " + (20 - z1.getHealth()));
            b.setShiftKeyDown(true);
            helper.assertTrue(action().trigger(a, b) == null, "the link was refused");
            WitchCooldowns.clear(a);
            helper.assertTrue(WitchCasting.cast(a, SpellCatalogue.byKey("stone_cannon"), z2) == null && Math.abs((20 - z2.getHealth()) - 8.8) < 1e-3, "the caster's linked cast dealt " + (20 - z2.getHealth()) + ", not 8.8");
            helper.assertTrue(WitchCasting.cast(b, SpellCatalogue.byKey("stone_cannon"), z3) == null && Math.abs((20 - z3.getHealth()) - 8.8) < 1e-3, "the partner's linked cast dealt " + (20 - z3.getHealth()) + ", not 8.8");
        } finally {
            z1.discard();
            z2.discard();
            z3.discard();
            clean(helper, a, b);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLinkEndsAtSixteenBlocksOnDeathWhenEitherCancelsAndWhenTheMinuteIsUp(GameTestHelper helper) {
        RecordingPlayer a = player(helper, Species.WITCH, 1.5, 100);
        RecordingPlayer b = player(helper, Species.WITCH, 3.5, 100);
        try {
            b.setShiftKeyDown(true);
            // within 16 blocks it holds
            helper.assertTrue(action().trigger(a, b) == null, "the link was refused");
            b.setPos(helper.absoluteVec(new Vec3(15.5, 2, 0.5)));
            WitchLinks.tickForTest(helper.getLevel().getServer());
            helper.assertTrue(WitchLinks.linked(a) && WitchLinks.linked(b), "the link ended at 14 blocks");
            // past 16 blocks it ends, for both, and says so
            b.setPos(helper.absoluteVec(new Vec3(20.5, 2, 0.5)));
            WitchLinks.tickForTest(helper.getLevel().getServer());
            helper.assertTrue(!WitchLinks.linked(a) && !WitchLinks.linked(b), "the link held at 19 blocks");
            helper.assertTrue(a.received("supernaturalbloodlines.witch.link.ended.range") && b.received("supernaturalbloodlines.witch.link.ended.range"), "the two were not told why: " + a.heard());
            // death
            b.setPos(helper.absoluteVec(new Vec3(3.5, 2, 0.5)));
            WitchCooldowns.clear(a);
            helper.assertTrue(action().trigger(a, b) == null, "the second link was refused");
            NeoForge.EVENT_BUS.post(new LivingDeathEvent(b, helper.getLevel().damageSources().generic()));
            helper.assertTrue(!WitchLinks.linked(a) && !WitchLinks.linked(b), "a death did not end the link");
            // the partner cancels
            WitchCooldowns.clear(a);
            helper.assertTrue(action().trigger(a, b) == null, "the third link was refused");
            helper.assertTrue(action().trigger(b, null) == null, "the partner's cancel was refused");
            helper.assertTrue(!WitchLinks.linked(a) && !WitchLinks.linked(b) && a.received("supernaturalbloodlines.witch.link.ended.cancelled"), "the partner could not cancel");
            // the caster cancels, the minute
            WitchCooldowns.clear(a);
            helper.assertTrue(action().trigger(a, b) == null && action().trigger(a, null) == null && !WitchLinks.linked(b), "the caster could not cancel");
            WitchCooldowns.clear(a);
            WitchLinks.overrideDuration(0);
            helper.assertTrue(action().trigger(a, b) == null, "a link of no length was refused");
            WitchLinks.tickForTest(helper.getLevel().getServer());
            helper.assertTrue(!WitchLinks.linked(a) && a.received("supernaturalbloodlines.witch.link.ended.time"), "the minute did not end it: " + a.heard());
        } finally {
            clean(helper, a, b);
        }
        helper.succeed();
    }

    private static Zombie zombie(GameTestHelper helper, double x, double z) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setPos(helper.absoluteVec(new Vec3(x, 2, z)));
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }
}
