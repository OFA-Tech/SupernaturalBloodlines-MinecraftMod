package net.ofatech.supernaturalbloodlines.parts.copiedabilities.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityDef;
import net.ofatech.supernaturalbloodlines.core.copied.AbilityTable;
import net.ofatech.supernaturalbloodlines.core.copied.MobEntry;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.AbilityLoader;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.AbilityTables;

/** The data reload fills the table, a file whose mod is off adds nothing, and a broken file costs only itself. */
@PrefixGameTestTemplate(false)
public final class AbilityLoaderGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AbilityLoaderGameTests() {
    }

    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theShippedTableHasBlazeAndEnderman(GameTestHelper helper) {
        AbilityTable t = AbilityTables.get();
        MobEntry blaze = t.entry(id("minecraft:blaze")).orElse(null);
        helper.assertTrue(blaze != null && blaze.traits().contains("fire_immune"), "the blaze has no fire immunity: " + blaze + " " + t.problems());
        helper.assertTrue(blaze.abilities().stream().map(AbilityDef::kind).toList().equals(java.util.List.of("fire_bolt", "flame_aura")), "the blaze abilities are " + blaze.abilities());
        MobEntry ender = t.entry(id("minecraft:enderman")).orElse(null);
        helper.assertTrue(ender != null && ender.abilities().get(0).kind().equals("blink") && ender.traits().contains("water_sensitive"), "the enderman entry is " + ender);
        helper.assertTrue(t.entry(id("tensura:direwolf")).isPresent(), "the Tensura file was not read");
        helper.assertTrue(t.problems().isEmpty(), "the shipped files have problems: " + t.problems());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFileWhoseModIsOffAddsNothing(GameTestHelper helper) {
        String body = "\"entries\":{\"minecraft:cow\":{\"traits\":[\"swift\"]}}";
        Map<ResourceLocation, JsonElement> files = Map.of(
                id("x:a"), json("{\"neoforge:conditions\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"no_such_mod_here\"}]," + body + "}"),
                id("x:b"), json("{\"neoforge:conditions\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"minecraft\"}],\"entries\":{\"minecraft:pig\":{\"traits\":[\"swift\"]}}}"));
        AbilityTable t = AbilityLoader.load(files, ICondition.IContext.EMPTY, w -> { });
        helper.assertTrue(t.entry(id("minecraft:cow")).isEmpty(), "a file for a missing mod added an entry");
        helper.assertTrue(t.entry(id("minecraft:pig")).isPresent(), "a file whose mod is loaded was left out");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBrokenFileLoadsNothingElseBreaks(GameTestHelper helper) {
        Map<ResourceLocation, JsonElement> files = Map.of(
                id("x:a"), json("{\"neoforge:conditions\":[{\"type\":\"neoforge:nonsense\"}],\"entries\":{\"minecraft:cow\":{}}}"),
                id("x:b"), json("[1,2,3]"),
                id("x:c"), json("{\"entries\":{\"minecraft:pig\":{\"abilities\":[{\"kind\":\"leap\",\"cost\":\"lots\"}]}}}"),
                id("x:d"), json("{\"entries\":{\"minecraft:sheep\":{\"traits\":[\"swift\"]}}}"));
        AbilityTable t = AbilityLoader.load(files, ICondition.IContext.EMPTY, w -> { });
        helper.assertTrue(t.entry(id("minecraft:cow")).isEmpty(), "a file with unreadable conditions was applied");
        helper.assertTrue(t.entry(id("minecraft:sheep")).isPresent(), "the good file was lost with the bad ones");
        helper.assertTrue(t.entry(id("minecraft:pig")).map(e -> e.abilities().isEmpty()).orElse(false), "a bad number gave an ability");
        helper.succeed();
    }
}
