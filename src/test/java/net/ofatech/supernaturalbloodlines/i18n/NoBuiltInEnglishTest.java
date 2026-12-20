package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * No shown English is built into the code (spec guard 2): a {@code Component.literal(...)} whose string has letters fails outside the allow-list, and in
 * the hub and HUD client packages so does a literal of a variable, unless it is plainly a number or text already resolved from a key
 * ({@link #plainlySafe}) or the allow-list names it with a reason. A source scan, in the style of {@code ModRefsSourceTest}.
 * <p>
 * Allow-list lines, {@code src/test/resources/i18n/literal-allowlist.txt}: {@code <path> | <argument as written> # <reason>}, or {@code <path> | * # <reason>}
 * for a whole file (debug, dev and GameTest classes), or {@code <dir>/ | * # <reason>} for every file below a folder.
 */
class NoBuiltInEnglishTest {
    private static final String ALLOW = "src/test/resources/i18n/literal-allowlist.txt";
    private static final Pattern CALL = Pattern.compile("Component\\.literal\\(");
    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern WORD = Pattern.compile("[A-Za-z]{2,}");
    private static final List<String> HUB_HUD = List.of("src/main/java/net/ofatech/supernaturalbloodlines/parts/supernatural/client/hub/",
            "src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/", "src/main/java/net/ofatech/supernaturalbloodlines/shared/hub/");

    record Allow(String path, String arg, String reason) {
        boolean covers(String file, String argument) {
            return (path.endsWith("/") ? file.startsWith(path) : file.equals(path)) && (arg.equals("*") || arg.equals(argument));
        }
    }

    static List<Allow> allowList() {
        List<Allow> out = new ArrayList<>();
        for (String line : SourceTree.read(ALLOW).split("\\R")) {
            if (line.isBlank() || line.startsWith("//")) {
                continue;
            }
            int bar = line.indexOf(" | ");
            int hash = line.lastIndexOf(" # ");
            assertTrue(bar > 0 && hash > bar && !line.substring(hash + 3).isBlank(), "allow-list line needs '<path> | <argument> # <reason>': " + line);
            out.add(new Allow(line.substring(0, bar).trim(), line.substring(bar + 3, hash).trim(), line.substring(hash + 3).trim()));
        }
        return out;
    }

    /** Every {@code Component.literal(<argument>)} of a file, as {@code [line, argument]}. */
    static List<String[]> literals(String src) {
        List<String[]> out = new ArrayList<>();
        Matcher m = CALL.matcher(src);
        while (m.find()) {
            int depth = 1;
            int i = m.end();
            boolean inString = false;
            for (; i < src.length() && depth > 0; i++) {
                char c = src.charAt(i);
                if (inString) {
                    if (c == '\\') {
                        i++;
                    } else if (c == '"') {
                        inString = false;
                    }
                } else if (c == '"') {
                    inString = true;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                }
            }
            String arg = src.substring(m.end(), i - 1).replaceAll("\\s+", " ").trim();
            out.add(new String[] {String.valueOf(src.substring(0, m.start()).split("\n", -1).length), arg});
        }
        return out;
    }

    /** True when a string literal in the argument has a word: {@code \\uXXXX} escapes are not words. */
    static boolean hasWords(String arg) {
        Matcher s = STRING.matcher(arg);
        while (s.find()) {
            if (WORD.matcher(s.group(1).replaceAll("\\\\u[0-9a-fA-F]{4}", "").replaceAll("\\\\.", "")).find()) {
                return true;
            }
        }
        return false;
    }

    /** A number or a hex colour (String.valueOf, Integer.toString, String.format of a number), or text already resolved from a component. */
    static boolean plainlySafe(String arg) {
        String bare = STRING.matcher(arg).replaceAll("\"\"");
        return bare.matches("(String\\.valueOf|Integer\\.toString|Long\\.toString)\\(.*") || arg.matches("String\\.format\\(\"[^\"a-zA-Z]*%[0-9]*[dX06x.]*[^\"a-zA-Z]*\".*")
                || bare.contains(".getString()");
    }

    private static List<String> offenders(boolean variables) {
        List<Allow> allow = allowList();
        List<String> out = new ArrayList<>();
        for (String file : SourceTree.javaFiles("main")) {
            boolean hubHud = HUB_HUD.stream().anyMatch(file::startsWith);
            if (variables && !hubHud) {
                continue;
            }
            for (String[] lit : literals(SourceTree.read(file))) {
                String arg = lit[1];
                boolean flagged = variables ? !arg.startsWith("\"") && !hasWords(arg) && !plainlySafe(arg) : hasWords(arg);
                if (flagged && allow.stream().noneMatch(a -> a.covers(file, arg))) {
                    out.add(file + ":" + lit[0] + " | " + arg);
                }
            }
        }
        return out;
    }

    @Test
    void noLetterLiteralsOutsideAllowlist() {
        List<String> bad = offenders(false);
        assertTrue(bad.isEmpty(), bad.size() + " Component.literal with English: make them Component.translatable, or allow-list them with a reason:\n" + String.join("\n", bad));
    }

    @Test
    void noVariableLiteralsInHubAndHudOutsideAllowlist() {
        List<String> bad = offenders(true);
        assertTrue(bad.isEmpty(), bad.size() + " Component.literal(<variable>) in the hub or HUD: send a key, or allow-list a name, number or resolved text:\n" + String.join("\n", bad));
    }

    @Test
    void allowListLinesStillMatchSomething() {
        Set<String> used = new LinkedHashSet<>();
        for (String file : SourceTree.javaFiles("main")) {
            for (String[] lit : literals(SourceTree.read(file))) {
                allowList().stream().filter(a -> a.covers(file, lit[1])).forEach(a -> used.add(a.path() + " | " + a.arg()));
            }
        }
        List<String> stale = allowList().stream().map(a -> a.path() + " | " + a.arg()).filter(k -> !used.contains(k)).toList();
        assertTrue(stale.isEmpty(), "allow-list lines that no longer match a literal (delete them): " + stale);
    }
}
