package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** The Hybrid mob's skins (R550): the pools, the pick, and that the other mods' pictures are named, never copied. */
class HybridSkinsTest {
    @Test
    void thePoolsAreTheWerewolvesHumansAndTheVampiresWithNoSlimOrOddSizedOnes() {
        assertEquals(2, HybridSkins.WEREWOLF_HUMAN.size());
        assertEquals(15, HybridSkins.VAMPIRE.size());
        assertEquals(17, HybridSkins.ALL.size());
        assertEquals(new HashSet<>(HybridSkins.ALL).size(), HybridSkins.ALL.size(), "a skin is listed twice");
        for (String s : HybridSkins.WEREWOLF_HUMAN) {
            assertTrue(s.startsWith("werewolves:textures/entity/human/human_") && s.endsWith(".png"), s);
        }
        for (String s : HybridSkins.VAMPIRE) {
            assertTrue(s.startsWith("vampirism:textures/entity/vampire/vampire") && s.endsWith(".png"), s);
        }
        for (String s : HybridSkins.ALL) {
            assertFalse(s.contains("slim"), "the player model is the wide one; a slim skin would draw wrong: " + s);
        }
    }

    @Test
    void aPickIsAlwaysAValidVariantAndTheSameRollsGiveTheSameVariant() {
        for (boolean wolf : new boolean[] {false, true}) {
            for (int roll = 0; roll < 200; roll++) {
                double prefer = (roll % 10) / 10.0;
                int v = HybridSkins.pick(wolf, prefer, roll * 7919);
                assertTrue(HybridSkins.valid(v), "pick gave " + v);
                assertEquals(v, HybridSkins.pick(wolf, prefer, roll * 7919), "the same rolls gave another skin");
            }
        }
    }

    @Test
    void aConvertedWerewolfPrefersAWerewolfHumanSkinAndOtherwiseAVampireOne() {
        Set<Integer> preferred = new HashSet<>();
        Set<Integer> other = new HashSet<>();
        for (int roll = 0; roll < 100; roll++) {
            preferred.add(HybridSkins.pick(true, 0.0, roll));
            other.add(HybridSkins.pick(true, 0.99, roll));
        }
        assertEquals(Set.of(0, 1), preferred, "the preferred roll must pick both werewolf human skins");
        assertTrue(other.stream().allMatch(v -> v >= HybridSkins.WEREWOLF_HUMAN.size()), "the other roll must pick a vampire skin");
        assertEquals(HybridSkins.VAMPIRE.size(), other.size(), "every vampire skin must be reachable");
    }

    @Test
    void aHybridNotMadeFromAWerewolfPicksAcrossBothPools() {
        Set<Integer> seen = new HashSet<>();
        for (int roll = 0; roll < 100; roll++) {
            seen.add(HybridSkins.pick(false, 0.0, roll));
        }
        assertEquals(HybridSkins.ALL.size(), seen.size());
    }

    @Test
    void aNegativeRollStillPicksAValidSkin() {
        assertTrue(HybridSkins.valid(HybridSkins.pick(false, 0.5, Integer.MIN_VALUE)));
        assertTrue(HybridSkins.valid(HybridSkins.pick(true, 0.5, -3)));
    }

    @Test
    void aSavedValueOutsideTheListIsNotValidAndHasNoPicture() {
        assertFalse(HybridSkins.valid(HybridSkins.UNSET));
        assertFalse(HybridSkins.valid(HybridSkins.ALL.size()));
        assertNull(HybridSkins.path(HybridSkins.UNSET));
        assertNull(HybridSkins.path(99));
        assertEquals(HybridSkins.ALL.get(3), HybridSkins.path(3));
    }

    @Test
    void theOtherModsPicturesAreNamedAndNotCopiedIntoOurAssets() throws IOException {
        Path assets = SourceTree.root().resolve("src/main/resources/assets");
        assertFalse(Files.exists(assets.resolve("vampirism")), "assets/vampirism must not exist in our jar");
        assertFalse(Files.exists(assets.resolve("werewolves")), "assets/werewolves must not exist in our jar");
        Set<String> names = new HashSet<>();
        for (String s : HybridSkins.ALL) {
            names.add(s.substring(s.lastIndexOf('/') + 1));
        }
        try (Stream<Path> files = Files.walk(assets)) {
            List<Path> copies = files.filter(p -> names.contains(p.getFileName().toString())).toList();
            assertTrue(copies.isEmpty(), "another mod's skin was copied: " + copies);
        }
    }

    @Test
    void theEyesOverlayIsOurOwn64x64PictureWithSomeGlowingPixels() throws IOException {
        Path eyes = SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/" + HybridSkins.EYES_PATH);
        assertTrue(Files.isRegularFile(eyes), "missing " + eyes);
        BufferedImage img = ImageIO.read(eyes.toFile());
        assertEquals(64, img.getWidth());
        assertEquals(64, img.getHeight());
        int lit = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    lit++;
                    assertTrue(x >= 8 && x < 16 && y >= 8 && y < 16, "a glowing pixel off the face at " + x + "," + y);
                }
            }
        }
        assertTrue(lit >= 4, "the eyes are not there: " + lit);
    }
}
