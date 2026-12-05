package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Plan 20e: a perk or a membership rule asks a scope ("the group has the type and this member fits it"), never {@code type == CLAN} on its own. A source scan
 * of the server side of the groups: it fails by file and line.
 */
class NoRawTypeChecksTest {
    private static final Pattern RAW = Pattern.compile("(==|!=)\\s*GroupType\\.(PACK|CLAN|COVEN|BROTHERHOOD)\\b|GroupType\\.(PACK|CLAN|COVEN|BROTHERHOOD)\\s*(==|!=)");
    /** The files that may compare a type: the type tables themselves, the scopes, the row parsing, the labels and the rank of one type. */
    private static final List<String> ALLOWED = List.of("core/group/", "GroupText.java", "GroupIndex.java", "GroupLead.java", "GroupViews.java", "GroupCommand.java", "ClanScope.java",
            "BrotherhoodScope.java", "CovenScope.java", "PackScope.java", "GroupSwitcher.java", "GroupRelease.java", "PackAbsence.java", "PackCommand.java", "GroupGate.java",
            "client/", "gametest/", "bosses/", "Groups.java");

    private static Path project() {
        Path p = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("build.gradle"))) {
            p = p.getParent();
        }
        return p;
    }

    @Test
    void noPerkOrMembershipRuleComparesATypeOnItsOwn() throws IOException {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(project().resolve("src/main/java"))) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String rel = f.toString().replace('\\', '/');
                if (ALLOWED.stream().anyMatch(rel::contains)) {
                    continue;
                }
                List<String> lines = Files.readAllLines(f);
                for (int i = 0; i < lines.size(); i++) {
                    if (RAW.matcher(lines.get(i)).find()) {
                        found.add(rel + ":" + (i + 1) + ": " + lines.get(i).trim());
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), "a raw group type comparison outside a scope:\n" + String.join("\n", found));
    }
}
