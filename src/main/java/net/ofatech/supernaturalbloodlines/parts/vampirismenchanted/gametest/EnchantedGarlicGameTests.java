package net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.EnchantedGarlic;

/** Enchanted's garlic crop hurts a vampire standing in it as Vampirism's garlic does (owner pick, batch A). */
@PrefixGameTestTemplate(false)
public final class EnchantedGarlicGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation GARLIC_EFFECT = net.ofatech.supernaturalbloodlines.shared.vampirism.VampirismIds.GARLIC_EFFECT;

    private EnchantedGarlicGameTests() {
    }

    private static boolean garlicked(ServerPlayer p) {
        return p.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT).orElseThrow());
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGrownEnchantedGarlicCropHurtsAVampireOnly(GameTestHelper helper) {
        CropBlock crop = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("enchanted", "garlic"));
        ServerPlayer vampire = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        ServerPlayer human = TestPlayers.create(helper);
        BlockPos at = vampire.blockPosition();
        try {
            helper.getLevel().setBlock(at, crop.getStateForAge(0), 2);
            helper.assertTrue(!EnchantedGarlic.touch(vampire) && !garlicked(vampire), "a seedling hurt a vampire");
            helper.getLevel().setBlock(at, crop.getStateForAge(crop.getMaxAge() - 2), 2);
            helper.assertTrue(!EnchantedGarlic.touch(vampire) && !garlicked(vampire), "a crop three stages from ripe hurt a vampire");
            // the last two stages hurt, as Vampirism's crop (age above 5 of 7)
            helper.getLevel().setBlock(at, crop.getStateForAge(crop.getMaxAge() - 1), 2);
            helper.assertTrue(EnchantedGarlic.touch(vampire) && garlicked(vampire), "a crop one stage from ripe did not hurt a vampire");
            vampire.removeAllEffects();
            helper.getLevel().setBlock(at, crop.getStateForAge(crop.getMaxAge()), 2);
            helper.assertTrue(EnchantedGarlic.touch(vampire) && garlicked(vampire), "a grown Enchanted garlic crop did not hurt a vampire");
            human.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            helper.assertTrue(!EnchantedGarlic.touch(human) && !garlicked(human), "Enchanted garlic hurt a human");
        } finally {
            helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }
}
