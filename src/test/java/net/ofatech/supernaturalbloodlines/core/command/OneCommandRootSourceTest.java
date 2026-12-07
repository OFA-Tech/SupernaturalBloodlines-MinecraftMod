package net.ofatech.supernaturalbloodlines.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** The mod has one command root, {@code /supernaturalbloodlines}: no source registers another one (no {@code /sb}, {@code /pack}, {@code /ward}, ...). */
class OneCommandRootSourceTest {
    private static final Pattern LITERAL_REGISTERED = Pattern.compile("\\.register\\(\\s*(?:net\\.minecraft\\.commands\\.)?Commands\\.literal\\(\\s*([^)]*)\\)");
    private static final Pattern DISPATCHER_REGISTER = Pattern.compile("(?:\\bd|\\bdispatcher|getDispatcher\\(\\)|e\\.getDispatcher\\(\\))\\.register\\(\\s*([^\\s(]+)");

    @Test
    void noSourceRegistersALiteralRootOtherThanTheModId() {
        List<String> bad = new ArrayList<>();
        for (String file : SourceTree.javaFiles("main")) {
            Matcher m = LITERAL_REGISTERED.matcher(SourceTree.read(file));
            while (m.find()) {
                if (!m.group(1).trim().equals("SupernaturalBloodlines.MODID")) {
                    bad.add(file + " registers the root " + m.group(1).trim());
                }
            }
        }
        assertTrue(bad.isEmpty(), "another command root: " + bad);
    }

    @Test
    void everyRegistrationOfTheModStartsFromTheOneRoot() {
        List<String> bad = new ArrayList<>();
        int seen = 0;
        for (String file : SourceTree.javaFiles("main")) {
            if (file.contains("/gametest/")) {
                continue; // a test builds a dispatcher of its own
            }
            Matcher m = DISPATCHER_REGISTER.matcher(SourceTree.read(file));
            while (m.find()) {
                seen++;
                if (!m.group(1).startsWith("ModCommands.") && !m.group(1).startsWith("net.ofatech.supernaturalbloodlines.core.command.ModCommands.")) {
                    bad.add(file + " registers " + m.group(1));
                }
            }
        }
        assertTrue(seen >= 14, "found only " + seen + " registrations: the pattern no longer matches the sources");
        assertTrue(bad.isEmpty(), "a registration that does not start from ModCommands.root(), admin() or edit(): " + bad);
    }

    @Test
    void theRootLiteralIsBuiltInOnePlace() {
        String source = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/core/command/ModCommands.java");
        Matcher m = Pattern.compile("Commands\\.literal\\(([^)]*)\\)").matcher(source);
        List<String> literals = new ArrayList<>();
        while (m.find()) {
            literals.add(m.group(1));
        }
        assertEquals(List.of("SupernaturalBloodlines.MODID", "\"admin\"", "\"edit\""), literals);
    }
}
