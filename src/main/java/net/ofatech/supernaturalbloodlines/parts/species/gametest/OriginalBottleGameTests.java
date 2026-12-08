package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.vampire.IDrinkBloodContext;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.parts.species.item.BottleBloodAction;
import net.ofatech.supernaturalbloodlines.parts.species.skill.ActionClock;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** R830: an Original or an Original hybrid bottles their own blood through the skill S-ORI-5, with a long cooldown and for more than half of the bar. Needs the supernatural part (the skill). */
@PrefixGameTestTemplate(false)
public final class OriginalBottleGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String SKILL = "S-ORI-5";

    private OriginalBottleGameTests() {
    }

    private static boolean skipped(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("supernatural")) {
            helper.succeed(); // no skills without the supernatural part
            return true;
        }
        return false;
    }

    private static ServerPlayer player(GameTestHelper helper, Species species, boolean skill, boolean vampire) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        if (vampire) {
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 4), "could not make a vampire");
        }
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).build());
        SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(skill ? Set.of(SKILL) : Set.of()).build());
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE, 2));
        p.setHealth(20f);
        return p;
    }

    private static void setBlood(ServerPlayer p, int wanted) {
        var vampire = VampirismAPI.vampirePlayer(p);
        int now = vampire.getBloodStats().getBloodLevel();
        if (wanted > now) {
            vampire.drinkBlood(wanted - now, 0f, new IDrinkBloodContext() {
                @Override
                public Optional<LivingEntity> getEntity() {
                    return Optional.empty();
                }

                @Override
                public Optional<ItemStack> getStack() {
                    return Optional.empty();
                }

                @Override
                public Optional<BlockState> getBlockState() {
                    return Optional.empty();
                }

                @Override
                public Optional<BlockPos> getBlockPos() {
                    return Optional.empty();
                }
            });
        } else if (wanted < now) {
            vampire.useBlood(now - wanted, true);
        }
    }

    private static int blood(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
    }

    private static int maxBlood(ServerPlayer p) {
        return VampirismAPI.vampirePlayer(p).getBloodStats().getMaxBlood();
    }

    private static ItemStack found(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(SpeciesRegistries.VAMPIRE_BLOOD.get())) {
                return p.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static int glass(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(Items.GLASS_BOTTLE)) {
                n += p.getInventory().getItem(i).getCount();
            }
        }
        return n;
    }

    private static String say(Component c) {
        return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(c);
    }

    private static void reset(ServerPlayer... players) {
        for (ServerPlayer p : players) {
            BloodlineAccess.set(p, BloodlineState.NONE);
            SupernaturalAccess.set(p, SupernaturalAccess.get(p).toBuilder().skills(Set.of()).build());
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalWithoutTheSkillHearsTheVagueLine(GameTestHelper helper) {
        if (skipped(helper)) {
            return;
        }
        ServerPlayer original = player(helper, Species.ORIGINAL, false, true);
        ServerPlayer hybrid = player(helper, Species.ORIGINAL_HYBRID, false, false);
        try {
            setBlood(original, maxBlood(original));
            for (ServerPlayer o : new ServerPlayer[] {original, hybrid}) {
                helper.assertTrue(!BottleBloodAction.INSTANCE.available(o), "an Original without the skill is offered the action");
                helper.assertTrue(BottleBloodAction.NOTHING.equals(say(BottleBloodAction.INSTANCE.trigger(o))), "heard " + say(BottleBloodAction.INSTANCE.trigger(o)));
                helper.assertTrue(found(o).isEmpty() && glass(o) == 2 && ActionClock.ready(o, ExtraActions.BOTTLE_BLOOD), "an Original without the skill paid for something");
            }
            helper.assertTrue(blood(original) == maxBlood(original), "the blood bar moved");
        } finally {
            reset(original, hybrid);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalWithTheSkillBottlesItSealedAndPaysMoreThanHalfTheBar(GameTestHelper helper) {
        if (skipped(helper)) {
            return;
        }
        ServerPlayer p = player(helper, Species.ORIGINAL, true, true);
        try {
            setBlood(p, maxBlood(p));
            int before = blood(p);
            helper.assertTrue(BottleBloodAction.INSTANCE.available(p), "an Original with the skill is not offered the action");
            helper.assertTrue(BottleBloodAction.INSTANCE.trigger(p) == null, "the action was refused: " + say(BottleBloodAction.INSTANCE.trigger(p)));
            BloodSource s = BloodStamp.read(found(p)).orElse(null);
            helper.assertTrue(s != null && s.kind() == BloodKind.ORIGINAL && s.id().equals(p.getUUID()) && !s.npc(), "the bottle is " + s);
            helper.assertTrue(glass(p) == 1, "glass bottles left: " + glass(p));
            helper.assertTrue((before - blood(p)) * 2 > maxBlood(p), "the bar dropped by only " + (before - blood(p)) + " of " + maxBlood(p));
            helper.assertTrue(p.getHealth() == 20f, "it cost health: " + p.getHealth());
            helper.assertTrue(SpeciesConfig.originalBottleBloodCooldownSeconds() == 1200 && ActionClock.left(p, ExtraActions.BOTTLE_BLOOD) == 1200 * 20
                    && BottleBloodAction.INSTANCE.cooldownTicks(p) == 1200 * 20, "the cooldown is " + ActionClock.left(p, ExtraActions.BOTTLE_BLOOD));
            helper.assertTrue(ActionClock.usesToday(p, ExtraActions.BOTTLE_BLOOD) == 0, "it counted against the daily limit");
            helper.assertTrue(BottleBloodAction.COOLDOWN.equals(say(BottleBloodAction.INSTANCE.trigger(p))), "a second bottle came at once");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalWithTooLittleBloodIsRefusedAndPaysNothing(GameTestHelper helper) {
        if (skipped(helper)) {
            return;
        }
        ServerPlayer p = player(helper, Species.ORIGINAL, true, true);
        try {
            int cost = net.ofatech.supernaturalbloodlines.core.blood.BottleCost.of(maxBlood(p));
            setBlood(p, cost - 1);
            int before = blood(p);
            helper.assertTrue(BottleBloodAction.NEED_BLOOD.equals(say(BottleBloodAction.INSTANCE.trigger(p))), "heard " + say(BottleBloodAction.INSTANCE.trigger(p)));
            helper.assertTrue(blood(p) == before && glass(p) == 2 && found(p).isEmpty() && ActionClock.ready(p, ExtraActions.BOTTLE_BLOOD), "a refused action cost something");
            setBlood(p, cost);
            helper.assertTrue(BottleBloodAction.INSTANCE.trigger(p) == null && blood(p) == 0, "exactly the cost did not work, blood " + blood(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anOriginalHybridPaysItsThirstSealedAsAnOriginalHybrid(GameTestHelper helper) {
        if (skipped(helper)) {
            return;
        }
        ServerPlayer p = player(helper, Species.ORIGINAL_HYBRID, true, false);
        try {
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().thirst(20).build());
            helper.assertTrue(BottleBloodAction.INSTANCE.available(p), "an Original hybrid with the skill is not offered the action");
            helper.assertTrue(BottleBloodAction.INSTANCE.trigger(p) == null, "the action was refused: " + say(BottleBloodAction.INSTANCE.trigger(p)));
            BloodSource s = BloodStamp.read(found(p)).orElse(null);
            helper.assertTrue(s != null && s.kind() == BloodKind.ORIGINAL_HYBRID && s.id().equals(p.getUUID()), "the bottle is " + s);
            helper.assertTrue((20 - BloodlineAccess.get(p).thirst()) * 2 > 20 && BloodlineAccess.get(p).thirst() >= 0, "the thirst is " + BloodlineAccess.get(p).thirst());
            helper.assertTrue(p.getHealth() == 20f && glass(p) == 1, "health " + p.getHealth() + ", glass " + glass(p));
            helper.assertTrue(ActionClock.left(p, ExtraActions.BOTTLE_BLOOD) == 1200 * 20 && ActionClock.usesToday(p, ExtraActions.BOTTLE_BLOOD) == 0, "cooldown or day count wrong");
            ActionClock.start(p, ExtraActions.BOTTLE_BLOOD, 0);
            int low = net.ofatech.supernaturalbloodlines.core.blood.BottleCost.of(20) - 1;
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().thirst(low).build());
            helper.assertTrue(BottleBloodAction.NEED_BLOOD.equals(say(BottleBloodAction.INSTANCE.trigger(p))), "heard " + say(BottleBloodAction.INSTANCE.trigger(p)));
            helper.assertTrue(BloodlineAccess.get(p).thirst() == low && glass(p) == 1, "a refused action cost something");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theNoteQuotesTheCooldownAndTheCostToAnOriginalOnly(GameTestHelper helper) {
        ServerPlayer original = player(helper, Species.ORIGINAL, false, false);
        ServerPlayer heretic = player(helper, Species.HERETIC, false, false);
        try {
            var args = ((TranslatableContents) BottleBloodAction.INSTANCE.note(original).getContents()).getArgs();
            helper.assertTrue(args.length == 3 && args[0].equals(11) && args[1].equals(20) && args[2].equals(SpeciesConfig.originalBottleBloodCooldownSeconds()),
                    "the Original's note quotes " + java.util.Arrays.toString(args));
            var plain = ((TranslatableContents) BottleBloodAction.INSTANCE.note(heretic).getContents()).getArgs();
            helper.assertTrue(plain.length == 3 && plain[1].equals(SpeciesConfig.bottleBloodCooldownSeconds()), "a heretic's note quotes " + java.util.Arrays.toString(plain));
            helper.assertTrue(BottleBloodAction.INSTANCE.note(null).equals(BottleBloodAction.INSTANCE.note()), "no viewer reads the plain note");
        } finally {
            reset(original, heretic);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainVampireKindKeepsTheOldAction(GameTestHelper helper) {
        ServerPlayer p = player(helper, Species.HERETIC, false, true);
        try {
            int before = blood(p);
            helper.assertTrue(BottleBloodAction.INSTANCE.available(p), "a heretic is not offered the action");
            helper.assertTrue(BottleBloodAction.INSTANCE.trigger(p) == null, "the action was refused");
            helper.assertTrue(BloodStamp.read(found(p)).map(BloodSource::kind).orElse(null) == BloodKind.HERETIC, "the bottle is not sealed Heretic");
            helper.assertTrue(p.getHealth() == 20f - (float) SpeciesConfig.bottleBloodHealthCost() && blood(p) == before, "health " + p.getHealth() + ", blood " + blood(p));
            helper.assertTrue(SpeciesConfig.bottleBloodCooldownSeconds() == 60 && ActionClock.left(p, ExtraActions.BOTTLE_BLOOD) == 60 * 20, "the cooldown is " + ActionClock.left(p, ExtraActions.BOTTLE_BLOOD));
            helper.assertTrue(ActionClock.usesToday(p, ExtraActions.BOTTLE_BLOOD) == 1, "the use was not counted");
        } finally {
            reset(p);
        }
        helper.succeed();
    }
}
