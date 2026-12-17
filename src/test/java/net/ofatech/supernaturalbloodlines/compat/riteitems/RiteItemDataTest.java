package net.ofatech.supernaturalbloodlines.compat.riteitems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The table files and the tags they name, as shipped. */
class RiteItemDataTest {
    private static final String NS = "supernaturalbloodlines";

    private static Path data() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base.resolve("src/main/resources/data");
    }

    private static List<Path> files() throws IOException {
        try (Stream<Path> all = Files.walk(data())) {
            return all.filter(p -> p.toString().replace('\\', '/').matches(".*/data/[^/]+/rite_item_tags/[^/]+\\.json")).sorted().toList();
        }
    }

    private static RiteItemTable table() throws IOException {
        List<RiteItemTable.Source> sources = new ArrayList<>();
        for (Path f : files()) {
            sources.add(new RiteItemTable.Source(f.getFileName().toString(), Files.readString(f)));
        }
        return RiteItemTable.parse(sources);
    }

    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    @Test
    void everyFileParsesWithoutAProblem() throws IOException {
        assertTrue(files().size() >= 4, files().toString());
        RiteItemTable t = table();
        assertTrue(t.problems().isEmpty(), t.problems().toString());
        assertTrue(t.size() >= 40, "the table has only " + t.size() + " items");
    }

    @Test
    void everyFileThatNamesAnotherModCarriesItsCondition() throws IOException {
        for (Path f : files()) {
            JsonObject json = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            Set<String> namespaces = new HashSet<>();
            json.getAsJsonObject("items").keySet().forEach(k -> namespaces.add(id(k).getNamespace()));
            namespaces.removeAll(Set.of("minecraft", NS));
            String conditions = json.has("neoforge:conditions") ? json.get("neoforge:conditions").toString() : "";
            for (String ns : namespaces) {
                assertTrue(conditions.contains("\"modid\":\"" + ns + "\""), f.getFileName() + " names " + ns + " without a mod_loaded condition");
            }
        }
    }

    @Test
    void silverMovedIntoTheTable() throws IOException {
        RiteItemTable t = table();
        assertEquals(List.of(id(NS + ":silver_ingots")), t.tagsOf(id("werewolves:silver_ingot")));
        assertEquals(List.of(id(NS + ":silver_nuggets")), t.tagsOf(id("werewolves:silver_nugget")));
    }

    @Test
    void theAuditedFamiliesAreCovered() throws IOException {
        RiteItemTable t = table();
        String[][] expected = {
                {"minecraft:amethyst_shard", "c:gems/amethyst"}, {"minecraft:gold_ingot", "c:ingots/gold"}, {"minecraft:diamond", "c:gems/diamond"},
                {"minecraft:diamond_block", "c:storage_blocks/diamond"}, {"minecraft:bone", "c:bones"}, {"minecraft:iron_ingot", "c:ingots/iron"},
                {"minecraft:iron_nugget", "c:nuggets/iron"}, {"minecraft:iron_block", "c:storage_blocks/iron"}, {"minecraft:netherite_ingot", "c:ingots/netherite"},
                {"vampirism:garlic", "c:crops/garlic"}, {"vampirism:holy_water_bottle_normal", NS + ":holy_water"}, {"werewolves:wolfsbane", NS + ":wolfsbane/common"},
                {"tensura:low_quality_magic_crystal", NS + ":magic_crystals/low"}, {"tensura:medium_quality_magic_crystal", NS + ":magic_crystals/medium"},
                {"tensura:high_quality_magic_crystal", NS + ":magic_crystals/high"}, {"minecraft:glass_bottle", NS + ":empty_bottles"},
                {"minecraft:beef", "c:foods/raw_meat"}, {"minecraft:cooked_porkchop", "c:foods/cooked_meat"}, {"minecraft:wheat", "c:crops/wheat"},
                {"minecraft:ender_pearl", "c:ender_pearls"}, {"minecraft:nether_star", "c:nether_stars"}, {"minecraft:feather", "c:feathers"},
                {"minecraft:slime_ball", "c:slimeballs"}, {"minecraft:string", "c:strings"}, {"minecraft:blaze_rod", "c:rods/blaze"},
                {"minecraft:obsidian", "c:obsidians/normal"}, {"minecraft:emerald", "c:gems/emerald"}, {"minecraft:lapis_block", "c:storage_blocks/lapis"},
                {"minecraft:redstone_block", "c:storage_blocks/redstone"}, {"minecraft:glowstone_dust", "c:dusts/glowstone"}, {"minecraft:candle", "minecraft:candles"},
                {"minecraft:oak_sapling", "minecraft:saplings"}, {NS + ":vervain", NS + ":vervain"}};
        for (String[] row : expected) {
            assertTrue(t.tagsOf(id(row[0])).contains(id(row[1])), row[0] + " is not filled by " + row[1] + ": " + t.tagsOf(id(row[0])));
        }
    }

    @Test
    void addonCatalystsCannotReplaceBloodOrHolyWaterBottles() throws IOException {
        RiteItemTable t = table();
        assertTrue(t.tagsOf(id("create_vampirism:holy_blessing")).isEmpty());
        assertTrue(t.tagsOf(id("vampirism:pure_blood_1")).isEmpty(), "pure_blood_1 must stay exact");
        String items = NS + "/tags/item/";
        Set<String> vampireBlood = values(items + "vampire_blood.json");
        assertEquals(Set.of("#vampirism:pure_blood", "vampirism:vampire_blood_bottle"), vampireBlood);
        assertEquals(Set.of("vampirism:holy_water_bottle_normal"), values(items + "holy_water.json"));
        // the Blood Offering names Vampirism's bottle with a component, so only that bottle stays exact (the unit test has no Vampirism items)
        String offering = Files.readString(data().resolve(NS + "/enchanted/circle_magic/rite/blood_offering.json"));
        assertTrue(offering.contains("\"vampirism:blood_bottle\"") && offering.contains("\"components\""), "blood_offering no longer names the bottle with its blood");
    }

    @Test
    void humanoidLiverInterchangeKeepsTheAnimalLiverOutOfProcessing() throws IOException {
        String items = NS + "/tags/item/";
        // owner 2026-12-17: both Create livers feed a hybrid type like Werewolves' liver; processing still tells them apart
        assertEquals(Set.of("werewolves:liver", "create_vampirism:liver", "create_vampirism:animal_liver"), values(items + "livers.json"));
        assertEquals(Set.of("werewolves:liver", "create_vampirism:liver"), values(items + "organs/humanoid_liver.json"));
        assertEquals(Set.of("#" + NS + ":organs/humanoid_liver"), values("create_vampirism/tags/item/organs.json"));
        String path = "create_vampirism/recipe/vampire/organs_to_blood_line/liver_to_blood.json";
        JsonObject recipe = JsonParser.parseString(Files.readString(data().resolve(path))).getAsJsonObject();
        assertEquals(NS + ":organs/humanoid_liver", recipe.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("tag").getAsString());
        JsonObject result = recipe.getAsJsonArray("results").get(0).getAsJsonObject();
        assertEquals("vampirism:blood", result.get("id").getAsString());
        assertEquals(180, result.get("amount").getAsInt());
    }

    @Test
    void everyTagOfOursTheTableNamesHasATagFile() throws IOException {
        RiteItemTable t = table();
        List<String> missing = new ArrayList<>();
        for (ResourceLocation item : t.items()) {
            for (ResourceLocation tag : t.tagsOf(item)) {
                if (tag.getNamespace().equals(NS) && !Files.exists(data().resolve(NS + "/tags/item/" + tag.getPath() + ".json"))) {
                    missing.add(tag.toString());
                }
            }
        }
        assertTrue(missing.isEmpty(), "no tag file for " + missing);
    }

    private static Set<String> values(String file) throws IOException {
        Set<String> out = new HashSet<>();
        for (JsonElement v : JsonParser.parseString(Files.readString(data().resolve(file))).getAsJsonObject().getAsJsonArray("values")) {
            out.add(v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString());
        }
        return out;
    }

    @Test
    void theNewTagsHoldTheirItemsBehindModPresence() throws IOException {
        String t = NS + "/tags/item/";
        assertTrue(values(t + "holy_water.json").contains("vampirism:holy_water_bottle_normal"));
        assertTrue(values(t + "empty_bottles.json").contains("minecraft:glass_bottle"));
        assertTrue(values(t + "silver_ammo.json").contains("werewolves:crossbow_arrow_silver_bolt"));
        assertTrue(values(t + "white_oak_ash_daggers.json").containsAll(Set.of(NS + ":white_oak_ash_dagger", NS + ":cursed_white_oak_ash_dagger")));
        assertTrue(values(t + "vervain.json").contains(NS + ":vervain"));
        assertTrue(values(t + "livers.json").contains("werewolves:liver"));
        assertTrue(values(t + "magic_crystals/low.json").contains("tensura:low_quality_magic_crystal"));
        assertTrue(values(t + "magic_crystals/medium.json").contains("tensura:medium_quality_magic_crystal"));
        assertTrue(values(t + "magic_crystals/high.json").contains("tensura:high_quality_magic_crystal"));
        assertTrue(values(NS + "/tags/block/garlic_crops.json").contains("enchanted:garlic"));
        assertTrue(values(NS + "/tags/item/touch/garlic.json").contains("#c:crops/garlic"));
        for (String file : List.of("holy_water", "silver_ammo", "livers", "magic_crystals/low", "magic_crystals/medium", "magic_crystals/high")) {
            JsonObject tag = JsonParser.parseString(Files.readString(data().resolve(t + file + ".json"))).getAsJsonObject();
            tag.getAsJsonArray("values").forEach(v -> assertTrue(v.getAsJsonObject().get("required").getAsBoolean() == false, file + " has a required entry of another mod: " + v));
        }
    }
}
