package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/** pt_br holds every en_us key, nothing more, with the same placeholders and § codes (spec guards 1, 3 and 4). */
class PtBrCompletenessTest {
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?([sd%])");
    private static final Pattern CODE = Pattern.compile("§.");
    private static final String SAME = "src/test/resources/i18n/same-as-english-allowlist.txt";

    private static List<String> report(String what, List<String> bad) {
        return bad.isEmpty() ? bad : List.of(bad.size() + " " + what + ":\n" + String.join("\n", bad.subList(0, Math.min(60, bad.size()))));
    }

    @Test
    void everyEnUsKeyIsInPtBr() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        JsonObject pt = DataTextKeysTest.lang("pt_br");
        List<String> missing = en.keySet().stream().filter(k -> !pt.has(k)).toList();
        assertTrue(missing.isEmpty(), report("en_us keys missing from pt_br", missing).toString());
    }

    @Test
    void noExtraPtBrKeys() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        List<String> extra = DataTextKeysTest.lang("pt_br").keySet().stream().filter(k -> !en.has(k)).toList();
        assertTrue(extra.isEmpty(), report("pt_br keys en_us does not have", extra).toString());
    }

    @Test
    void noEmptyValues() throws IOException {
        JsonObject pt = DataTextKeysTest.lang("pt_br");
        JsonObject en = DataTextKeysTest.lang("en_us");
        List<String> empty = pt.keySet().stream().filter(k -> pt.get(k).getAsString().isBlank() && !(en.has(k) && en.get(k).getAsString().isBlank())).toList();
        assertTrue(empty.isEmpty(), report("empty pt_br values", empty).toString());
    }

    @Test
    void sameKeyOrderAsEnUs() throws IOException {
        List<String> en = new ArrayList<>(DataTextKeysTest.lang("en_us").keySet());
        List<String> pt = new ArrayList<>(DataTextKeysTest.lang("pt_br").keySet());
        en.retainAll(Set.copyOf(pt));
        assertEquals(en, pt, "pt_br keys are not in en_us order");
    }

    @Test
    void fileIsUtf8WithoutBom() throws IOException {
        byte[] b = Files.readAllBytes(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/lang/pt_br.json"));
        assertTrue(b.length < 3 || !(b[0] == (byte) 0xEF && b[1] == (byte) 0xBB && b[2] == (byte) 0xBF), "pt_br.json starts with a BOM");
        assertEquals(new String(b, StandardCharsets.UTF_8).length() > 0, true);
    }

    /** The slots a value fills: {@code %s %s} is slots 1 and 2, as is {@code %2$s %1$s}; {@code %%} counts on its own. */
    static Map<String, Integer> slots(String v) {
        Map<String, Integer> out = new TreeMap<>();
        Matcher m = PLACEHOLDER.matcher(v);
        int next = 1;
        while (m.find()) {
            if (m.group(2).equals("%")) {
                out.merge("%%", 1, Integer::sum);
                continue;
            }
            int slot = m.group(1) != null ? Integer.parseInt(m.group(1)) : next++;
            out.merge(slot + "$" + m.group(2), 1, Integer::sum);
        }
        return out;
    }

    static Map<String, Long> codes(String v) {
        Map<String, Long> out = new HashMap<>();
        Matcher m = CODE.matcher(v);
        while (m.find()) {
            out.merge(m.group(), 1L, Long::sum);
        }
        return out;
    }

    @Test
    void placeholdersMatch() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        JsonObject pt = DataTextKeysTest.lang("pt_br");
        List<String> bad = pt.keySet().stream().filter(en::has)
                .filter(k -> !slots(en.get(k).getAsString()).keySet().equals(slots(pt.get(k).getAsString()).keySet())
                        || slots(en.get(k).getAsString()).containsKey("%%") != slots(pt.get(k).getAsString()).containsKey("%%"))
                .map(k -> k + ": " + slots(en.get(k).getAsString()) + " vs " + slots(pt.get(k).getAsString())).toList();
        assertTrue(bad.isEmpty(), report("placeholder mismatches", bad).toString());
    }

    @Test
    void placeholderSlotsAreReadTheSameWay() {
        assertEquals(slots("%s of %s"), slots("%2$s de %1$s"));
        assertEquals(Map.of("1$s", 1, "%%", 1), slots("+%s%% ataque"));
    }

    @Test
    void formattingCodesMatch() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        JsonObject pt = DataTextKeysTest.lang("pt_br");
        List<String> bad = pt.keySet().stream().filter(en::has).filter(k -> !codes(en.get(k).getAsString()).equals(codes(pt.get(k).getAsString())))
                .map(k -> k + ": " + codes(en.get(k).getAsString()) + " vs " + codes(pt.get(k).getAsString())).toList();
        assertTrue(bad.isEmpty(), report("§ code mismatches", bad).toString());
    }

    @Test
    void notIdenticalToEnglishUnlessAllowlisted() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        JsonObject pt = DataTextKeysTest.lang("pt_br");
        Set<String> allowed = SourceTree.read(SAME).lines().filter(l -> !l.isBlank() && !l.startsWith("//")).map(l -> {
            int hash = l.indexOf(" # ");
            assertTrue(hash > 0, "same-as-English line needs '<key or prefix*> # <reason>': " + l);
            return l.substring(0, hash).trim();
        }).collect(Collectors.toSet());
        List<String> bad = pt.keySet().stream().filter(en::has).filter(k -> pt.get(k).getAsString().equals(en.get(k).getAsString()))
                .filter(k -> en.get(k).getAsString().matches(".*[A-Za-z]{2,}.*"))
                .filter(k -> allowed.stream().noneMatch(a -> a.endsWith("*") ? k.startsWith(a.substring(0, a.length() - 1)) : a.equals(k)))
                .map(k -> k + " = " + en.get(k).getAsString()).toList();
        assertTrue(bad.isEmpty(), report("pt_br values still in English (translate, or allow-list with a reason)", bad).toString());
    }
}
