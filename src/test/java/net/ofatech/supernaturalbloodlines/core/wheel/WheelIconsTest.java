package net.ofatech.supernaturalbloodlines.core.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import org.junit.jupiter.api.Test;

class WheelIconsTest {
    private static final Path RES = root().resolve("src/main/resources/assets/supernaturalbloodlines");
    private static final Path ICONS = RES.resolve("textures/gui/sprites/icons");

    private static Path root() {
        Path at = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(at.resolve("src/main/java"))) {
            at = at.getParent();
        }
        return at;
    }

    @Test
    void everyCategoryHasItsOwnPicture() {
        Set<String> seen = new HashSet<>();
        for (PowerSource s : PowerSource.values()) {
            assertTrue(seen.add(WheelIcons.category(s, GroupView.NONE, 0, false).key()), s + " draws the same picture as another category");
        }
    }

    @Test
    void everyCategorySpriteExists() {
        for (PowerSource s : PowerSource.values()) {
            String sprite = WheelIcons.category(s, GroupView.NONE, 0, false).sprite();
            assertTrue(Files.exists(ICONS.resolve("16/" + sprite + ".png")), s + " has no 16 px " + sprite);
        }
    }

    @Test
    void everyGroupIconTheSupernaturalCategoryCanWearExists() {
        for (String sprite : new String[] {"groups", "pack", "clan", "coven", "brotherhood"}) {
            assertTrue(Files.exists(ICONS.resolve("16/" + sprite + ".png")), sprite);
        }
    }

    @Test
    void everyCategoryHasItsOwnName() throws Exception {
        JsonObject lang = JsonParser.parseString(Files.readString(RES.resolve("lang/en_us.json"))).getAsJsonObject();
        Set<String> names = new HashSet<>();
        for (PowerSource s : PowerSource.values()) {
            String key = "supernaturalbloodlines.wheel.mod." + s.name().toLowerCase(java.util.Locale.ROOT);
            assertTrue(lang.has(key), key + " is missing");
            assertTrue(names.add(lang.get(key).getAsString()), s + " is named like another category");
        }
    }

    @Test
    void contextHasTheBloodlineDropsAndOurOwnSkillsHaveTheGroupsIconWithNoKind() {
        assertEquals("bloodline", WheelIcons.category(PowerSource.CONTEXT, GroupView.NONE, 0, false).sprite());
        assertEquals("groups", WheelIcons.category(PowerSource.BLOODLINE, GroupView.NONE, 0, false).sprite());
    }

    @Test
    void infinityIsDrawnAsItsGauntletItem() {
        assertEquals(ResourceLocation.fromNamespaceAndPath("infinity", "infinity_gauntlet"), WheelIcons.category(PowerSource.INFINITY, GroupView.NONE, 0, false).item().orElseThrow());
    }

    @Test
    void aTextureIsNotAnItemAndAnItemIdIs() {
        assertFalse(WheelIcons.isItem(ResourceLocation.fromNamespaceAndPath("supernaturalbloodlines", "textures/gui/hud/bite.png")));
        assertFalse(WheelIcons.isItem(ResourceLocation.fromNamespaceAndPath("tensura", "textures/skill/extra/sense.png")));
        assertTrue(WheelIcons.isItem(WheelIcons.stoneItem("power")));
        assertEquals("infinity:power_stone", WheelIcons.stoneItem("power").toString());
    }
}
