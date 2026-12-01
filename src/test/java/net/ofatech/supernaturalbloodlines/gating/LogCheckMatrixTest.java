package net.ofatech.supernaturalbloodlines.gating;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Reads build/gating/<set>/latest.log (saved by tools/gating-matrix.ps1 and tools/ci-gametest.sh), writes problems.txt next to each and
 * prints them. A set fails when it has no latest.log, no "GAME TESTS COMPLETE" line, a required GameTest failure not in
 * tools/gametest-known-failures.txt, or a LogCheck problem. Skipped without build/gating.
 */
class LogCheckMatrixTest {
    @Test
    void printsProblemsOfSavedMatrixLogs() throws IOException {
        // the unit-test working directory is build/minecraft-junit, so look upwards
        Path root = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && root == null; dir = dir.getParent()) {
            root = Files.isDirectory(dir.resolve("build/gating")) ? dir.resolve("build/gating") : null;
        }
        Assumptions.assumeTrue(root != null, "no build/gating: run tools/gating-matrix.ps1 first");
        List<String> knownFailures = Files.readAllLines(root.getParent().getParent().resolve("tools/gametest-known-failures.txt"), StandardCharsets.UTF_8)
                .stream().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
        List<String> failing = new ArrayList<>();
        try (Stream<Path> sets = Files.list(root)) {
            for (Path set : sets.sorted().toList()) {
                if (!Files.isDirectory(set)) {
                    continue;
                }
                Path result = set.resolve("result.txt");
                String state = "no result.txt";
                if (Files.isRegularFile(result)) {
                    state = Files.readAllLines(result, StandardCharsets.UTF_8).stream()
                            .filter(l -> l.startsWith("state=")).findFirst().orElse("state=?");
                }
                Path log = set.resolve("latest.log");
                List<String> problems = new ArrayList<>();
                if (!Files.isRegularFile(log)) {
                    problems.add("no latest.log: the server did not start (see gradle.log)");
                } else {
                    List<String> lines = Files.readAllLines(log, StandardCharsets.UTF_8);
                    LogCheck.GameTestRun run = LogCheck.gameTests(lines);
                    if (!run.complete()) {
                        problems.add("no GAME TESTS COMPLETE line: mod loading or the world failed (an FML dependency stop exits 0)");
                    }
                    run.requiredFailed().stream().filter(t -> !knownFailures.contains(t))
                            .forEach(t -> problems.add("required GameTest failed: " + t));
                    problems.addAll(LogCheck.problems(lines));
                }
                Files.write(set.resolve("problems.txt"), problems);
                System.out.println("[LogCheck] " + set.getFileName() + " [" + state + "]: " + problems.size() + " problem(s)");
                problems.stream().limit(8).forEach(p -> System.out.println("[LogCheck]   " + p));
                if (!problems.isEmpty()) {
                    failing.add(set.getFileName() + " (" + problems.size() + ")");
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(failing.isEmpty(), "Problems in the saved matrix logs (see problems.txt of each): " + failing);
    }
}
