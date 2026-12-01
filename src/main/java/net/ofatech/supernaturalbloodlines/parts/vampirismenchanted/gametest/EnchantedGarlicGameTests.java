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
            helper.assertTrue(!EnchantedGarlic.touch(vampire) && !garlicked(vampire), "a crop two stages from ripe hurt a vampire");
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

    /** The garlic hit ends a vampire player's Disguise, as Vampirism's own garlic does. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theGarlicHitEndsAVampiresDisguise(GameTestHelper helper) {
        CropBlock crop = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("enchanted", "garlic"));
        ServerPlayer vampire = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(vampire).setFactionAndLevel(VReference.VAMPIRE_FACTION, 5), "could not make a vampire");
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("vampirism", "disguise_vampire");
        var action = net.ofatech.supernaturalbloodlines.parts.hud.action.FactionActions.byId(id);
        helper.assertTrue(action != null, "Vampirism has no disguise action");
        var handler = (de.teamlapen.vampirism.api.entity.player.actions.IActionHandler) VampirismAPI.factionPlayerHandler(vampire).getCurrentFactionPlayer().orElseThrow().getActionHandler();
        handler.unlockActions(java.util.List.of(action));
        String refused = net.ofatech.supernaturalbloodlines.parts.hud.action.FactionActions.toggleFor(vampire, id, -1);
        helper.assertTrue(refused == null && handler.isActionActive((de.teamlapen.vampirism.api.entity.player.actions.ILastingAction) action),
                "setup: the disguise did not start: " + refused);
        BlockPos at = vampire.blockPosition();
        try {
            helper.getLevel().setBlock(at, crop.getStateForAge(crop.getMaxAge()), 2);
            helper.assertTrue(EnchantedGarlic.touch(vampire), "the grown crop did not hurt the vampire");
            helper.assertTrue(!handler.isActionActive((de.teamlapen.vampirism.api.entity.player.actions.ILastingAction) action), "the garlic hit did not end the Disguise");
        } finally {
            helper.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        }
        helper.succeed();
    }

    /** The tick listener itself (EnchantedGarlic.register): a Vampirism vampire left standing in a grown crop gets the garlic effect within a poll. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 100)
    public static void aVampireLeftInAGrownCropIsHurtByTheTick(GameTestHelper helper) {
        CropBlock crop = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("enchanted", "garlic"));
        BlockPos at = new BlockPos(2, 2, 2);
        helper.setBlock(at.below(), Blocks.FARMLAND);
        helper.setBlock(at, crop.getStateForAge(crop.getMaxAge()));
        @SuppressWarnings("unchecked")
        net.minecraft.world.entity.Mob vampire = helper.spawnWithNoFreeWill(
                (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("vampirism:vampire")),
                new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY() - 1.0 / 16, at.getZ() + 0.5));
        // on the farmland's top (15/16 high), as a player in a field; no fall, so the farmland is never trampled to dirt (which breaks the crop)
        vampire.setNoGravity(true);
        helper.assertTrue(!vampire.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT).orElseThrow()), "setup: the vampire already has garlic");
        // the poll runs every 20 ticks of the mob's own age: 25 ticks always cover one
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(vampire.hasEffect(BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT).orElseThrow()), "no tick listener hurt a vampire standing in grown Enchanted garlic (block "
                    + helper.getLevel().getBlockState(EnchantedGarlic.inside(vampire)) + ", effects " + vampire.getActiveEffects() + ")");
            vampire.discard();
            helper.succeed();
        });
    }
}
