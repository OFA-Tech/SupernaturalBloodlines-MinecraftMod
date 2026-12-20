package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.ofatech.supernaturalbloodlines.SourceTree;
import net.ofatech.supernaturalbloodlines.shared.i18n.DataText;
import org.junit.jupiter.api.Test;

/** Every name a data JSON shows (rungs, skills, quests: audit section b) has its {@link DataText} key in en_us, holding the JSON's own English. */
class DataTextKeysTest {
    private static final Path DATA = SourceTree.root().resolve("src/main/resources/data/supernaturalbloodlines/supernatural");

    static JsonObject lang(String code) throws IOException {
        return JsonParser.parseString(Files.readString(SourceTree.root().resolve("src/main/resources/assets/supernaturalbloodlines/lang/" + code + ".json"))).getAsJsonObject();
    }

    /** {@code [key, fallback]} of every shown data name. */
    static List<String[]> shownDataText() throws IOException {
        List<String[]> out = new ArrayList<>();
        for (Path f : files("ladder")) {
            for (JsonElement r : read(f).getAsJsonArray("rungs")) {
                JsonObject o = r.getAsJsonObject();
                out.add(new String[] {DataText.key("rung", o.get("id").getAsString(), "name"), o.get("name").getAsString()});
            }
        }
        for (String kind : List.of("skill", "quest")) {
            for (Path f : files(kind)) {
                JsonObject o = read(f);
                out.add(new String[] {DataText.key(kind, o.get("id").getAsString(), "name"), o.get("name").getAsString()});
            }
        }
        return out;
    }

    private static List<Path> files(String dir) throws IOException {
        try (Stream<Path> s = Files.list(DATA.resolve(dir))) {
            return s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    @Test
    void everyShownDataFieldHasAnEnUsKey() throws IOException {
        JsonObject en = lang("en_us");
        List<String[]> all = shownDataText();
        assertTrue(all.size() > 100, "the walk found too few names: " + all.size());
        List<String> bad = new ArrayList<>();
        for (String[] kv : all) {
            if (!en.has(kv[0]) || !en.get(kv[0]).getAsString().equals(kv[1])) {
                bad.add(kv[0] + " = " + kv[1] + (en.has(kv[0]) ? " (en_us: " + en.get(kv[0]).getAsString() + ")" : " (missing)"));
            }
        }
        assertTrue(bad.isEmpty(), "data names without their en_us line: " + bad);
    }

    @Test
    void fallbackIsUsedWhenKeyMissing() {
        Component c = DataText.of("ladder", "X-Unknown", "name", "Foo");
        TranslatableContents t = assertInstanceOf(TranslatableContents.class, c.getContents());
        assertEquals("supernaturalbloodlines.ladder.x-unknown.name", t.getKey());
        assertEquals("Foo", t.getFallback());
        assertEquals("Foo", c.getString(), "a key nobody defined shows the data pack's own name");
    }
}
