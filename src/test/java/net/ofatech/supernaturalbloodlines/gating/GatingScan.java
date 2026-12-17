package net.ofatech.supernaturalbloodlines.gating;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.core.Part;

/**
 * The source-text helpers of the required-mods sweep (batch A2): which mod a class name or a data namespace belongs to, which part a file sits in, and
 * what our mixin configs gate on. Source text only: the other mods are not on the test runtime classpath, so nothing here loads their classes.
 * Files are named relative to {@link #ROOT} with forward slashes, as in the inventory.
 */
public final class GatingScan {
    public static final String ROOT = "src/main/java/net/ofatech/supernaturalbloodlines/";
    private static final String PARTS_PACKAGE = "net.ofatech.supernaturalbloodlines.parts.";

    /** Java package prefix -> the mod id whose {@code isLoaded} makes it safe. Longest prefix first where two share a root. */
    private static final Map<String, String> PACKAGES = new LinkedHashMap<>();
    /** Data namespace -> mod id. Our own and the vanilla/NeoForge/common namespaces are absent (they need no mod). */
    private static final Map<String, String> NAMESPACES = new LinkedHashMap<>();

    static {
        PACKAGES.put("de.teamlapen.vampirism", "vampirism");
        PACKAGES.put("de.teamlapen.werewolves", "werewolves");
        PACKAGES.put("io.github.manasmods", "tensura"); // tensura and manascore (incl. manascore_race) ship together
        PACKAGES.put("dev.architectury", "tensura"); // shortcut: Architectury reaches us only as Tensura's dependency; give it its own id if a part ever needs it alone
        PACKAGES.put("net.favouriteless.enchanted", "enchanted");
        PACKAGES.put("net.favouriteless.modopedia", "modopedia");
        PACKAGES.put("top.theillusivec4.curios", "curios");
        PACKAGES.put("io.wispforest.accessories", "accessories");
        PACKAGES.put("software.bernie.geckolib", "geckolib");
        PACKAGES.put("com.lukeolafp.relativeblocks", "relativeblocks");
        PACKAGES.put("dev.corgitaco", "enhancedcelestials2core");
        PACKAGES.put("xaero.pac", "openpartiesandclaims");
        PACKAGES.put("dev.dedek.greatsage", "greatsage");
        PACKAGES.put("com.simplygray.tensuraaddon", "ascension");
        PACKAGES.put("com.foxablazeultimate", "foxablazeultimate");
        PACKAGES.put("snownee.jade", "jade");
        PACKAGES.put("mezz.jei", "jei");
        PACKAGES.put("net.pixelbank.burnt", "burnt");
        PACKAGES.put("dev.vitral.smouldered", "smouldered");
        PACKAGES.put("net.blay09.mods.waystones", "waystones");
        PACKAGES.put("net.blay09.mods.balm", "balm");
        PACKAGES.put("nx.pingwheel", "pingwheel");
        PACKAGES.put("net.p3pp3rf1y.sophisticatedbackpacks", "sophisticatedbackpacks");
        PACKAGES.put("net.p3pp3rf1y.sophisticatedcore", "sophisticatedcore");
        PACKAGES.put("net.p3pp3rf1y.sophisticatedstorage", "sophisticatedstorage");
        PACKAGES.put("de.maxhenkel.voicechat", "voicechat");

        for (String id : List.of("vampirism", "werewolves", "tensura", "enchanted", "modopedia", "curios", "accessories", "geckolib", "relativeblocks", "enhancedcelestials2core",
                "openpartiesandclaims", "ascension", "mysticism", "stextras", "greatsage", "infinity", "foxablazeultimate", "tensurahorizons", "tensura_kumodesu",
                "enhancedcelestials2defaultlunarevents", "jade", "jei", "burnt", "smouldered", "waystones", "balm", "pingwheel", "sophisticatedbackpacks", "sophisticatedcore", "sophisticatedstorage")) {
            NAMESPACES.put(id, id);
        }
        NAMESPACES.put("burnt_additions", "burnt");
        NAMESPACES.put("manascore", "tensura");
        NAMESPACES.put("manascore_race", "tensura");
        NAMESPACES.put("create", "create");
        NAMESPACES.put("create_vampirism", "create_vampirism");
        // compat wave 2 (R700): creature mods of the OFA Holy Packs named in entity_blood.json and the entity tags; data only, no code reference
        for (String id : List.of("alexsmobs", "alexscaves", "cataclysm", "twilightforest", "aether", "deep_aether", "friendsandfoes", "graveyard", "quark", "mowziesmobs",
                "golemoverhaul", "mutantmonsters", "bookofdragons", "deeperdarker", "born_in_chaos_v1", "creeperoverhaul", "endermanoverhaul", "bettercombat", "supplementaries", "industrialforegoing", "cyclic")) {
            NAMESPACES.put(id, id);
        }
    }

