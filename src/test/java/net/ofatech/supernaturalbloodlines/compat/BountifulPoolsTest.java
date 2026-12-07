package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I22 (R726, lead's pick: no bounty content of ours): Bountiful's kill objectives are explicit entity ids in hand-written pools, never a tag or "any mob",
 * so no bounty can ask for one of our bosses or NPC Originals. This reads the pack's Bountiful jar (zip entries only) and fails if a pool ever names a tag or one of
 * our entities as an entity objective.
 */
class BountifulPoolsTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final Pattern ENTITY_OBJECTIVE = Pattern.compile("\"type\"\\s*:\\s*\"entity\"\\s*,\\s*(?:\"[a-zA-Z]+\"\\s*:\\s*[^,{}]+,\\s*)*\"content\"\\s*:\\s*\"([^\"]+)\"");

    @Test
    void noBountyObjectiveCanNameATagOrOneOfOurCreatures() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        Path jar;
        try (Stream<Path> files = Files.list(mods)) {
            jar = files.filter(f -> f.getFileName().toString().startsWith("bountiful-neoforge")).findFirst().orElse(null);
        }
        Assumptions.assumeTrue(jar != null, "no Bountiful jar in the pack folder");
        List<String> seen = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                if (e.getName().startsWith("data/") && e.getName().contains("/bounty_pools/") && e.getName().endsWith(".json")) {
                    try (InputStream in = zip.getInputStream(e)) {
                        Matcher m = ENTITY_OBJECTIVE.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                        while (m.find()) {
                            seen.add(m.group(1));
                        }
                    }
                }
            }
        }
        assertTrue(seen.contains("minecraft:zombie"), "the reader found no entity objective at all: " + seen);
        assertTrue(seen.stream().noneMatch(id -> id.startsWith("#") || id.startsWith("supernaturalbloodlines:")), "an entity objective: " + seen);
    }
}
