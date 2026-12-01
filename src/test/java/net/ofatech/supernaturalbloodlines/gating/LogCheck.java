package net.ofatech.supernaturalbloodlines.gating;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads a latest.log and lists what the mod got wrong at boot. Plain Java, no Minecraft classes. */
public final class LogCheck {
    private static final Pattern HEADER = Pattern.compile("^\\[[^\\]]+\\] \\[[^/\\]]+/(\\w+)\\] \\[([^\\]]*?)/?\\]: (.*)$");
    private static final Pattern TRIGGER = Pattern.compile(
            "NoClassDefFoundError|ClassNotFoundException|Failed to load|Failed to parse|Parsing error|Couldn't parse|Unbound values in registry|Unknown registry key");
    private static final Pattern OURS = Pattern.compile("net[./]ofatech[./]supernaturalbloodlines|supernaturalbloodlines:");
    private static final Pattern PART_FAILED = Pattern.compile("Part \\S+ failed to initialise");
    /** The mod logs under its package name in most places and under the bare mod id (LogUtils in Probes, FoxAblazeProbe, RaphaelMerge, SupernaturalState) in some. */
    private static final String OUR_LOGGER = "net.ofatech.supernaturalbloodlines";
    private static final String OUR_BARE_LOGGER = "supernaturalbloodlines";

    /**
     * Warnings the mod prints on purpose, as the whole message with {} for each argument (see LinkedMods.warnUntested and the part lines of SupernaturalBloodlines). A message must match one of
     * them from its first to its last character.
     */
    static final List<String> ALLOWED = List.of(
            "{} {} is not a version this build was tested with ({}); it loads, but a hook may be missing (see the log lines about mixins)",
            "Part {} is off because a mod it needs is missing ({}): any items, blocks and entities of this part are removed from a world on its next save; restore the mod or back up the world first");

    /** The GameTests provoke our own warnings and errors on purpose; after this line only the trigger and part-failed rules apply. */
    static final String TESTS_START = "tests are now running at position";

    private static final List<Pattern> ALLOWED_PATTERNS = ALLOWED.stream().map(LogCheck::template).toList();

    private LogCheck() {}

    private static Pattern template(String text) {
        StringBuilder regex = new StringBuilder();
        for (String piece : text.split("\\{}", -1)) {
            if (regex.length() > 0) {
                regex.append(".+?");
            }
            regex.append(Pattern.quote(piece));
        }
        return Pattern.compile(regex.toString());
    }

    private static final Pattern GAMETEST_LINE = Pattern.compile("\\[[^\\]]*GameTestServer/?\\]: (.*)$");

    /** How a GameTest run ended: whether "GAME TESTS COMPLETE" was printed, and the required tests listed as failed. */
    public record GameTestRun(boolean complete, List<String> requiredFailed) {}

    public static GameTestRun gameTests(List<String> lines) {
        boolean complete = false;
        boolean inRequired = false;
        List<String> requiredFailed = new ArrayList<>();
        for (String line : lines) {
            Matcher m = GAMETEST_LINE.matcher(line);
            if (!m.find()) {
                continue;
            }
            String message = m.group(1);
            if (message.contains("GAME TESTS COMPLETE")) {
                complete = true;
            } else if (message.matches("\\d+ required tests failed.*")) {
                inRequired = true;
            } else if (inRequired && message.startsWith("   - ")) {
                requiredFailed.add(message.substring(5).strip());
            } else {
                inRequired = false;
            }
        }
        return new GameTestRun(complete, requiredFailed);
    }

    public static List<String> problems(List<String> lines) {
        Set<String> found = new LinkedHashSet<>();
        List<String> record = new ArrayList<>();
        boolean testsStarted = false;
        boolean recordAfterStart = false;
        for (String line : lines) {
            if (HEADER.matcher(line).matches()) {
                check(record, recordAfterStart, found);
                record.clear();
                recordAfterStart = testsStarted;
            }
            record.add(line);
            if (line.contains(TESTS_START)) {
                testsStarted = true;
            }
        }
        check(record, recordAfterStart, found);
        return new ArrayList<>(found);
    }

    private static void check(List<String> record, boolean afterTestsStarted, Set<String> found) {
        if (record.isEmpty()) {
            return;
        }
        Matcher header = HEADER.matcher(record.get(0));
        if (!header.matches()) {
            return;
        }
        String level = header.group(1);
        String logger = header.group(2);
        String message = header.group(3);
        boolean problemLevel = level.equals("WARN") || level.equals("ERROR") || level.equals("FATAL");
        boolean ourLogger = logger.startsWith(OUR_LOGGER) || logger.equals(OUR_BARE_LOGGER);
        if (PART_FAILED.matcher(message).find()) {
            found.add(record.get(0));
        } else if (!afterTestsStarted && problemLevel && ourLogger && ALLOWED_PATTERNS.stream().noneMatch(p -> p.matcher(message).matches())) {
            found.add(record.get(0));
        }
        if (OURS.matcher(String.join("\n", record)).find()) {
            for (String line : record) {
                if (TRIGGER.matcher(line).find()) {
                    found.add(line.strip());
                    break;
                }
            }
        }
    }
}
