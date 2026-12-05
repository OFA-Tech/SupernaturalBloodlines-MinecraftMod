package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityTable;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.AbilityTables;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedConfig;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.Traits;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/** Each of the nine traits does its one thing while the form is held, and nothing after. */
@PrefixGameTestTemplate(false)
public final class TraitGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TraitGameTests() {
    }

    private static float hurt(ServerPlayer p, net.minecraft.world.damagesource.DamageSource source) {
        float before = p.getHealth();
        p.hurt(source, 4.0F);
        return before - p.getHealth();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fireImmuneCancelsFireAndLavaDamage(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, true, "minecraft:blaze");
        helper.assertTrue(hurt(p, p.damageSources().onFire()) == 0.0F, "fire hurt a fire immune form");
        p.invulnerableTime = 0;
        helper.assertTrue(hurt(p, p.damageSources().lava()) == 0.0F, "lava hurt a fire immune form");
        MimicService.release(p);
        p.invulnerableTime = 0;
        helper.assertTrue(hurt(p, p.damageSources().onFire()) > 0.0F, "the control: fire does not hurt the player after the form ended, so the test proves nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void waterBreathingStopsDrowning(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, true, "minecraft:drowned");
        helper.assertTrue(hurt(p, p.damageSources().drown()) == 0.0F, "drowning hurt a water breather");
        MimicService.release(p);
        p.invulnerableTime = 0;
        helper.assertTrue(hurt(p, p.damageSources().drown()) > 0.0F, "the control: drowning does not hurt after the form ended");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noFallCancelsFallDamage(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:bat");
        LivingFallEvent held = new LivingFallEvent(p, 10.0F, 1.0F);
        NeoForge.EVENT_BUS.post(held);
        helper.assertTrue(held.getDamageMultiplier() == 0.0F, "the fall still counts: " + held.getDamageMultiplier());
        MimicService.release(p);
        LivingFallEvent after = new LivingFallEvent(p, 10.0F, 1.0F);
        NeoForge.EVENT_BUS.post(after);
        helper.assertTrue(after.getDamageMultiplier() == 1.0F, "the control: the fall is still cancelled after the form ended");
        helper.succeed();
    }

    private static AbilityTable cowWith(String... traits) {
        StringBuilder list = new StringBuilder();
        for (String t : traits) {
            list.append(list.length() == 0 ? "" : ",").append('"').append(t).append('"');
        }
        return AbilityTable.parse(List.of(new AbilityTable.Source("test", "{\"entries\":{\"minecraft:cow\":{\"traits\":[" + list + "]}}}")));
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void swimmerStepUpLeaperSwiftAreModifiersThatLeaveWithTheForm(GameTestHelper helper) {
        AbilityTable shipped = AbilityTables.get();
        try {
            AbilityTables.set(cowWith("swimmer", "step_up", "leaper", "swift"));
            ServerPlayer p = CopiedKit.mimic(helper, false, "minecraft:cow");
            double swim = p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getValue();
            double step = p.getAttribute(Attributes.STEP_HEIGHT).getValue();
            double jump = p.getAttribute(Attributes.JUMP_STRENGTH).getValue();
            double speed = p.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
            MimicService.assume(p, CopiedKit.key("minecraft:cow"));
            helper.assertTrue(Math.abs(p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getValue() - (swim + 0.5)) < 1e-9, "swimmer: " + p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getValue());
            helper.assertTrue(Math.abs(p.getAttribute(Attributes.STEP_HEIGHT).getValue() - (step + 0.4)) < 1e-9, "step_up: " + p.getAttribute(Attributes.STEP_HEIGHT).getValue());
            helper.assertTrue(Math.abs(p.getAttribute(Attributes.JUMP_STRENGTH).getValue() - (jump + 0.15)) < 1e-9, "leaper: " + p.getAttribute(Attributes.JUMP_STRENGTH).getValue());
            helper.assertTrue(Math.abs(p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() - speed * 1.12) < 1e-9, "swift: " + p.getAttribute(Attributes.MOVEMENT_SPEED).getValue());
            MimicService.release(p);
            helper.assertTrue(p.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY).getValue() == swim && p.getAttribute(Attributes.STEP_HEIGHT).getValue() == step
                    && p.getAttribute(Attributes.JUMP_STRENGTH).getValue() == jump && p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() == speed, "a modifier stayed after the form ended");
        } finally {
            AbilityTables.set(shipped);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTraitFromAnotherSourceIsNotRemoved(GameTestHelper helper) {
        AbilityTable shipped = AbilityTables.get();
        try {
            AbilityTables.set(cowWith("step_up"));
            ServerPlayer p = CopiedKit.mimic(helper, false, "minecraft:cow");
            double base = p.getAttribute(Attributes.STEP_HEIGHT).getValue();
            p.getAttribute(Attributes.STEP_HEIGHT).addTransientModifier(new AttributeModifier(ResourceLocation.parse("other:boots"), 0.25, AttributeModifier.Operation.ADD_VALUE));
            MimicService.assume(p, CopiedKit.key("minecraft:cow"));
            MimicService.release(p);
            helper.assertTrue(Math.abs(p.getAttribute(Attributes.STEP_HEIGHT).getValue() - (base + 0.25)) < 1e-9, "the other mod's modifier was touched: " + p.getAttribute(Attributes.STEP_HEIGHT).getValue());
        } finally {
            AbilityTables.set(shipped);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunburnSetsFireInDaylightWithoutAHelmetOnly(GameTestHelper helper) {
        helper.getLevel().setDayTime(1000);
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:phantom");
        helper.assertTrue(p.level().canSeeSky(p.blockPosition()), "the test place has a roof, so the test proves nothing");
        Traits.tickSecond(p);
        helper.assertTrue(p.getRemainingFireTicks() > 0, "a sunburn form was not set on fire in daylight");
        p.clearFire();
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        Traits.tickSecond(p);
        helper.assertTrue(p.getRemainingFireTicks() <= 0, "a helmet did not stop the sunburn");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void waterSensitiveHurtsInWater(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, true, "minecraft:enderman");
        // the black mist of the form would soak the hit
        p.setData(MimicSaved.STATE, p.getData(MimicSaved.STATE).withShield(0.0, 0L));
        Traits.tickSecond(p);
        helper.assertTrue(p.getHealth() == p.getMaxHealth(), "a dry form was hurt");
        BlockPos at = p.blockPosition();
        p.level().setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
        p.level().setBlockAndUpdate(at.above(), Blocks.WATER.defaultBlockState());
        p.baseTick();
        helper.assertTrue(p.isInWaterRainOrBubble(), "the player is not in the water, so the test proves nothing");
        Traits.tickSecond(p);
        helper.assertTrue(p.getHealth() == p.getMaxHealth() - 1.0F, "water did not hurt by 1: " + p.getHealth());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void traitsSettingOffAppliesNone(GameTestHelper helper) {
        try {
            CopiedConfig.override("traits", false);
            ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:cave_spider");
            helper.assertTrue(p.getData(CopiedSaved.VIEW).traits().isEmpty() && p.getData(CopiedSaved.VIEW).has("venom_sting"), "traits off: " + p.getData(CopiedSaved.VIEW));
            helper.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(ResourceLocation.fromNamespaceAndPath(NS, "copied_swift")) == null, "a modifier was applied with traits off");
        } finally {
            CopiedConfig.override("traits", null);
        }
        helper.succeed();
    }
}
