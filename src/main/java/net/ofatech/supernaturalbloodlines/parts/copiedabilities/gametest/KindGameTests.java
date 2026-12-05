package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import io.github.manasmods.tensura.entity.projectile.MonsterSpitProjectile;
import io.github.manasmods.tensura.entity.projectile.magic.FireBoltProjectile;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedActions;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;

/** What each of the ten kinds does. Every one is used through the rule path, with enough magicules and the gap between abilities forgotten. */
@PrefixGameTestTemplate(false)
public final class KindGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private KindGameTests() {
    }

    private static ServerPlayer rich(GameTestHelper helper, String form) {
        ServerPlayer p = CopiedKit.holding(helper, false, form);
        CopiedKit.magicule(p, 1_000_000);
        return p;
    }

    private static Zombie zombieAhead(GameTestHelper helper, ServerPlayer p, double blocks) {
        Zombie z = EntityType.ZOMBIE.create(helper.getLevel());
        z.setNoAi(true);
        z.setPos(p.position().add(p.getLookAngle().scale(blocks)));
        helper.getLevel().addFreshEntity(z);
        return z;
    }

    private static String collidingBlocks(GameTestHelper helper, ServerPlayer p) {
        StringBuilder out = new StringBuilder();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(p.getBoundingBox().minX, p.getBoundingBox().minY, p.getBoundingBox().minZ), BlockPos.containing(p.getBoundingBox().maxX, p.getBoundingBox().maxY, p.getBoundingBox().maxZ))) {
            if (!helper.getLevel().getBlockState(pos).isAir()) {
                out.append(pos.toShortString()).append("=").append(helper.getLevel().getBlockState(pos).getBlock()).append(" ");
            }
        }
        return out.toString();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fireBoltSpawnsTensurasProjectileOwnedByThePlayer(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:blaze");
        helper.assertTrue(CopiedActions.use(p, "fire_bolt", null).isEmpty(), "the bolt was refused");
        List<FireBoltProjectile> bolts = helper.getLevel().getEntitiesOfClass(FireBoltProjectile.class, p.getBoundingBox().inflate(8));
        helper.assertTrue(bolts.size() == 1 && bolts.get(0).getOwner() == p, "no bolt owned by the player: " + bolts);
        helper.assertTrue(bolts.get(0).getDamage() == 6.0F, "the damage is not 6: " + bolts.get(0).getDamage());
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(!bolts.get(0).isAlive() || bolts.get(0).position().distanceTo(p.position()) > 0.5, "the bolt did not leave the player");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void spitSpawnsTensurasSpit(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:llama");
        helper.assertTrue(CopiedActions.use(p, "spit", null).isEmpty(), "the spit was refused");
        List<MonsterSpitProjectile> shots = helper.getLevel().getEntitiesOfClass(MonsterSpitProjectile.class, p.getBoundingBox().inflate(8));
        helper.assertTrue(shots.size() == 1 && shots.get(0).getOwner() == p, "no spit owned by the player: " + shots);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void webShotSlowsTheLookedAtCreatureAndNotOneBehindABlock(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:spider");
        // the template is walled a few blocks out, so a creature farther than three blocks may be behind a barrier
        Zombie z = zombieAhead(helper, p, 3);
        helper.assertTrue(CopiedActions.use(p, "web_shot", null).isEmpty(), "the web was refused with a creature in sight: " + CopiedActions.use(p, "web_shot", null) + " p=" + p.position() + " eye=" + p.getEyePosition() + " look=" + p.getLookAngle() + " z=" + z.position() + " box=" + z.getBoundingBox() + " seen=" + net.ofatech.supernaturalbloodlines.parts.mimicry.Acquisition.lookedAt(p, 16));
        helper.assertTrue(z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the creature in sight was not slowed");
        z.removeAllEffects();
        CopiedActions.forgetGap(p);
        p.setData(net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved.STATE, net.ofatech.supernaturalbloodlines.core.copied.CopiedState.NONE);
        Vec3 wall = p.getEyePosition().add(p.getLookAngle().scale(1.6));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                helper.getLevel().setBlockAndUpdate(BlockPos.containing(wall).offset(dx, dy, 0), Blocks.STONE.defaultBlockState());
            }
        }
        helper.assertTrue(CopiedActions.use(p, "web_shot", null).isPresent(), "a creature behind a wall was webbed");
        helper.assertTrue(!z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a creature behind a wall was slowed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void venomStingNeedsReachAndPoisons(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:cave_spider");
        Zombie far = zombieAhead(helper, p, 5.5);
        helper.assertTrue(CopiedActions.use(p, "venom_sting", null).isPresent(), "a creature out of reach was stung");
        far.discard();
        net.minecraft.world.entity.animal.Cow near = EntityType.COW.create(helper.getLevel());
        near.setNoAi(true);
        near.setPos(p.position().add(p.getLookAngle().scale(3)));
        helper.getLevel().addFreshEntity(near);
        float before = near.getHealth();
        helper.assertTrue(CopiedActions.use(p, "venom_sting", null).isEmpty(), "a creature in reach was not stung");
        helper.assertTrue(near.hasEffect(MobEffects.POISON) && near.getHealth() < before, "no poison or no damage on the stung creature");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void acidTouchHurtsAndWearsEveryArmorPiece(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "tensura:slime");
        Zombie z = zombieAhead(helper, p, 3);
        z.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        float before = z.getHealth();
        helper.assertTrue(CopiedActions.use(p, "acid_touch", null).isEmpty(), "the acid was refused");
        helper.assertTrue(z.getHealth() < before, "no damage");
        helper.assertTrue(z.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 8 && z.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 8, "the armor was not worn by 8 each");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void coercionWeakensNearbyCreaturesAndDropsTheirTarget(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:ravager");
        Zombie z = EntityType.ZOMBIE.create(helper.getLevel());
        z.setPos(p.position().add(3, 0, 0));
        helper.getLevel().addFreshEntity(z);
        z.setTarget(p);
        Zombie far = EntityType.ZOMBIE.create(helper.getLevel());
        far.setPos(p.position().add(20, 0, 0));
        helper.getLevel().addFreshEntity(far);
        helper.assertTrue(CopiedActions.use(p, "coercion", null).isEmpty(), "the coercion was refused: " + CopiedActions.use(p, "coercion", null));
        helper.assertTrue(z.hasEffect(MobEffects.WEAKNESS) && z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && z.getTarget() == null, "the creature near was not coerced");
        helper.assertTrue(!far.hasEffect(MobEffects.WEAKNESS), "a creature 20 blocks away was coerced");
        CopiedActions.forgetGap(p);
        p.setData(net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved.STATE, net.ofatech.supernaturalbloodlines.core.copied.CopiedState.NONE);
        z.discard();
        helper.assertTrue(CopiedActions.use(p, "coercion", null).isPresent(), "a coercion with nobody around was paid for");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void flapMovesUpAndResetsFall(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:bat");
        p.fallDistance = 6.0F;
        p.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(CopiedActions.use(p, "flap", null).isEmpty(), "the flap was refused");
        helper.assertTrue(p.getDeltaMovement().y > 0.5 && p.fallDistance == 0.0F, "the flap moved " + p.getDeltaMovement() + " fall " + p.fallDistance);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void leapMovesForward(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:rabbit");
        p.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(CopiedActions.use(p, "leap", null).isEmpty(), "the leap was refused");
        Vec3 look = p.getLookAngle();
        Vec3 m = p.getDeltaMovement();
        helper.assertTrue(m.y == 0.5 && m.x * look.x + m.z * look.z > 0.5, "the leap moved " + m + " looking " + look);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void blinkMovesAlongTheGazeAndStopsBeforeAWall(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:enderman");
        Vec3 start = p.position();
        helper.assertTrue(CopiedActions.use(p, "blink", null).isEmpty(), "the blink was refused in the open");
        helper.assertTrue(p.position().distanceTo(start) > 8.0, "the blink moved only " + p.position().distanceTo(start));
        helper.assertTrue(helper.getLevel().noCollision(p), "the blink ended inside a block");
        ServerPlayer q = rich(helper, "minecraft:enderman");
        // the template has a barrier ceiling two blocks up, lower than an Enderman
        for (BlockPos pos : BlockPos.betweenClosed(q.blockPosition().offset(-1, 0, -1), q.blockPosition().offset(1, 4, 1))) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        Vec3 qs = q.position();
        Vec3 wallAt = q.getEyePosition().add(q.getLookAngle().scale(5));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                helper.getLevel().setBlockAndUpdate(BlockPos.containing(wallAt).offset(dx, dy, 0), Blocks.STONE.defaultBlockState());
            }
        }
        boolean ok = CopiedActions.use(q, "blink", null).isEmpty();
        helper.assertTrue(!ok || q.position().distanceTo(qs) < 5.0, "the blink went through a wall: " + q.position().distanceTo(qs));
        helper.assertTrue(helper.getLevel().noCollision(q), "the blink ended inside the wall: ok=" + ok + " from " + qs + " to " + q.position() + " wall " + wallAt + " box " + q.getBoundingBox() + " blocks " + collidingBlocks(helper, q) + " look " + q.getLookAngle());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void flameAuraTogglesPaysEachSecondHurtsAndEndsWhenBroke(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:blaze");
        CopiedKit.magicule(p, 1000);
        Zombie z = EntityType.ZOMBIE.create(helper.getLevel());
        z.setNoAi(true);
        z.setPos(p.position().add(2, 0, 0));
        helper.getLevel().addFreshEntity(z);
        helper.assertTrue(CopiedActions.use(p, "flame_aura", null).isEmpty() && CopiedActions.toggled(p, "flame_aura"), "the aura did not start");
        helper.assertTrue(CopiedKit.magicule(p) == 900, "the start did not cost 100: " + CopiedKit.magicule(p));
        float before = z.getHealth();
        CopiedActions.tickToggles(p);
        helper.assertTrue(CopiedKit.magicule(p) == 800, "a second did not cost 100: " + CopiedKit.magicule(p));
        helper.assertTrue(z.getHealth() < before && z.getRemainingFireTicks() > 0, "the aura did not hurt and burn the creature near");
        CopiedKit.magicule(p, 50);
        CopiedActions.tickToggles(p);
        helper.assertTrue(!CopiedActions.toggled(p, "flame_aura") && CopiedKit.magicule(p) == 50, "a broke player kept the aura or was charged");
        helper.assertTrue(CopiedActions.use(p, "flame_aura", null).isPresent(), "the aura started again before the cooldown");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pressingAgainEndsTheAuraForFree(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:blaze");
        CopiedKit.magicule(p, 1000);
        CopiedActions.use(p, "flame_aura", null);
        helper.assertTrue(CopiedActions.use(p, "flame_aura", null).isEmpty() && !CopiedActions.toggled(p, "flame_aura") && CopiedKit.magicule(p) == 900, "the second press did not end it for free");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void flameAuraEndsWithTheForm(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:blaze");
        CopiedActions.use(p, "flame_aura", null);
        helper.assertTrue(CopiedActions.toggled(p, "flame_aura"), "the aura did not start");
        MimicService.release(p);
        helper.assertTrue(!CopiedActions.toggled(p, "flame_aura"), "the aura outlived the form");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void deathEndsAToggle(GameTestHelper helper) {
        ServerPlayer p = rich(helper, "minecraft:blaze");
        CopiedActions.use(p, "flame_aura", null);
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(p, p.damageSources().generic()));
        helper.assertTrue(!CopiedActions.toggled(p, "flame_aura"), "the aura outlived the death");
        helper.succeed();
    }
}
