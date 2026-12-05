package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityTable;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.AbilityTables;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedConfig;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedService;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicService;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;

/** The held form gives its entry's abilities and traits, and everything leaves with the form. */
@PrefixGameTestTemplate(false)
public final class CopiedServiceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private CopiedServiceGameTests() {
    }

    private static CopiedView view(ServerPlayer p) {
        return p.getData(CopiedSaved.VIEW);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void assumingABlazeGivesItsAbilitiesAndTraits(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:blaze");
        helper.assertTrue(view(p).equals(new CopiedView(List.of("fire_bolt", "flame_aura"), List.of("fire_immune"))), "the view is " + view(p));
        helper.assertTrue(CopiedService.defOf(p, "fire_bolt").isPresent() && CopiedService.defOf(p, "leap").isEmpty(), "defOf is wrong: " + CopiedService.abilitiesOf(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void returningTheFormRemovesAbilitiesAndTraits(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:cave_spider");
        double base = p.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
        helper.assertTrue(view(p).has("venom_sting") && view(p).hasTrait("swift"), "the form gave nothing: " + view(p));
        helper.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() > base, "swift did not raise the speed");
        MimicService.release(p);
        helper.assertTrue(view(p).equals(CopiedView.NONE), "the view stayed: " + view(p));
        helper.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getValue() == base, "the speed modifier stayed: " + p.getAttribute(Attributes.MOVEMENT_SPEED).getValue());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnlistedTypeGetsOnlyHeuristicTraits(GameTestHelper helper) {
        helper.assertTrue(AbilityTables.get().entry(ResourceLocation.parse("minecraft:wither_skeleton")).isEmpty(), "the wither skeleton is in the table, pick another type");
        ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:wither_skeleton");
        helper.assertTrue(view(p).equals(new CopiedView(List.of(), List.of("fire_immune"))), "a fire immune type with no entry: " + view(p));
        MimicService.release(p);
        try {
            CopiedConfig.override("heuristics", false);
            ServerPlayer q = CopiedKit.holding(helper, false, "minecraft:wither_skeleton");
            helper.assertTrue(view(q).equals(CopiedView.NONE), "heuristics off still gave " + view(q));
        } finally {
            CopiedConfig.override("heuristics", null);
        }
        ServerPlayer fish = CopiedKit.holding(helper, false, "minecraft:cod");
        helper.assertTrue(view(fish).equals(new CopiedView(List.of(), List.of("water_breathing", "swimmer"))), "an aquatic type: " + view(fish));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void settingsOffGiveNothing(GameTestHelper helper) {
        try {
            CopiedConfig.override("enabled", false);
            helper.assertTrue(view(CopiedKit.holding(helper, false, "minecraft:blaze")).equals(CopiedView.NONE), "enabled off still gave something");
            CopiedConfig.override("enabled", null);
            CopiedConfig.override("abilities", false);
            helper.assertTrue(view(CopiedKit.holding(helper, false, "minecraft:blaze")).equals(new CopiedView(List.of(), List.of("fire_immune"))), "abilities off: traits only expected");
            CopiedConfig.override("abilities", null);
            CopiedConfig.override("traits", false);
            helper.assertTrue(view(CopiedKit.holding(helper, false, "minecraft:blaze")).equals(new CopiedView(List.of("fire_bolt", "flame_aura"), List.of())), "traits off: abilities only expected");
        } finally {
            CopiedConfig.override("enabled", null);
            CopiedConfig.override("abilities", null);
            CopiedConfig.override("traits", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void noFormNoAbilities(GameTestHelper helper) {
        ServerPlayer p = CopiedKit.mimic(helper, false, "minecraft:blaze");
        CopiedService.refresh(p);
        helper.assertTrue(view(p).equals(CopiedView.NONE), "a player with no form has " + view(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aDatapackEntryOverridesTheShippedOne(GameTestHelper helper) {
        AbilityTable shipped = AbilityTables.get();
        try {
            AbilityTables.set(AbilityTable.parse(List.of(
                    new AbilityTable.Source("shipped", "{\"entries\":{\"minecraft:blaze\":{\"traits\":[\"swift\"],\"abilities\":[{\"kind\":\"leap\"}]}}}"))));
            ServerPlayer p = CopiedKit.holding(helper, false, "minecraft:blaze");
            helper.assertTrue(view(p).equals(new CopiedView(List.of("leap"), List.of("swift"))), "the replaced entry gave " + view(p));
        } finally {
            AbilityTables.set(shipped);
        }
        helper.succeed();
    }
}
