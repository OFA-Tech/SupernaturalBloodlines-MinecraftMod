package net.ofatech.supernaturalbloodlines.shared.appearance.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VReference;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;

/** The Vampire section through Vampirism's own setters. Registered only with Vampirism. */
@PrefixGameTestTemplate(false)
public final class AppearanceVampireGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AppearanceVampireGameTests() {
    }

    private static ServerPlayer vampire(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("vampirism"), "the test needs Vampirism");
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void fangsEyesAndGlowRoundTripThroughVampirism(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        helper.assertTrue(VampireLook.isVampire(p), "a vampire is not seen as one");
        helper.assertTrue(AppearanceService.setVampire(p, new LookPreset.Vampire(3, 2, true)), "the setters refused a valid look");
        Optional<LookPreset.Vampire> now = VampireLook.read(p);
        helper.assertTrue(now.equals(Optional.of(new LookPreset.Vampire(3, 2, true))), "the look read back is " + now);
        helper.assertTrue(AppearanceService.setVampire(p, new LookPreset.Vampire(0, 0, false)) && VampireLook.read(p).equals(Optional.of(new LookPreset.Vampire(0, 0, false))), "it could not be put back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNumberVampirismDoesNotHaveIsRefusedAndLeavesTheOldOne(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        AppearanceService.setVampire(p, new LookPreset.Vampire(2, 1, false));
        helper.assertTrue(!AppearanceService.setVampire(p, new LookPreset.Vampire(63, 1, false)), "an impossible fang was accepted");
        helper.assertTrue(VampireLook.read(p).get().fang() == 2, "the fang changed to " + VampireLook.read(p));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWhoIsNoVampireIsRefused(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("vampirism"), "the test needs Vampirism");
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!VampireLook.isVampire(p) && !AppearanceService.setVampire(p, new LookPreset.Vampire(1, 1, true)), "a human got a vampire's look");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPresetCarriesTheVampireLook(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        AppearanceService.setVampire(p, new LookPreset.Vampire(4, 3, true));
        helper.assertTrue(AppearanceService.save(p, 0, "Fanged"), "save was refused");
        helper.assertTrue(p.getData(AppearanceSaved.PRESETS).slot(0).vampire().equals(Optional.of(new LookPreset.Vampire(4, 3, true))), "the preset did not capture the look");
        AppearanceService.setVampire(p, new LookPreset.Vampire(0, 0, false));
        helper.assertTrue(AppearanceService.apply(p, 0) && VampireLook.read(p).equals(Optional.of(new LookPreset.Vampire(4, 3, true))), "apply did not put the look back");
        helper.succeed();
    }
}
