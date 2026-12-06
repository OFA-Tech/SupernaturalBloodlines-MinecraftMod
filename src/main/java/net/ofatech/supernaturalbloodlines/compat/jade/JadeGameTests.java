package net.ofatech.supernaturalbloodlines.compat.jade;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.block.CocoonBlock;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;
import net.ofatech.supernaturalbloodlines.shared.compat.JadeShare;

/**
 * What the Jade providers send, read from the same functions the providers call. With Vampirism absent the blood tests have nothing to run and pass; the
 * matrix sets with Vampirism are where they have teeth.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class JadeGameTests {
    private static final RipperState HELD = new RipperState(true, true, true, true, 4242);

    private JadeGameTests() {
    }

    private static boolean vampirism() {
        return ModList.get().isLoaded("vampirism");
    }

    private static ServerPlayer vampire(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("vampirism"), "the test needs Vampirism");
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }

    private static void onlyOurKeys(GameTestHelper helper, CompoundTag tag) {
        helper.assertTrue(JadeShare.KEYS.containsAll(tag.getAllKeys()), "a provider sent a key that is not ours: " + tag.getAllKeys());
    }

    @GameTest(template = "empty")
    public static void aVampireSeesTheBloodOfAMobAndNothingElse(GameTestHelper helper) {
        if (!vampirism()) {
            helper.succeed();
            return;
        }
        ServerPlayer viewer = vampire(helper);
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        CompoundTag tag = BloodSource.collect(viewer, villager);
        helper.assertTrue(tag.contains(JadeShare.BLOOD) && tag.contains(JadeShare.MAX) && tag.getInt(JadeShare.MAX) > 0, "a vampire was sent no blood of a villager: " + tag);
        helper.assertTrue(tag.getAllKeys().equals(java.util.Set.of(JadeShare.BLOOD, JadeShare.MAX)), "more than the blood was sent: " + tag.getAllKeys());
        onlyOurKeys(helper, tag);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aViewerWhoIsNotAVampireIsSentNothing(GameTestHelper helper) {
        if (!vampirism()) {
            helper.succeed();
            return;
        }
        ServerPlayer human = TestPlayers.create(helper);
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        helper.assertTrue(BloodSource.collect(human, villager).isEmpty(), "a human was sent the blood of a villager");
        helper.succeed();
    }

    /** The hidden state of a player (a held Ripper gene, an Original's line, a form) is never in what a vampire is sent about that player. */
    @GameTest(template = "empty")
    public static void nothingIsSentAboutAPlayerWhateverTheyHide(GameTestHelper helper) {
        if (!vampirism()) {
            helper.succeed();
            return;
        }
        ServerPlayer viewer = vampire(helper);
        ServerPlayer other = TestPlayers.create(helper);
        BloodlineAccess.set(other, BloodlineState.NONE.toBuilder().ripper(HELD).build());
        helper.assertTrue(BloodSource.collect(viewer, other).isEmpty(), "a vampire was sent something about a player with a hidden gene: " + BloodSource.collect(viewer, other));
        ServerPlayer fellowVampire = vampire(helper);
        helper.assertTrue(BloodSource.collect(viewer, fellowVampire).isEmpty(), "a vampire was sent the blood of another vampire");
        helper.assertTrue(BloodSource.collect(viewer, viewer).isEmpty(), "a vampire was sent their own blood by the mob line");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCocoonLineIsTheViewersOwnAnswerOnly(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms") || !EnabledParts.isEnabled("enchantedTensura")) {
            helper.succeed();
            return;
        }
        ServerPlayer opened = TestPlayers.create(helper);
        ServerPlayer waiting = TestPlayers.create(helper);
        helper.assertTrue(FormService.unlock(opened, CocoonBlock.ROUTE), "could not open the route for the test");
        CompoundTag mine = CocoonSource.collect(opened);
        CompoundTag theirs = CocoonSource.collect(waiting);
        helper.assertTrue(mine.getBoolean(JadeShare.COCOON_OPEN), "the player who opened it was told it is not open");
        helper.assertTrue(!theirs.getBoolean(JadeShare.COCOON_OPEN) && theirs.contains(JadeShare.COCOON_OPEN), "another player was told it is open: " + theirs);
        onlyOurKeys(helper, mine);
        onlyOurKeys(helper, theirs);
        helper.assertTrue(mine.getAllKeys().size() == 1, "the cocoon line carries more than its flag: " + mine.getAllKeys());
        helper.succeed();
    }
}
