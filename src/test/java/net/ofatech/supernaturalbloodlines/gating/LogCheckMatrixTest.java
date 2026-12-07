package net.ofatech.supernaturalbloodlines.gating;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Reads build/gating/<set>/latest.log (saved by tools/gating-matrix.ps1 and tools/ci-gametest.sh), writes problems.txt next to each and
 * prints them. A set fails when its result.txt does not say state=ran, it has no latest.log, no "GAME TESTS COMPLETE" line, a required GameTest failure not listed for that set in
 * tools/gametest-known-failures.txt, or a LogCheck problem. Skipped without build/gating, except when env GATING_LOGS_REQUIRED is set
 * (only the workflows' "Check the GameTest log(s)" step sets it, not CI, which GitHub sets on every step): there build/gating must exist
 * and hold every set the workflow runs (its {@code tools/ci-gametest.sh <name>} lines), so a missing or dropped set fails the check.
 */
class LogCheckMatrixTest {
    static final String KNOWN_FAILURES = "tools/gametest-known-failures.txt";
    static final String REQUIRED_ENV = "GATING_LOGS_REQUIRED";

    @Test
    void printsProblemsOfSavedMatrixLogs() throws IOException {
        Path root = SourceTree.root().resolve("build/gating");
        boolean required = System.getenv(REQUIRED_ENV) != null;
        Assertions.assertFalse(required && !Files.isDirectory(root), REQUIRED_ENV + " (strict): no build/gating, so not one GameTest set was checked");
        Assumptions.assumeTrue(Files.isDirectory(root), "no build/gating: run tools/gating-matrix.ps1 first");
        List<String[]> knownFailures = GatingScan.knownRows(KNOWN_FAILURES, 2);
        List<String> failing = new ArrayList<>();
        if (required) {
            for (String name : ciSets()) {
                Path set = root.resolve(name);
                if (!Files.isRegularFile(set.resolve("result.txt")) || !Files.isRegularFile(set.resolve("latest.log"))) {
                    failing.add(name + " (the workflow runs it, but build/gating/" + name + " has no result.txt or latest.log)");
                }
            }
        }
        try (Stream<Path> sets = Files.list(root)) {
            for (Path set : sets.sorted().toList()) {
                if (!Files.isDirectory(set)) {
                    continue;
                }
                String name = set.getFileName().toString();
                Path result = set.resolve("result.txt");
                String state = "no result.txt";
                if (Files.isRegularFile(result)) {
                    state = Files.readAllLines(result, StandardCharsets.UTF_8).stream()
                            .filter(l -> l.startsWith("state=")).findFirst().orElse("state=?");
                }
                Path log = set.resolve("latest.log");
                List<String> problems = new ArrayList<>();
                // a run killed after its completion line (hung shutdown) still has one: only state=ran says the script saw it end
                if (!state.equals("state=ran")) {
                    problems.add("result.txt says " + state + ", not state=ran");
                }
                if (!Files.isRegularFile(log)) {
                    problems.add("no latest.log: the server did not start (see gradle.log)");
                } else {
                    List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
                    LogCheck.GameTestRun run = LogCheck.gameTests(lines);
                    if (!run.complete()) {
                        problems.add("no GAME TESTS COMPLETE line: mod loading or the world failed (an FML dependency stop exits 0)");
                    }
                    run.requiredFailed().stream().filter(t -> !known(knownFailures, name, t))
                            .forEach(t -> problems.add("required GameTest failed: " + t + " (not known for set " + name + ")"));
                    problems.addAll(LogCheck.problems(lines));
                }
                Files.write(set.resolve("problems.txt"), problems);
                System.out.println("[LogCheck] " + name + " [" + state + "]: " + problems.size() + " problem(s)");
                problems.stream().limit(8).forEach(p -> System.out.println("[LogCheck]   " + p));
                if (!problems.isEmpty()) {
                    failing.add(name + " (" + problems.size() + ")");
                }
            }
        }
        Assertions.assertTrue(failing.isEmpty(), "Problems in the saved matrix logs (see problems.txt of each): " + failing);
    }

    /** Whether {@code test} is a known failure of the set named {@code set} (a {@code <set> | <test>} line). */
    static boolean known(List<String[]> rows, String set, String test) {
        return rows.stream().anyMatch(r -> r[0].equals(set) && r[1].equals(test));
    }

    /** The sets the running workflow saves: the names after {@code tools/ci-gametest.sh} in its file (GITHUB_WORKFLOW_REF names it; build.yml otherwise). */
    static List<String> ciSets() {
        String ref = System.getenv("GITHUB_WORKFLOW_REF");
        Matcher file = Pattern.compile("(\\.github/workflows/[^@]+)@").matcher(ref == null ? "" : ref);
        return setsIn(SourceTree.read(file.find() ? file.group(1) : ".github/workflows/build.yml"));
    }

    static List<String> setsIn(String workflow) {
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("tools/ci-gametest\\.sh\\s+\"?([^\\s\"]+)").matcher(workflow);
        while (m.find()) {
            names.add(m.group(1));
        }
        Assertions.assertFalse(names.isEmpty(), "the workflow runs no tools/ci-gametest.sh set: the pattern or the workflow changed");
        return names;
    }

    @Test
    void theWorkflowSetsAndKnownFailuresAreRead() {
        Assertions.assertEquals(39, setsIn(SourceTree.read(".github/workflows/build.yml")).size(), "build.yml's GameTest sets (add the new one here)");
        Assertions.assertEquals(List.of("noLinkedMods"), setsIn(SourceTree.read(".github/workflows/build-no-mods.yml")));
        // set only on the last step, the log check, after every GameTest run: on a build/test or release step it fails without build/gating
        Assertions.assertFalse(SourceTree.read(".github/workflows/release.yml").contains(REQUIRED_ENV), "release.yml runs no GameTest set");
        for (String wf : List.of(".github/workflows/build.yml", ".github/workflows/build-no-mods.yml")) {
            String text = SourceTree.read(wf);
            int at = text.indexOf(REQUIRED_ENV);
            Assertions.assertTrue(at > text.lastIndexOf("- name:") && at == text.lastIndexOf(REQUIRED_ENV),
                    wf + ": " + REQUIRED_ENV + " must be set once, on the last step (the log check)");
        }
        Assertions.assertTrue(GatingScan.knownRows(KNOWN_FAILURES, 2).isEmpty(), KNOWN_FAILURES + " lists known failures: fix the tests instead");
        List<String[]> rows = List.<String[]>of(new String[] {"vampirism", "sometest"});
        Assertions.assertTrue(known(rows, "vampirism", "sometest"));
        Assertions.assertFalse(known(rows, "none", "sometest"), "a known failure counts only for the sets it is listed for");
    }
}