    private static final Pattern FOREIGN = Pattern.compile("(?<![\\w.])("
            + PACKAGES.keySet().stream().map(Pattern::quote).collect(Collectors.joining("|")) + ")(?!\\w)");

    private GatingScan() {
    }

    /** The mod an import or fully-qualified name belongs to ({@code de.teamlapen.vampirism.api.VampirismAPI} -> vampirism). */
    public static Optional<String> modOf(String importOrFqn) {
        String name = importOrFqn.trim();
        return PACKAGES.entrySet().stream().filter(e -> name.equals(e.getKey()) || name.startsWith(e.getKey() + ".")).map(Map.Entry::getValue).findFirst();
    }

    /** The mod a data namespace belongs to ({@code manascore_race} -> tensura); empty for ours, vanilla, {@code c} and {@code neoforge}. */
    public static Optional<String> modOfNamespace(String ns) {
        return Optional.ofNullable(NAMESPACES.get(ns));
    }

    /** Every mod id either table names. */
    public static Set<String> modIds() {
        Set<String> ids = new LinkedHashSet<>(PACKAGES.values());
        ids.addAll(NAMESPACES.values());
        return ids;
    }

    /** The part whose package holds this file ({@code parts/<pkg>/...} -> the part whose init class is in {@code parts.<pkg>}); empty outside parts. */
    public static Optional<Part> partOf(Path javaFile) {
        String path = javaFile.toString().replace('\\', '/');
        int at = path.indexOf("net/ofatech/supernaturalbloodlines/parts/");
        String rest = at >= 0 ? path.substring(at + "net/ofatech/supernaturalbloodlines/parts/".length())
                : path.startsWith("parts/") ? path.substring("parts/".length()) : null;
        if (rest == null || rest.indexOf('/') < 0) {
            return Optional.empty();
        }
        String pkg = PARTS_PACKAGE + rest.substring(0, rest.indexOf('/')) + ".";
        return Arrays.stream(Part.values()).filter(p -> p.initClass().startsWith(pkg) && p.initClass().indexOf('.', pkg.length()) < 0).findFirst();
    }

