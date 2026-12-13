package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/** Task 3: silver jewellery hurts werewolves like silver armour and tools. */
@PrefixGameTestTemplate(false)
public final class JewellerySilverGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private JewellerySilverGameTests() {
    }

    private static Holder<MobEffect> silverEffect() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("werewolves:silver")).orElseThrow();
    }

    private static ServerPlayer werewolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfWearingSilverGetsSilver(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer wolf = werewolf(helper);
        ItemStack silverRing = new ItemStack(ArtifactItems.SUN_RING.get());
        silverRing.set(ArtifactItems.METAL.get(), Metal.SILVER);
        silverRing.set(ArtifactItems.BOUND_TO.get(), wolf.getUUID());
        wolf.getInventory().items.set(5, silverRing);

        for (int i = 0; i < 20; i++) {
            wolf.tick();
        }
        helper.assertTrue(wolf.hasEffect(silverEffect()), "werewolf wearing silver ring should get silver effect");

        ServerPlayer wolf2 = werewolf(helper);
        ItemStack goldRing = new ItemStack(ArtifactItems.SUN_RING.get());
        goldRing.set(ArtifactItems.METAL.get(), Metal.GOLD);
        goldRing.set(ArtifactItems.BOUND_TO.get(), wolf2.getUUID());
        wolf2.getInventory().items.set(5, goldRing);
        for (int i = 0; i < 20; i++) {
            wolf2.tick();
        }
        helper.assertFalse(wolf2.hasEffect(silverEffect()), "werewolf wearing gold ring should not get silver effect");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void silverRingPunchMarksWerewolf(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            helper.succeed();
            return;
        }
        ServerPlayer puncher = TestPlayers.createMortal(helper);
        ItemStack silverRing = new ItemStack(ArtifactItems.SUN_RING.get());
        silverRing.set(ArtifactItems.METAL.get(), Metal.SILVER);
        silverRing.set(ArtifactItems.BOUND_TO.get(), puncher.getUUID());
        puncher.getInventory().items.set(5, silverRing);
        puncher.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        Mob wolfMob = helper.spawnWithNoFreeWill(
                (net.minecraft.world.entity.EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("werewolves:werewolf_survival")),
                new net.minecraft.core.BlockPos(1, 1, 1));
        wolfMob.hurt(wolfMob.damageSources().playerAttack(puncher), 1f);
        helper.assertTrue(wolfMob.hasEffect(silverEffect()), "werewolf mob hit by silver-ring wearer should get silver effect");

        ServerPlayer armed = TestPlayers.createMortal(helper);
        ItemStack silverRing2 = new ItemStack(ArtifactItems.SUN_RING.get());
        silverRing2.set(ArtifactItems.METAL.get(), Metal.SILVER);
        silverRing2.set(ArtifactItems.BOUND_TO.get(), armed.getUUID());
        armed.getInventory().items.set(5, silverRing2);
        armed.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));

        Mob wolfMob2 = helper.spawnWithNoFreeWill(
                (net.minecraft.world.entity.EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("werewolves:werewolf_survival")),
                new net.minecraft.core.BlockPos(2, 1, 1));
        wolfMob2.hurt(wolfMob2.damageSources().playerAttack(armed), 1f);
        helper.assertFalse(wolfMob2.hasEffect(silverEffect()), "armed player's silver ring should not apply silver effect (weapon handles it)");
        helper.succeed();
    }
}