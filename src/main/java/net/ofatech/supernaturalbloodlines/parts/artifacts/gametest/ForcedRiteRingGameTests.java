package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.speciesrites.rite.ForcedRites;

import static net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport.*;

/** Standing inside a closed Mountain Ash ring is a way to be forced (R516): the ring of R482 around the circle's centre. */
@PrefixGameTestTemplate(false)
public final class ForcedRiteRingGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ForcedRiteRingGameTests() {
    }

    private static void ring(GameTestHelper helper, boolean closed) {
        for (int x = 3; x <= 13; x++) {
            for (int z = 3; z <= 13; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 8; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (int i = 6; i <= 10; i++) {
            for (BlockPos p : new BlockPos[] {new BlockPos(i, 1, 6), new BlockPos(i, 1, 10), new BlockPos(6, 1, i), new BlockPos(10, 1, i)}) {
                helper.setBlock(p, MountainAsh.LINE.get());
            }
        }
        if (!closed) {
            helper.setBlock(new BlockPos(6, 1, 8), Blocks.AIR);
        }
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aPlayerInsideAClosedAshRingIsForcedAndOneInAnOpenRingIsNot(GameTestHelper helper) {
        if (type(helper, "rite_of_kindred_magic") == null) {
            helper.succeed(); // needs the species rites part
            return;
        }
        RecordingPlayer subject = RecordingPlayer.createPvpAware(helper);
        RecordingPlayer caster = RecordingPlayer.createPvpAware(helper);
        place(helper, subject);
        place(helper, caster);
        caster.setPos(Vec3.atBottomCenterOf(centre(helper)).add(2, 1, 0)); // inside the ring, off the centre
        try {
            BloodlineAccess.set(caster, BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).magic(MagicGenes.NONE.withRolled(true)).build());
            BloodlineAccess.set(subject, BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build());
            List<ItemStack> items = List.of(new ItemStack(item("enchanted:spirit_of_otherwhere")), new ItemStack(item("minecraft:amethyst_shard"), 4), new ItemStack(item("minecraft:diamond"), 2));
            TestPlayers.withPvp(helper.getLevel(), true, () -> {
                ring(helper, false);
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), caster.getUUID(), "rite_of_kindred_magic") == 1.0, "an open ring forced someone");
                ring(helper, true);
                helper.assertTrue(ForcedRites.costFactor(helper.getLevel(), centre(helper), caster.getUUID(), "rite_of_kindred_magic") == 1.5, "a closed ring did not force");
                start(helper, "rite_of_kindred_magic", caster, items);
                helper.assertTrue(BloodlineAccess.get(subject).magic().witch() && BloodlineAccess.get(subject).revealedGenes().contains(Genes.WITCH), "the gene was not forced inside the ring: " + subject.heard());
                helper.assertTrue(subject.received(ForcedRites.FORCED_ON) && !caster.received(ForcedRites.FORCED_ON), "the victim, and only the victim, was told: " + subject.heard());
            });
        } finally {
            remove(helper, caster);
            remove(helper, subject);
            BloodlineAccess.set(caster, BloodlineState.NONE);
            BloodlineAccess.set(subject, BloodlineState.NONE);
        }
        helper.succeed();
    }
}
