package net.ofatech.supernaturalbloodlines.shared.admin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The mod list's Config button opens NeoForge's configuration screen, which lists what the mod container registered. So a config file is reachable when some
 * call registers it, and a part whose mods are absent shows no dead page when that call sits in the part's own init (a part that is off is never initialised).
 */
class ConfigScreenReachTest {
    private static final Pattern REGISTER = Pattern.compile("registerConfig\\(\\s*ModConfig\\.Type\\.\\w+,\\s*([\\w.]+?)\\.(SPEC|COMMON)\\b");

    private static Path sourceRoot() {
        for (Path at = Path.of(System.getProperty("user.dir")).toAbsolutePath(); at != null; at = at.getParent()) {
            if (Files.isDirectory(at.resolve("src/main/java"))) {
                return at.resolve("src/main/java");
            }
        }
        throw new IllegalStateException("no src/main/java above " + System.getProperty("user.dir"));
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> files = Files.walk(sourceRoot())) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    @Test
    void everySpecThatIsBuiltIsRegisteredWithTheContainer() throws IOException {
        List<String> registered = new ArrayList<>();
        for (Path f : javaFiles()) {
            Matcher m = REGISTER.matcher(Files.readString(f));
            while (m.find()) {
                String owner = m.group(1);
                registered.add(owner.substring(owner.lastIndexOf('.') + 1));
            }
        }
        List<String> unreachable = new ArrayList<>();
        for (Path f : javaFiles()) {
            if (Files.readString(f).contains("new ModConfigSpec.Builder()")) {
                String cls = f.getFileName().toString().replace(".java", "");
                if (!registered.contains(cls)) {
                    unreachable.add(cls + " builds a config spec that no registerConfig call registers (no page on the config screen)");
                }
            }
        }
        assertTrue(unreachable.isEmpty(), unreachable.toString());
    }

    @Test
    void aPartsConfigIsRegisteredOnlyFromItsOwnInit() throws IOException {
        List<String> stray = new ArrayList<>();
        for (Path f : javaFiles()) {
            String name = f.getFileName().toString();
            if (Files.readString(f).contains("registerConfig(") && !name.endsWith("Part.java") && !name.equals("SupernaturalBloodlines.java")) {
                stray.add(name + " registers a config outside a part's init, so it would show a page whatever the part needs");
            }
        }
        assertTrue(stray.isEmpty(), stray.toString());
    }

    @Test
    void theModOpensTheConfigurationScreenFromTheModList() throws IOException {
        String main = Files.readString(sourceRoot().resolve("net/ofatech/supernaturalbloodlines/SupernaturalBloodlines.java"));
        assertTrue(main.contains("ConfigScreenClient.register(container)"), "the Config button of the mod list is greyed out without a config screen extension point");
        String client = Files.readString(sourceRoot().resolve("net/ofatech/supernaturalbloodlines/shared/hub/kit/client/ConfigScreenClient.java"));
        assertTrue(client.contains("IConfigScreenFactory.class") && client.contains("ConfigurationScreen::new"), client);
    }
}
