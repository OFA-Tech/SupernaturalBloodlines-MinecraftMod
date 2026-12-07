package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I13 (R722): Better Combat weapon attributes for our hand weapons. Better Combat reads {@code data/<item namespace>/weapon_attributes/<item>.json}
 * and nothing without it, so the files need no condition. The parents and animations must exist in Better Combat 2.4.0 (checked against its jar when the pack
 * folder is there).
 */
class WeaponAttributesDataTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final Set<String> BUILT_IN_PARENTS = Set.of("bettercombat:dagger", "bettercombat:spear");
    private static final List<String> WEAPONS = List.of("white_oak_ash_dagger", "cursed_white_oak_ash_dagger", "silver_dagger", "white_oak_stake", "mikaels_stake", "valet_pike");

    private static Path root() {
        Path base = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(base.resolve("src/main/java"))) {
            base = base.getParent();
        }
        return base;
    }

    private static Path dir() {
        return root().resolve("src/main/resources/data/supernaturalbloodlines/weapon_attributes");
    }

    private static JsonObject read(String weapon) throws IOException {
        return JsonParser.parseString(Files.readString(dir().resolve(weapon + ".json"))).getAsJsonObject();
    }

    @Test
    void everyHandWeaponHasAnAttributeFileAndNothingElseDoes() throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir())) {
            files.forEach(f -> found.add(f.getFileName().toString().replace(".json", "")));
        }
        assertEquals(Set.copyOf(WEAPONS), Set.copyOf(found), "the taser is a use item and is left out on purpose");
        for (String w : WEAPONS) {
            assertTrue(Files.exists(root().resolve("src/main/resources/assets/supernaturalbloodlines/models/item/" + w + ".json")), w + " is not one of our items");
        }
    }

    @Test
    void everyFileInheritsABuiltInOfBetterCombat() throws IOException {
        for (String w : WEAPONS) {
            String parent = read(w).get("parent").getAsString();
            assertTrue(BUILT_IN_PARENTS.contains(parent), w + " has parent " + parent);
        }
    }

    @Test
    void theStakesStabWithOneHand() throws IOException {
        for (String w : List.of("white_oak_stake", "mikaels_stake")) {
            JsonObject attrs = read(w).getAsJsonObject("attributes");
            assertTrue(!attrs.has("two_handed") || !attrs.get("two_handed").getAsBoolean(), w + " must stay one-handed");
            JsonObject attack = attrs.getAsJsonArray("attacks").get(0).getAsJsonObject();
            assertEquals("FORWARD_BOX", attack.get("hitbox").getAsString(), w);
            assertEquals("bettercombat:one_handed_stab", attack.get("animation").getAsString(), w);
        }
    }

    @Test
    void theParentsAndAnimationsExistInTheBetterCombatJarWhenItIsThere() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        Path jar;
        try (Stream<Path> files = Files.list(mods)) {
            jar = files.filter(f -> f.getFileName().toString().startsWith("bettercombat-neoforge")).findFirst().orElse(null);
        }
        Assumptions.assumeTrue(jar != null, "no Better Combat jar in the pack folder");
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (String parent : BUILT_IN_PARENTS) {
                assertTrue(zip.getEntry("data/bettercombat/weapon_attributes/" + parent.substring("bettercombat:".length()) + ".json") != null, parent);
            }
            for (String w : WEAPONS) {
                JsonObject attrs = read(w).has("attributes") ? read(w).getAsJsonObject("attributes") : new JsonObject();
                if (attrs.has("attacks")) {
                    for (JsonElement a : attrs.getAsJsonArray("attacks")) {
                        String anim = a.getAsJsonObject().get("animation").getAsString();
                        ZipEntry e = zip.getEntry("assets/bettercombat/player_animations/" + anim.substring("bettercombat:".length()) + ".json");
                        assertTrue(e != null, w + " names the animation " + anim);
                    }
                }
            }
        }
    }
}