    /** The source with comments blanked (and string/char literal contents too unless {@code keepStrings}); same length and line breaks as the input. */
    public static String mask(String source, boolean keepStrings) {
        char[] out = source.toCharArray();
        int i = 0;
        int n = out.length;
        while (i < n) {
            char c = source.charAt(i);
            if (c == '"' && source.startsWith("\"\"\"", i)) {
                int end = source.indexOf("\"\"\"", i + 3);
                end = end < 0 ? n : end;
                if (!keepStrings) {
                    blank(out, i + 3, end);
                }
                i = Math.min(n, end + 3);
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && source.charAt(j) != c && source.charAt(j) != '\n') {
                    j += source.charAt(j) == '\\' ? 2 : 1;
                }
                if (!keepStrings) {
                    blank(out, i + 1, Math.min(j, n));
                }
                i = Math.min(n, j + 1);
            } else if (c == '/' && i + 1 < n && source.charAt(i + 1) == '/') {
                int end = source.indexOf('\n', i);
                end = end < 0 ? n : end;
                blank(out, i, end);
                i = end;
            } else if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                int end = source.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                blank(out, i, end);
                i = end;
            } else {
                i++;
            }
        }
        return new String(out);
    }

    private static void blank(char[] out, int from, int to) {
        for (int k = from; k < to && k < out.length; k++) {
            if (out[k] != '\n') {
                out[k] = ' ';
            }
        }
    }

    /** One use of another mod's package in code (an import or a fully-qualified name; comments and strings, i.e. reflection, do not count). */
    public record Ref(String file, int line, String mod) {
        @Override
        public String toString() {
            return file + ":" + line + " " + mod;
        }
    }

    /** Every reference of {@code file} (relative to {@link #ROOT}) to another mod's classes. */
    public static List<Ref> refs(String file) {
        String code = mask(SourceTree.read(ROOT + file), false);
        List<Ref> found = new ArrayList<>();
        Matcher m = FOREIGN.matcher(code);
        while (m.find()) {
            found.add(new Ref(file, lineAt(code, m.start()), modOf(m.group(1)).orElseThrow()));
        }
        return found;
    }

    private static int lineAt(String text, int index) {
        int line = 1;
        for (int i = 0; i < index; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** Every .java under {@link #ROOT}, relative to it. */
    public static List<String> javaFiles() {
        return SourceTree.javaFiles("main").stream().filter(f -> f.startsWith(ROOT)).map(f -> f.substring(ROOT.length())).toList();
    }

    public static boolean exists(String file) {
        return Files.isRegularFile(SourceTree.root().resolve(ROOT + file));
    }

    /**
     * The bodies (comments removed, strings kept) of every method or constructor named {@code method} declared in {@code file}; empty when none is declared.
     * A declaration is the name, its parameter list, an optional {@code throws} clause and a {@code {}.
     */
    public static List<String> methodBodies(String file, String method) {
        String source = SourceTree.read(ROOT + file);
        String code = mask(source, false);
        String text = mask(source, true);
        List<String> bodies = new ArrayList<>();
        Matcher m = Pattern.compile("(?<![\\w.])" + Pattern.quote(method) + "\\s*\\(").matcher(code);
        while (m.find()) {
            int close = matching(code, m.end() - 1);
            if (close < 0) {
                continue;
            }
            Matcher after = Pattern.compile("\\G\\s*(throws\\s+[\\w.,\\s<>]+?)?\\s*\\{").matcher(code);
            after.region(close + 1, code.length());
            if (after.lookingAt()) {
                int open = after.end() - 1;
                int end = matching(code, open);
                bodies.add(text.substring(open, end < 0 ? code.length() : end + 1));
            }
        }
        return bodies;
    }

    /** {@link #methodBodies}, plus {@link #flagInitializers} of the file. */
    public static List<String> memberBodies(String file, String member) {
        List<String> bodies = new ArrayList<>(methodBodies(file, member));
        bodies.addAll(flagInitializers(SourceTree.read(ROOT + file), member));
        return bodies;
    }

    /**
     * The initializer of a {@code static boolean} field named {@code member} declared in the top-level class body (a flag such as
     * {@code VAMPIRISM = ModList.get().isLoaded(..)}): not a local variable, not a field of a nested class, and only when the initializer is exactly one isLoaded call ({@link #isPlainIsLoaded}).
     */
    static List<String> flagInitializers(String source, String member) {
        String code = mask(source, false);
        String text = mask(source, true);
        List<String> out = new ArrayList<>();
        Matcher f = Pattern.compile("\\bstatic\\s+(?:final\\s+)?boolean\\s+" + Pattern.quote(member) + "\\s*=([^;]*);").matcher(code);
        while (f.find()) {
            String init = text.substring(f.start(1), f.end(1));
            if (openBlocks(code, f.start()).size() == 1 && isPlainIsLoaded(init)) {
                out.add(init);
            }
        }
        return out;
    }

    /** Whether {@code expr} is nothing but {@code [net.neoforged.fml.][ModList.get().]isLoaded("<id>")}: no negation, no {@code ||}, no comparison or ternary. */
    public static boolean isPlainIsLoaded(String expr) {
        return expr.replaceAll("\\s+", "").matches("(?:net\\.neoforged\\.fml\\.)?(?:ModList\\.get\\(\\)\\.)?isLoaded\\(\"\\w+\"\\)");
    }

    /** The {@code &#123;} still open at {@code index} of {@code code} (comments and strings masked), outermost first; each block is named by its index. */
    static List<Integer> openBlocks(String code, int index) {
        java.util.Deque<Integer> open = new java.util.ArrayDeque<>();
        for (int i = 0; i < index && i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') {
                open.push(i);
            } else if (c == '}' && !open.isEmpty()) {
                open.pop();
            }
        }
        List<Integer> out = new ArrayList<>(open);
        java.util.Collections.reverse(out);
        return out;
    }

    /** Whether {@code body} names the class {@code simpleName} (a word, not part of a longer name); {@code -1} when not, else the first index. */
    public static int mentionAt(String body, String simpleName) {
        Matcher m = Pattern.compile("(?<![\\w$])" + Pattern.quote(simpleName) + "(?![\\w$])").matcher(body);
        return m.find() ? m.start() : -1;
    }

    /** The index of the bracket that closes the {@code (}, {@code [} or {@code &#123;} at {@code open} in masked code (all three kinds nest), or -1. */
    static int matching(String code, int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(' || c == '{' || c == '[') {
                depth++;
            } else if ((c == ')' || c == '}' || c == ']') && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * What counts as a guard for a mod, in one table for every scan: the plain {@code isLoaded} call and the codebase's own gate helpers, as regular
     * expressions over whitespace-free text. A check for a mod also guards the mods it requires ({@link #REQUIRES}).
     */
    private static final Map<String, List<String>> GATES = Map.of(
            "vampirism", List.of("isLoaded\\(\"vampirism\"\\)", "\\bVampirismGate\\.loaded\\(\\)"),
            "tensura", List.of("isLoaded\\(\"tensura\"\\)", "\\bTensuraGate\\.loaded\\(\\)"),
            "werewolves", List.of("isLoaded\\(\"werewolves\"\\)", "(?<=[\\w)])\\.werewolves\\(\\)"),
            "enchanted", List.of("isLoaded\\(\"enchanted\"\\)", "(?<=[\\w)])\\.enchanted\\(\\)", "\\bRiteLinks\\.hasBook\\(\\)", "\\bRiteLinks\\.available\\(\\)",
                    "\\bTheCureItem\\.usable\\(\\)"),
            "modopedia", List.of("isLoaded\\(\"modopedia\"\\)", "\\bRiteLinks\\.hasBook\\(\\)", "\\bRiteLinks\\.available\\(\\)"));

    /**
     * Mods that cannot load without others (their neoforge.mods.toml), the one place every scan reads it: a check or line for a key also counts for
     * its values. build.gradle's linkedModRequires is the run-classpath copy; it also has GeckoLib under Tensura and Enchanted, which no scan gates.
     */
    public static final Map<String, List<String>> REQUIRES = Map.of("werewolves", List.of("vampirism"), "waystones", List.of("balm"));

    /** The gates of a mod (the table above is the only place that says what a gate is), plus the plain check of each mod that requires it. */
    public static List<String> gatePatterns(String mod) {
        List<String> out = new ArrayList<>(GATES.getOrDefault(mod, List.of("isLoaded\\(\"" + mod + "\"\\)")));
        REQUIRES.forEach((m, needs) -> {
            if (needs.contains(mod)) {
                out.add("isLoaded\\(\"" + m + "\"\\)");
            }
        });
        return out;
    }

    /** Whether a reference that needs {@code mod} is covered by a line or check for {@code have}: the same mod, or one that requires it. */
    public static boolean covers(String have, String mod) {
        return have.equals(mod) || REQUIRES.getOrDefault(have, List.of()).contains(mod);
    }

    /** Whether {@code s} (whitespace removed) is negated just before {@code at}: {@code !gate}, {@code !ModList.get().isLoaded(..)}, {@code !(gate}. */
    private static boolean negated(String s, int at) {
        return Pattern.compile("!\\(*[\\w.()]*$").matcher(s.substring(0, at)).find();
    }

    /** {@link #gateBefore} with every gate of {@code mod} in the table, the plain call and the helpers (the UI and payload scans). */
    public static boolean gateBefore(String body, String mod, int before) {
        return gateBefore(body, gatePatterns(mod), before);
    }

    /** {@link #guardBefore} over the whole body. */
    public static boolean guards(String body, String mod) {
        return guardBefore(body, mod, body.length());
    }

    /**
     * Whether {@code body} checks {@code mod} with an {@code isLoaded} gate of the table (any {@code ModList.get().isLoaded} spelling, spaces ignored) that starts
     * before index {@code before} and is no side of an {@code ||}; a negated gate counts only as the whole condition of an early exit ({@link #earlyExit}).
     */
    public static boolean guardBefore(String body, String mod, int before) {
        return gateBefore(body, gatePatterns(mod).stream().filter(g -> g.startsWith("isLoaded")).toList(), before);
    }

    /** Whether the first non-whitespace character from {@code i} on is part of a word. */
    private static boolean wordAhead(String text, int i) {
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        return i < text.length() && Character.isJavaIdentifierPart(text.charAt(i));
    }

    /**
     * Whether a negated gate is the whole condition of an early exit: {@code if (!gate) return ..;}, or a block with no inner braces whose last statement
     * returns or throws ({@code if (!gate) { helper.succeed(); return; }}). Whitespace-free text.
     */
    private static boolean earlyExit(String head, String s, int end) {
        return head.endsWith("if(!") && Pattern.compile("\\G\\)(?:return|throw|\\{[^{}]*?\\b(?:return|throw)\\b[^{};]*;\\})").matcher(s).region(end, s.length()).lookingAt();
    }

    /**
     * {@link #guardBefore} for any regex over whitespace-free text (a gate helper call such as {@code VampirismGate.loaded()}). A gate inside a block that
     * closes before {@code before} guards nothing after it (an early return in a sibling branch or a lambda).
     */
    public static boolean gateBefore(String body, List<String> patterns, int before) {
        return gateAt(body, patterns, before, false);
    }

    /** {@link #gateBefore} counting only an early exit ({@code if (!gate) return;}): what guards the code after it in the same block. */
    public static boolean exitBefore(String body, List<String> patterns, int before) {
        return gateAt(body, patterns, before, true);
    }

    /** Whether every block open at {@code gate} is still open at {@code before}; at the end of a body its own closing brace does not count. */
    private static boolean inScope(String code, int gate, int before) {
        int end = code.stripTrailing().length();
        int start = code.length() - code.stripLeading().length();
        boolean whole = start < end && code.charAt(start) == '{' && matching(code, start) == end - 1;
        int at = before >= end && whole ? end - 1 : before;
        return openBlocks(code, at).containsAll(openBlocks(code, gate));
    }

    private static boolean gateAt(String body, List<String> patterns, int before, boolean exitsOnly) {
        String code = mask(body, false);
        StringBuilder stripped = new StringBuilder();
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (!Character.isWhitespace(c)) {
                stripped.append(c);
                at.add(i);
            } else if (!stripped.isEmpty() && Character.isJavaIdentifierPart(stripped.charAt(stripped.length() - 1))
                    && wordAhead(body, i)) {
                // one space stays between two words ("return loaded()"), so a pattern's word boundary still holds
                stripped.append(' ');
                at.add(i);
            }
        }
        String s = stripped.toString();
        for (String g : patterns) {
            Matcher m = Pattern.compile(g).matcher(s);
            while (m.find() && at.get(m.start()) < before) {
                if (!inScope(code, at.get(m.start()), before)) {
                    continue;
                }
                String head = s.substring(0, m.start()).replaceAll("[\\w.()]*$", "");
                boolean exit = negated(s, m.start()) && earlyExit(head, s, m.end());
                if (!head.endsWith("||") && !s.startsWith("||", m.end()) && (exit || !exitsOnly && !negated(s, m.start()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Where {@code body} (of a member of {@code file}) first uses one of {@code mod}'s classes: a fully-qualified name, or the simple name of an import of
     * that mod; else the first mention of a nested class of the file that uses it ({@code WornCurios.equip(..)}); the body's length when it does neither (it
     * reaches the mod through another member of the file).
     */
    public static int firstUse(String file, String body, String mod) {
        int first = directUse(file, body, mod);
        if (first < body.length()) {
            return first;
        }
        String code = mask(SourceTree.read(ROOT + file), false);
        Matcher nested = Pattern.compile("\\b(?:class|record|enum|interface)\\s+(\\w+)[^{;]*\\{").matcher(code);
        while (nested.find()) {
            int open = nested.end() - 1;
            int close = matching(code, open);
            String inner = code.substring(open, close < 0 ? code.length() : close + 1);
            int at = mentionAt(body, nested.group(1));
            if (!openBlocks(code, nested.start()).isEmpty() && at >= 0 && directUse(file, inner, mod) < inner.length()) {
                first = Math.min(first, at);
            }
        }
        return first;
    }

    private static int directUse(String file, String body, String mod) {
        int first = body.length();
        Matcher fq = FOREIGN.matcher(mask(body, false));
        while (fq.find()) {
            if (modOf(fq.group(1)).orElseThrow().equals(mod)) {
                first = Math.min(first, fq.start());
                break;
            }
        }
        Matcher imp = Pattern.compile("import\\s+(?:static\\s+)?([\\w.]+)\\s*;").matcher(mask(SourceTree.read(ROOT + file), false));
        while (imp.find()) {
            String name = imp.group(1);
            if (modOf(name).filter(mod::equals).isPresent()) {
                int use = mentionAt(body, name.substring(name.lastIndexOf('.') + 1));
                if (use >= 0) {
                    first = Math.min(first, use);
                }
            }
        }
        return first;
    }

    /** The rows of a known or allow list: blank lines and {@code #} comments skipped, each split on {@code |} into exactly {@code fields} trimmed fields. */
    public static List<String[]> knownRows(String path, int fields) {
        List<String[]> out = new ArrayList<>();
        for (String line : SourceTree.read(path).split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|", fields);
            org.junit.jupiter.api.Assertions.assertEquals(fields, f.length, path + ": expected " + fields + " fields separated by |: " + line);
            for (int i = 0; i < f.length; i++) {
                f[i] = f[i].trim();
            }
            out.add(f);
        }
        return out;
    }

    /** {@link #gates} over the whole body. */
    public static boolean gates(String body, String mod) {
        return gates(body, mod, body.length());
    }

    /** {@link #guardBefore} or {@link #partCheckBefore} before index {@code before}. */
    public static boolean gates(String body, String mod, int before) {
        return guardBefore(body, mod, before) || partCheckBefore(body, mod, before);
    }

    /**
     * Whether {@code body} checks, before index {@code before} and not negated, that a part needing {@code mod} is on ({@code EnabledParts.isEnabled("<configKey>")},
     * {@code ...contains(Part.<NAME>)}): {@code PartLoader} turns a part on only when all its required mods are loaded. A negated check ({@code !EnabledParts...})
     * never counts, not even as an early return.
     */
    public static boolean partCheckBefore(String body, String mod, int before) {
        for (Part p : Part.values()) {
            if (!p.requiredMods().contains(mod)) {
                continue;
            }
            Matcher m = Pattern.compile("isEnabled\\(\\s*\"" + Pattern.quote(p.configKey()) + "\"\\s*\\)|contains\\(\\s*Part\\." + p.name() + "\\s*\\)").matcher(body);
            while (m.find() && m.start() < before) {
                if (!body.substring(0, m.start()).replaceAll("[\\w.()\\s]*$", "").endsWith("!") && inScope(mask(body, false), m.start(), before)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One mixin class of one of our {@code *.mixins.json} configs: the mods its {@code @Mixin} targets, and the mods its config plugin makes sure of. */
    public record Mixin(String config, String file, Set<String> targetMods, Set<String> gatedMods) {
    }

    /** Every mixin listed in {@code src/main/resources/*.mixins.json}. */
    public static List<Mixin> mixins() {
        Path resources = SourceTree.root().resolve("src/main/resources");
        List<Mixin> out = new ArrayList<>();
        try (Stream<Path> configs = Files.list(resources)) {
            for (Path config : configs.filter(p -> p.getFileName().toString().endsWith(".mixins.json")).sorted().toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(config)).getAsJsonObject();
                String pkg = json.get("package").getAsString();
                String plugin = json.has("plugin") ? json.get("plugin").getAsString() : null;
                for (String list : List.of("mixins", "client", "server")) {
                    JsonArray names = json.has(list) ? json.getAsJsonArray(list) : new JsonArray();
                    for (JsonElement name : names) {
                        String file = fileOf(pkg + "." + name.getAsString());
                        out.add(new Mixin(config.getFileName().toString(), file, targetMods(file), gatedMods(plugin, simpleName(name.getAsString()))));
                    }
                }
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out;
    }

    /** The mods a mixin class is applied only with, or empty when {@code file} is not one of our mixins. */
    public static Optional<Set<String>> mixinGate(String file) {
        return MixinCache.ALL.stream().filter(m -> m.file().equals(file)).findFirst().map(Mixin::gatedMods);
    }

    private static final class MixinCache {
        static final List<Mixin> ALL = mixins();
    }

    private static String fileOf(String className) {
        return className.substring("net.ofatech.supernaturalbloodlines.".length()).replace('.', '/') + ".java";
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    /** The mods named by the {@code @Mixin(...)} of a mixin source: class literals resolved through the imports, and {@code targets = "..."} strings. */
    static Set<String> targetMods(String file) {
        String source = SourceTree.read(ROOT + file);
        String code = mask(source, false);
        String text = mask(source, true);
        int at = code.indexOf("@Mixin(");
        if (at < 0) {
            return Set.of();
        }
        int close = matching(code, at + "@Mixin".length());
        String annotation = text.substring(at, close + 1);
        Set<String> mods = new LinkedHashSet<>();
        Matcher strings = Pattern.compile("\"([^\"]+)\"").matcher(annotation);
        while (strings.find()) {
            modOf(strings.group(1)).ifPresent(mods::add);
        }
        Matcher classes = Pattern.compile("([\\w.]+)\\.class\\b").matcher(annotation);
        while (classes.find()) {
            String name = classes.group(1);
            if (!name.contains(".")) {
                Matcher imp = Pattern.compile("import\\s+([\\w.]+\\." + Pattern.quote(name) + ")\\s*;").matcher(code);
                name = imp.find() ? imp.group(1) : name;
            }
            modOf(name).ifPresent(mods::add);
        }
        return mods;
    }

    /** The line of {@code file}'s {@code @Mixin(} annotation (1 when it has none). */
    public static int mixinLine(String file) {
        String code = mask(SourceTree.read(ROOT + file), false);
        int at = code.indexOf("@Mixin(");
        return at < 0 ? 1 : lineAt(code, at);
    }

    /**
     * What a config plugin makes sure of before it applies {@code mixin}: the {@code requiredMods} of the part it passes to {@code super(Part.X)}, every
     * {@code getModFileById("<mod>")} it checks in {@code shouldApplyMixin} or {@code onLoad} (shortcut: a check there counts for every mixin of the config,
     * not only the one it is about; split the plugin if two mixins ever need different mods), and the mod ids on a line that names the mixin (a per-mixin
     * table such as HudMixinPlugin's).
     */
    static Set<String> gatedMods(String plugin, String mixin) {
        if (plugin == null) {
            return Set.of();
        }
        String pluginFile = fileOf(plugin);
        String text = mask(SourceTree.read(ROOT + pluginFile), true);
        Set<String> mods = new LinkedHashSet<>();
        Matcher part = Pattern.compile("super\\(\\s*Part\\.(\\w+)\\s*\\)").matcher(text);
        if (part.find()) {
            mods.addAll(Part.valueOf(part.group(1)).requiredMods());
        }
        for (String hook : List.of("shouldApplyMixin", "onLoad")) {
            for (String body : methodBodies(pluginFile, hook)) {
                Matcher byId = Pattern.compile("getModFileById\\(\\s*\"(\\w+)\"\\s*\\)").matcher(body);
                while (byId.find()) {
                    mods.add(byId.group(1));
                }
            }
        }
        for (String line : text.split("\n")) {
            if (line.contains("\"" + mixin + "\"")) {
                Matcher ids = Pattern.compile("\"(\\w+)\"").matcher(line);
                while (ids.find()) {
                    if (modIds().contains(ids.group(1))) {
                        mods.add(ids.group(1));
                    }
                }
            }
        }
        return mods;
    }
}
