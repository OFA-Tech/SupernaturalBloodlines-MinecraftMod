package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactsConfig;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.MountainAshJarItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/** R551 to R555: what a creature feels from what it holds or carries (Vampirism side; the Werewolves side is {@link TouchWerewolfGameTests}). */
@PrefixGameTestTemplate(false)
public final class TouchGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation GARLIC_EFFECT = net.ofatech.supernaturalbloodlines.shared.vampirism.VampirismIds.GARLIC_EFFECT;

    private TouchGameTests() {
    }

    // ---- helpers ----

    static ServerPlayer human(GameTestHelper helper) {
        return MountainAshGameTests.player(helper);
    }

    static ServerPlayer vampire(GameTestHelper helper) {
        return MountainAshGameTests.vampirePlayer(helper);
    }

    static ServerPlayer witch(GameTestHelper helper) {
        ServerPlayer p = human(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        return p;
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    static void hold(ServerPlayer p, Item item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
    }

    /** In a main inventory slot that is not the selected hotbar slot. */
    static void pocket(ServerPlayer p, Item item) {
        p.getInventory().setItem(20, new ItemStack(item));
    }

    static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) {
            n += s.is(item) ? s.getCount() : 0;
        }
        return n + (p.getOffhandItem().is(item) ? p.getOffhandItem().getCount() : 0);
    }

    static ItemEntity drop(GameTestHelper helper, Item item) {
        ItemEntity e = new ItemEntity(helper.getLevel(), helper.absoluteVec(new Vec3(4.5, 1, 1.5)).x, helper.absoluteVec(new Vec3(4.5, 1, 1.5)).y,
                helper.absoluteVec(new Vec3(4.5, 1, 1.5)).z, new ItemStack(item, 3));
        e.setPickUpDelay(0);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    static long dustOnTheGround(GameTestHelper helper, ServerPlayer p) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(6), e -> e.getItem().is(MountainAsh.DUST.get())).size();
    }

    /** A test player starts at 20 health; a vampire's maximum is higher and it heals a little, so the tests compare with 20, not with the maximum. */
    static boolean healthy(ServerPlayer p) {
        return p.getHealth() >= 19.99f;
    }

    static boolean lost(ServerPlayer p, float amount) {
        return Math.abs(20f - p.getHealth() - amount) < 0.25f;
    }

    static boolean has(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return p.hasEffect(effect);
    }

    private static void clearFloor(GameTestHelper helper) {
        MountainAshGameTests.lay(helper);
        helper.setBlock(MountainAshGameTests.LINE, Blocks.AIR);
    }

    private static InteractionResult pour(GameTestHelper helper, ServerPlayer p, BlockPos support) {
        ItemStack jar = p.getMainHandItem();
        BlockPos abs = helper.absolutePos(support);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false);
        return jar.useOn(new UseOnContext(helper.getLevel(), p, InteractionHand.MAIN_HAND, jar, hit));
    }

    private static ItemStack jar(int uses) {
        ItemStack jar = new ItemStack(MountainAsh.JAR.get());
        jar.set(ArtifactItems.ashUsesType(), uses);
        return jar;
    }

    // ---- loose ash (R551) ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void anAshBoundPlayerCannotPickUpLooseAsh(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        ItemEntity dust = drop(helper, MountainAsh.DUST.get());
        dust.playerTouch(vampire);
        helper.assertTrue(!dust.isRemoved() && dust.getItem().getCount() == 3 && count(vampire, MountainAsh.DUST.get()) == 0,
                "the vampire took the dust: removed=" + dust.isRemoved() + " has=" + count(vampire, MountainAsh.DUST.get()));
        ServerPlayer human = human(helper);
        dust.playerTouch(human);
        helper.assertTrue(count(human, MountainAsh.DUST.get()) == 3, "a human could not take it: " + count(human, MountainAsh.DUST.get()));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void ashHandedToAVampireDropsAndBurns(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        hold(vampire, MountainAsh.DUST.get());
        pocket(vampire, MountainAsh.DUST.get());
        float before = vampire.getHealth();
        Touch.scan(vampire);
        helper.assertTrue(count(vampire, MountainAsh.DUST.get()) == 0, "the vampire still holds ash: " + count(vampire, MountainAsh.DUST.get()));
        helper.assertTrue(dustOnTheGround(helper, vampire) == 2, "the ash did not drop out: " + dustOnTheGround(helper, vampire));
        helper.assertTrue(TouchGameTests.lost(vampire, 2.0f), "one heart was not taken: " + before + " -> " + vampire.getHealth());
        // handed again in the same tick: it drops again, the burn is rate limited
        hold(vampire, MountainAsh.DUST.get());
        Touch.scan(vampire);
        helper.assertTrue(count(vampire, MountainAsh.DUST.get()) == 0 && TouchGameTests.lost(vampire, 2.0f),
                "the burn was not rate limited: " + vampire.getHealth());

        ServerPlayer human = human(helper);
        hold(human, MountainAsh.DUST.get());
        Touch.scan(human);
        helper.assertTrue(count(human, MountainAsh.DUST.get()) == 1 && TouchGameTests.healthy(human), "a human lost the ash or health");
        ServerPlayer witch = witch(helper);
        hold(witch, MountainAsh.DUST.get());
        Touch.scan(witch);
        helper.assertTrue(count(witch, MountainAsh.DUST.get()) == 1 && TouchGameTests.healthy(witch), "a witch lost the ash or health");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void theScanRunsOnThePlayersOwnTick(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        hold(vampire, MountainAsh.DUST.get());
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(vampire));
        helper.assertTrue(count(vampire, MountainAsh.DUST.get()) == 0, "the player tick did not scan");
        helper.succeed();
    }

    // ---- the jar (R552) ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void theJarWeakensAnAshBoundCarrierAndSlowsInHand(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        pocket(vampire, MountainAsh.JAR.get());
        Touch.scan(vampire);
        helper.assertTrue(has(vampire, MobEffects.WEAKNESS), "a jar in the pocket did not weaken a vampire");
        helper.assertTrue(!has(vampire, MobEffects.MOVEMENT_SLOWDOWN), "a jar in the pocket slowed a vampire");
        helper.assertTrue(count(vampire, MountainAsh.JAR.get()) == 1, "the jar was dropped: it is not loose ash");
        vampire.removeAllEffects();
        vampire.getInventory().setItem(20, ItemStack.EMPTY);
        hold(vampire, MountainAsh.JAR.get());
        Touch.scan(vampire);
        helper.assertTrue(has(vampire, MobEffects.WEAKNESS) && has(vampire, MobEffects.MOVEMENT_SLOWDOWN), "a jar in hand did not weaken and slow a vampire");

        ServerPlayer human = human(helper);
        hold(human, MountainAsh.JAR.get());
        Touch.scan(human);
        helper.assertTrue(!has(human, MobEffects.WEAKNESS) && !has(human, MobEffects.MOVEMENT_SLOWDOWN), "a human felt the jar");
        ServerPlayer witch = witch(helper);
        hold(witch, MountainAsh.JAR.get());
        Touch.scan(witch);
        helper.assertTrue(!has(witch, MobEffects.WEAKNESS) && !has(witch, MobEffects.MOVEMENT_SLOWDOWN), "a witch felt the jar");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHumanPoursALineFromTheJar(GameTestHelper helper) {
        clearFloor(helper);
        ServerPlayer p = human(helper);
        p.setItemInHand(InteractionHand.MAIN_HAND, jar(ArtifactItems.JAR_USES));
        BlockPos line = new BlockPos(5, 1, 1);
        helper.assertTrue(pour(helper, p, line.below()).consumesAction(), "the jar laid no ash");
        helper.assertTrue(helper.getBlockState(line).is(MountainAsh.LINE.get()), "no ash line: " + helper.getBlockState(line));
        helper.assertTrue(MountainAshJarItem.uses(p.getMainHandItem()) == 15, "the jar has " + MountainAshJarItem.uses(p.getMainHandItem()) + " uses, not 15");
        // the last use leaves a glass bottle
        p.setItemInHand(InteractionHand.MAIN_HAND, jar(1));
        helper.assertTrue(pour(helper, p, new BlockPos(6, 0, 1)).consumesAction(), "the last use laid no ash");
        helper.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "an empty jar is not a glass bottle: " + p.getMainHandItem());
        // a witch pours too
        ServerPlayer witch = witch(helper);
        witch.setItemInHand(InteractionHand.MAIN_HAND, jar(ArtifactItems.JAR_USES));
        helper.assertTrue(pour(helper, witch, new BlockPos(8, 0, 1)).consumesAction() && MountainAshJarItem.uses(witch.getMainHandItem()) == 15, "a witch could not pour");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void anAshBoundPlayerCannotPourFromTheJar(GameTestHelper helper) {
        clearFloor(helper);
        ServerPlayer vampire = vampire(helper);
        vampire.setItemInHand(InteractionHand.MAIN_HAND, jar(ArtifactItems.JAR_USES));
        BlockPos line = new BlockPos(5, 1, 1);
        helper.assertTrue(!pour(helper, vampire, line.below()).consumesAction(), "the vampire poured");
        helper.assertTrue(helper.getBlockState(line).isAir(), "ash was laid by a vampire: " + helper.getBlockState(line));
        helper.assertTrue(MountainAshJarItem.uses(vampire.getMainHandItem()) == ArtifactItems.JAR_USES, "a refused pour spent a use");
        helper.succeed();
    }

    // ---- vervain and the pouch (R553) ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void vervainInHandBurnsAVampireNotAHumanOrAWitch(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        hold(vampire, ArtifactItems.VERVAIN.get());
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.lost(vampire, 1.0f), "vervain in hand did not cost one health: " + vampire.getHealth());
        helper.assertTrue(has(vampire, MobEffects.WEAKNESS), "vervain in hand gave no Weakness");
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.lost(vampire, 1.0f), "a second scan in the same second burned again: " + vampire.getHealth());

        ServerPlayer human = human(helper);
        hold(human, ArtifactItems.VERVAIN.get());
        Touch.scan(human);
        helper.assertTrue(TouchGameTests.healthy(human) && !has(human, MobEffects.WEAKNESS), "a human felt vervain");
        ServerPlayer witch = witch(helper);
        hold(witch, ArtifactItems.VERVAIN.get());
        Touch.scan(witch);
        helper.assertTrue(TouchGameTests.healthy(witch) && !has(witch, MobEffects.WEAKNESS), "a witch felt vervain");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void vervainInAnInventorySlotDoesNothing(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        pocket(vampire, ArtifactItems.VERVAIN.get());
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.healthy(vampire) && !has(vampire, MobEffects.WEAKNESS), "vervain in a pocket hurt a vampire");
        // not loose: the seeds and the tea
        hold(vampire, ArtifactItems.VERVAIN_SEEDS.get());
        Touch.scan(vampire);
        hold(vampire, ArtifactItems.VERVAIN_TEA.get());
        Touch.scan(vampire);
        helper.assertTrue(TouchGameTests.healthy(vampire) && !has(vampire, MobEffects.WEAKNESS), "seeds or tea in hand hurt a vampire");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVervainPouchWeakensAVampireAndNeverBurns(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        pocket(vampire, ArtifactItems.VERVAIN_POUCH.get());
        Touch.scan(vampire);
        helper.assertTrue(has(vampire, MobEffects.WEAKNESS), "a pouch in the pocket gave no Weakness");
        helper.assertTrue(TouchGameTests.healthy(vampire), "a pouch hurt a vampire");
        vampire.removeAllEffects();
        hold(vampire, ArtifactItems.VERVAIN_POUCH.get());
        Touch.scan(vampire);
        helper.assertTrue(has(vampire, MobEffects.WEAKNESS) && TouchGameTests.healthy(vampire), "a pouch in hand burned or did not weaken");
        ServerPlayer human = human(helper);
        hold(human, ArtifactItems.VERVAIN_POUCH.get());
        Touch.scan(human);
        helper.assertTrue(!has(human, MobEffects.WEAKNESS), "a human felt the pouch");
        helper.succeed();
    }

    // ---- garlic (R554) ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void garlicInHandGivesAVampireVampirismsGarlicEffect(GameTestHelper helper) {
        var garlic = BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT).orElseThrow();
        ServerPlayer vampire = vampire(helper);
        hold(vampire, item("vampirism:garlic"));
        Touch.scan(vampire);
        helper.assertTrue(has(vampire, garlic), "garlic in hand gave a vampire no garlic effect");
        ServerPlayer human = human(helper);
        hold(human, item("vampirism:garlic"));
        Touch.scan(human);
        helper.assertTrue(!has(human, garlic), "a human got the garlic effect");
        ServerPlayer pocketed = vampire(helper);
        pocket(pocketed, item("vampirism:garlic"));
        Touch.scan(pocketed);
        helper.assertTrue(!has(pocketed, garlic), "garlic in a pocket gave the garlic effect");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void anAugustineWithGarlicWardIsImmuneToHeldGarlic(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("supernatural") || !EnabledParts.isEnabled("species")) {
            helper.succeed(); // the ward is a skill of the supernatural part and a rule of the species part
            return;
        }
        var garlic = BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT).orElseThrow();
        ServerPlayer augustine = vampire(helper);
        BloodlineAccess.set(augustine, BloodlineState.NONE.toBuilder().species(Species.AUGUSTINE).build());
        hold(augustine, item("vampirism:garlic"));
        try {
            Touch.scan(augustine);
            helper.assertTrue(has(augustine, garlic), "control: an Augustine without the ward took no garlic");
            augustine.removeAllEffects();
            SupernaturalAccess.set(augustine, SupernaturalAccess.get(augustine).toBuilder().skills(Set.of("S-AUG-1")).build());
            Touch.scan(augustine);
            helper.assertTrue(!has(augustine, garlic), "Garlic Ward did not make the Augustine immune to held garlic");
        } finally {
            BloodlineAccess.set(augustine, BloodlineState.NONE);
            SupernaturalAccess.set(augustine, SupernaturalAccess.get(augustine).toBuilder().skills(Set.of()).build());
        }
        helper.succeed();
    }

    // ---- the switch (R555) ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void withTheSwitchOffNothingHappens(GameTestHelper helper) {
        clearFloor(helper);
        ArtifactsConfig.override("touch_weaknesses", false);
        try {
            ServerPlayer vampire = vampire(helper);
            hold(vampire, ArtifactItems.VERVAIN.get());
            pocket(vampire, MountainAsh.DUST.get());
            Touch.scan(vampire);
            helper.assertTrue(TouchGameTests.healthy(vampire) && !has(vampire, MobEffects.WEAKNESS), "vervain acted with the switch off");
            helper.assertTrue(count(vampire, MountainAsh.DUST.get()) == 1, "ash was dropped with the switch off");
            ItemEntity dust = drop(helper, MountainAsh.DUST.get());
            dust.playerTouch(vampire);
            helper.assertTrue(dust.isRemoved(), "the pickup was refused with the switch off");
            vampire.setItemInHand(InteractionHand.MAIN_HAND, jar(ArtifactItems.JAR_USES));
            helper.assertTrue(pour(helper, vampire, new BlockPos(5, 0, 1)).consumesAction(), "the pour was refused with the switch off");
        } finally {
            ArtifactsConfig.override("touch_weaknesses", null);
        }
        helper.succeed();
    }
}
