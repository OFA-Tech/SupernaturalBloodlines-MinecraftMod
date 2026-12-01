package net.ofatech.supernaturalbloodlines.gating;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LogCheckTest {
    private static final String OURS = "[30Nov2026 16:00:00.000] [Server thread/%s] [net.ofatech.supernaturalbloodlines.%s/]: %s";

    private static String ours(String level, String logger, String message) {
        return String.format(OURS, level, logger, message);
    }

    @Test
    void noClassDefFoundFromOurClassIsReported() {
        List<String> lines = List.of(
                ours("ERROR", "core.PartLoader", "Part ARTIFACTS failed to initialise, skipping it"),
                "java.lang.reflect.InvocationTargetException: null",
                "Caused by: java.lang.NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI",
                "\tat net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactsPart.init(ArtifactsPart.java:48)");
        List<String> problems = LogCheck.problems(lines);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("failed to initialise"));
        assertTrue(problems.get(1).contains("NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI"));
    }

    @Test
    void noClassDefFoundThatDoesNotNameUsIsNotReported() {
        List<String> lines = List.of(
                "[30Nov2026 16:00:00.000] [Server thread/ERROR] [some.other.Mod/]: it broke",
                "java.lang.NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI",
                "\tat some.other.mod.Thing.run(Thing.java:1)");
        assertEquals(List.of(), LogCheck.problems(lines));
    }

    @Test
    void untestedVersionWarningIsAllowed() {
        List<String> lines = List.of(ours("WARN", "core.LinkedMods",
                "tensura 2.0.2.0 is not a version this build was tested with (2.0.1.5); it loads, but a hook may be missing (see the log lines about mixins)"));
        assertEquals(List.of(), LogCheck.problems(lines));
    }

    @Test
    void thePartOffForAMissingModWarningIsAllowed() {
        List<String> lines = List.of(ours("WARN", "SupernaturalBloodlines", "Part VAMPIRISM_TENSURA is off because a mod it needs is missing (tensura): any items, blocks and"
                + " entities of this part are removed from a world on its next save; restore the mod or back up the world first"));
        assertEquals(List.of(), LogCheck.problems(lines));
    }
    @Test
    void aWarningThatOnlyContainsTheAllowedWordsIsReported() {
        String line = ours("WARN", "core.LinkedMods", "tensura 2.0.2.0 is not a version this build was tested with (2.0.1.5); and it will crash");
        assertEquals(List.of(line), LogCheck.problems(List.of(line)));
    }

    @Test
    void warningFromTheBareModLoggerIsReported() {
        String line = "[30Nov2026 16:00:00.000] [Server thread/WARN] [supernaturalbloodlines/]: An evolution rite names the probe \"no.such\"";
        assertEquals(List.of(line), LogCheck.problems(List.of(line)));
    }

    @Test
    void warningFromAnotherLoggerThatEndsInOurNameIsNotReported() {
        String line = "[30Nov2026 16:00:00.000] [main/WARN] [some.mod.supernaturalbloodlines/]: unrelated";
        assertEquals(List.of(), LogCheck.problems(List.of(line)));
    }

    private static final String MARKER = "[30Nov2026 16:00:01.000] [Server thread/INFO] [minecraft/GameTestServer/]: 17 tests are now running at position 1, -59, 2!";

    @Test
    void aTriggerAfterTheTestsStartedIsReported() {
        List<String> lines = List.of(MARKER,
                ours("ERROR", "parts.Late", "a lazily loaded class broke"),
                "java.lang.NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI",
                "\tat net.ofatech.supernaturalbloodlines.parts.Late.run(Late.java:1)");
        assertEquals(List.of("java.lang.NoClassDefFoundError: de/teamlapen/vampirism/api/VampirismAPI"), LogCheck.problems(lines));
    }

    @Test
    void aPartThatFailedAfterTheTestsStartedIsReported() {
        String line = ours("ERROR", "core.PartLoader", "Part HUD failed to initialise, skipping it");
        assertEquals(List.of(line), LogCheck.problems(List.of(MARKER, line)));
    }

    @Test
    void anOrdinaryWarningAfterTheTestsStartedIsNotReported() {
        assertEquals(List.of(), LogCheck.problems(List.of(MARKER, ours("WARN", "SupernaturalBloodlines", "a test provoked this"))));
    }

    @Test
    void aLogWithoutTheMarkerIsCheckedToTheEnd() {
        String early = ours("WARN", "SupernaturalBloodlines", "first");
        String late = ours("ERROR", "SupernaturalBloodlines", "last");
        assertEquals(List.of(early, late), LogCheck.problems(List.of(early, ours("INFO", "SupernaturalBloodlines", "between"), late)));
    }

    @Test
    void otherWarningFromOurLoggerIsReported() {
        String line = ours("WARN", "core.EnabledParts", "part_enabled condition names unknown part 'x', treating it as disabled");
        assertEquals(List.of(line), LogCheck.problems(List.of(line)));
    }

    @Test
    void infoFromOurLoggerIsNotReported() {
        assertEquals(List.of(), LogCheck.problems(List.of(ours("INFO", "SupernaturalBloodlines", "Part ARTIFACTS: enabled"))));
    }

    @Test
    void errorFromAnotherModIsNotReported() {
        List<String> lines = List.of(
                "[30Nov2026 16:00:00.000] [main/ERROR] [de.teamlapen.vampirism.VampirismMod/]: something unrelated",
                "[30Nov2026 16:00:00.001] [main/WARN] [mixin/]: Reference map 'x.refmap.json' could not be read");
        assertEquals(List.of(), LogCheck.problems(lines));
    }

    @Test
    void failedToLoadDataOfOursIsReported() {
        String line = "[30Nov2026 16:00:00.000] [Worker-Main-1/ERROR] [net.minecraft.world.item.crafting.RecipeManager/]: "
                + "Parsing error loading recipe supernaturalbloodlines:kettle/vervain_tea";
        assertEquals(List.of(line.strip()), LogCheck.problems(List.of(line)));
    }

    @Test
    void unboundRegistryValuesOfOursAreReportedOnce() {
        List<String> lines = List.of(
                "[30Nov2026 16:00:00.000] [main/ERROR] [net.minecraft.resources.RegistryDataLoader/]: Registry loading errors:",
                "> Errors in registry minecraft:root:",
                "java.lang.IllegalStateException: Unbound values in registry ResourceKey[minecraft:root / minecraft:worldgen/configured_feature]: [supernaturalbloodlines:mountain_ash]",
                "Caused by: java.lang.IllegalStateException: Unknown registry key in ResourceKey[minecraft:block]: supernaturalbloodlines:mountain_ash_log");
        assertEquals(List.of(lines.get(2)), LogCheck.problems(lines));
    }

    @Test
    void failedToLoadDataOfAnotherModIsNotReported() {
        String line = "[30Nov2026 16:00:00.000] [Worker-Main-1/ERROR] [net.minecraft.world.item.crafting.RecipeManager/]: "
                + "Parsing error loading recipe tensura:thing";
        assertEquals(List.of(), LogCheck.problems(List.of(line)));
    }

    @Test
    void whatTheGameTestsProvokeIsNotReported() {
        List<String> lines = List.of(
                ours("ERROR", "core.PartLoader", "Part HUD failed to initialise, skipping it"),
                "[30Nov2026 16:00:01.000] [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: 17 tests are now running at position 1, -59, 2!",
                ours("WARN", "SupernaturalBloodlines", "test-1 (permission 0) tried the OP command row D4 from the hub and was refused"));
        assertEquals(List.of(lines.get(0)), LogCheck.problems(lines));
    }

    private static String gameTest(String message) {
        return "[30Nov2026 21:05:45.070] [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: " + message;
    }

    @Test
    void gameTestRunListsOnlyTheRequiredFailures() {
        LogCheck.GameTestRun run = LogCheck.gameTests(List.of(
                gameTest("========= 2836 GAME TESTS COMPLETE IN 25.90 s ======================"),
                gameTest("2 required tests failed :("),
                gameTest("   - onlyeveryfifthtickbuildsforaviewer"),
                gameTest("   - acooldownchangesendsexactlyoneupdate"),
                gameTest("===================================================="),
                gameTest("1 optional tests failed"),
                gameTest("   - optionalone")));
        assertTrue(run.complete());
        assertEquals(List.of("onlyeveryfifthtickbuildsforaviewer", "acooldownchangesendsexactlyoneupdate"), run.requiredFailed());
    }

    @Test
    void gameTestRunWithoutTheCompletionLineIsNotComplete() {
        LogCheck.GameTestRun run = LogCheck.gameTests(List.of(ours("ERROR", "core.PartLoader", "Part HUD failed to initialise, skipping it")));
        assertTrue(!run.complete());
        assertEquals(List.of(), run.requiredFailed());
    }

    @Test
    void sameLineIsListedOnce() {
        String line = ours("ERROR", "core.PartLoader", "Part HUD failed to initialise, skipping it");
        assertEquals(1, LogCheck.problems(List.of(line, line)).size());
    }
}
