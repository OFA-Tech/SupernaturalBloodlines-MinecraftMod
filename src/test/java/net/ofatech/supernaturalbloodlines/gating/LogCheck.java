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
    private static final String OUR_LOGGER = "net.ofatech.supernaturalbloodlines";

    /** Warnings the mod prints on purpose (a version it was not tested with); matched by fixed text, not by regex. */
    static final List<String> ALLOWED = List.of("is not a version this build was tested with");

    /** The GameTests provoke our own warnings and errors on purpose; their failures are reported by the tests, so the check stops here. */
    static final String TESTS_START = "tests are now running at position";

    private LogCheck() {}

    public static List<String> problems(List<String> lines) {
        Set<String> found = new LinkedHashSet<>();
        List<String> record = new ArrayList<>();
        for (String line : lines) {
            if (line.contains(TESTS_START)) {
                break;
            }
            if (HEADER.matcher(line).matches()) {
                check(record, found);
                record.clear();
            }
            record.add(line);
        }
        check(record, found);
        return new ArrayList<>(found);
    }

    private static void check(List<String> record, Set<String> found) {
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
        if (PART_FAILED.matcher(message).find()) {
            found.add(record.get(0));
        } else if (problemLevel && logger.startsWith(OUR_LOGGER) && ALLOWED.stream().noneMatch(message::contains)) {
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
