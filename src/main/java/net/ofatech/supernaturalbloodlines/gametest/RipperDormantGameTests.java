package net.ofatech.supernaturalbloodlines.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.shared.supernatural.RipperFeedHook;

/**
 * The Ripper gene is dormant, never lost (R395): its data is part of the saved bloodline whatever is on, and with the species part off nothing acts on
 * it. Runs in every matrix run; the {@code partsOff=species} set and the sets without Vampirism or Enchanted are the ones that prove the off side.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class RipperDormantGameTests {
    private static final RipperState HELD = new RipperState(true, true, true, true, 4242);

    private RipperDormantGameTests() {
    }

    @GameTest(template = "empty")
    public static void theGeneIsSavedAndLoadedWhateverIsOn(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.BLOODLINE, BloodlineState.NONE.toBuilder().ripper(HELD).build());
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(BloodlineAccess.get(loaded).ripper().equals(HELD), "the Ripper state was dropped: " + BloodlineAccess.get(loaded).ripper());
        helper.succeed();
    }

    /**
     * A pin, and said to be one (panel round 1, #15): it passes when the part is on (it asserts nothing then) and only has teeth in the
     * {@code partsOff=species} set, where the hook is the empty default: a held gene changes nothing and nothing happens to the victim. That the
     * hook is NOT empty with the part on is asserted by the species tests that feed through it ({@code twoHudPressesOnOneVictimAreOneFeed},
     * {@code BiteHybridGameTests}), which would fail if {@code SpeciesPart} stopped installing it.
     */
    @GameTest(template = "empty")
    public static void withThePartOffAFeedChangesNothing(GameTestHelper helper) {
        if (EnabledParts.isEnabled("species")) {
            helper.succeed(); // the on side is RipperFeedGameTests.twoHudPressesOnOneVictimAreOneFeed and BiteHybridGameTests: the same hook there is a Ripper feed
            return;
        }
        ServerPlayer biter = TestPlayers.create(helper);
        BloodlineAccess.set(biter, BloodlineState.NONE.toBuilder().ripper(HELD).build());
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        RipperFeedHook.bite(biter, villager);
        helper.assertTrue(villager.isAlive() && BloodlineAccess.get(biter).ripper().equals(HELD), "a feed changed something with the species part off");
        helper.assertTrue(!biter.hasEffect(MobEffects.WEAKNESS) && !biter.hasEffect(MobEffects.DAMAGE_BOOST), "an effect was given with the species part off");
        helper.succeed();
    }
}
