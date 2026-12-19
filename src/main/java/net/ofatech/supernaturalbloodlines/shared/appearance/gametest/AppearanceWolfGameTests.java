package net.ofatech.supernaturalbloodlines.shared.appearance.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import java.util.Optional;
import java.util.Set;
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
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;

/** The Werewolves section through Werewolves' own per-form setters. Registered only with Werewolves. */
@PrefixGameTestTemplate(false)
public final class AppearanceWolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AppearanceWolfGameTests() {
    }

    private static ServerPlayer wolf(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("werewolves"), "the test needs Werewolves");
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNewWerewolfOwnsTheHumanFormOnly(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        helper.assertTrue(WolfLook.owned(p).equals(Set.of("HUMAN")), "the owned forms are " + WolfLook.owned(p));
        helper.assertTrue(WolfLook.current(p).isEmpty() && WolfLook.isWerewolf(p), "an untransformed werewolf must still have a rank");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void eachFormKeepsItsOwnLook(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        helper.assertTrue(AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(0, 2, true)), "the human form's setters refused a valid look");
        helper.assertTrue(WolfLook.read(p, "HUMAN").equals(Optional.of(new LookPreset.Wolf(0, 2, true))), "read back " + WolfLook.read(p, "HUMAN"));
        helper.assertTrue(WolfLook.read(p, "BEAST").isEmpty(), "a form that is not owned has a look");
        helper.assertTrue(!AppearanceService.setWolf(p, "BEAST", new LookPreset.Wolf(1, 1, true)), "a form that is not owned was written");
        helper.assertTrue(!AppearanceService.setWolf(p, "NONE", new LookPreset.Wolf(1, 1, true)) && !AppearanceService.setWolf(p, "DRAGON", new LookPreset.Wolf(1, 1, true)), "an unknown form was written");
        helper.succeed();
    }

    /** The human page's colour row (owner bug, jar DEE52122): a preset swatch sends the ears skin and clears Custom, Custom sends a colour; both are kept. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHumanFormsColourSwatchesAreKept(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        helper.assertTrue(AppearanceService.setFur(p, "HUMAN", 0x3FA8E0) && p.getData(AppearanceSaved.FUR).of("HUMAN") == 0x3FA8E0, "Custom was refused");
        helper.assertTrue(AppearanceService.setFur(p, "HUMAN", -1) && AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(2, 0, false)), "a preset was refused");
        helper.assertTrue(p.getData(AppearanceSaved.FUR).of("HUMAN") < 0 && WolfLook.read(p, "HUMAN").equals(Optional.of(new LookPreset.Wolf(2, 0, false))),
                "the preset was not kept: " + WolfLook.read(p, "HUMAN") + ", fur " + p.getData(AppearanceSaved.FUR));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWhoIsNoWerewolfIsRefused(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("werewolves"), "the test needs Werewolves");
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!WolfLook.isWerewolf(p) && WolfLook.owned(p).isEmpty() && !AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(0, 0, true)),
                "a human got a werewolf's look");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPresetCarriesTheWerewolfLookPerForm(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(0, 3, true));
        helper.assertTrue(AppearanceService.save(p, 2, "Moon"), "save was refused");
        helper.assertTrue(p.getData(AppearanceSaved.PRESETS).slot(2).wolf().equals(java.util.Map.of("HUMAN", new LookPreset.Wolf(0, 3, true))), "the preset is " + p.getData(AppearanceSaved.PRESETS).slot(2));
        AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(0, 0, false));
        helper.assertTrue(AppearanceService.apply(p, 2) && WolfLook.read(p, "HUMAN").equals(Optional.of(new LookPreset.Wolf(0, 3, true))), "apply did not put the look back");
        helper.succeed();
    }
}
