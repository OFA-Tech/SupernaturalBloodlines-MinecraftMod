package net.ofatech.supernaturalbloodlines.gating;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Reads build/gating/<set>/latest.log (saved by tools/gating-matrix.ps1), writes problems.txt next to each and prints them. Fails when a set has a problem; skipped without build/gating. */
class LogCheckMatrixTest {
    @Test
    void printsProblemsOfSavedMatrixLogs() throws IOException {
        // the unit-test working directory is build/minecraft-junit, so look upwards
        Path root = null;
        for (Path dir = Path.of("").toAbsolutePath(); dir != null && root == null; dir = dir.getParent()) {
            root = Files.isDirectory(dir.resolve("build/gating")) ? dir.resolve("build/gating") : null;
        }
        Assumptions.assumeTrue(root != null, "no build/gating: run tools/gating-matrix.ps1 first");
        List<String> failing = new java.util.ArrayList<>();
        try (Stream<Path> sets = Files.list(root)) {
            for (Path set : sets.sorted().toList()) {
                if (!Files.isDirectory(set)) {
                    continue;
                }
                Path result = set.resolve("result.txt");
                String state = "no result.txt";
                if (Files.isRegularFile(result)) {
                    state = Files.readAllLines(result, java.nio.charset.StandardCharsets.UTF_8).stream()
                            .filter(l -> l.startsWith("state=")).findFirst().orElse("state=?");
                }
                Path log = set.resolve("latest.log");
                if (!Files.isRegularFile(log)) {
                    System.out.println("[LogCheck] " + set.getFileName() + " [" + state + "]: no latest.log, nothing checked");
                    continue;
                }
                List<String> problems = LogCheck.problems(Files.readAllLines(log, java.nio.charset.StandardCharsets.UTF_8));
                Files.write(set.resolve("problems.txt"), problems);
                System.out.println("[LogCheck] " + set.getFileName() + " [" + state + "]: " + problems.size() + " problem(s)");
                problems.stream().limit(8).forEach(p -> System.out.println("[LogCheck]   " + p));
                if (!problems.isEmpty()) {
                    failing.add(set.getFileName() + " (" + problems.size() + ")");
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(failing.isEmpty(), "LogCheck problems in the saved matrix logs (see problems.txt of each): " + failing);
    }
}
