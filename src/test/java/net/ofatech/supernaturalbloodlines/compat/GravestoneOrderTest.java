package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import net.neoforged.bus.api.EventPriority;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ResurrectionRing;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I23 (R727): Gravestone records a death and builds the grave from {@code LivingDeathEvent} and {@code LivingDropsEvent} at LOWEST, and a cancelled death
 * never reaches a listener that does not ask for cancelled events. So a Resurrection Ring (NORMAL) that cancels the death leaves no grave and no stale record, and a
 * death that stays final (FinalDeath puts it back at LOW, then LOWEST) reaches Gravestone, which gets the items. This pins the one number that makes it so: Gravestone
 * stays at LOWEST (read from its jar) and the ring runs before that.
 */
class GravestoneOrderTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";

    @Test
    void theRingRunsBeforeGravestoneAndGravestoneIsStillLowest() throws IOException {
        assertTrue(ResurrectionRing.PRIORITY.ordinal() < EventPriority.LOWEST.ordinal(), "the ring must run before the lowest priority: " + ResurrectionRing.PRIORITY);
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        Path jar;
        try (Stream<Path> files = Files.list(mods)) {
            jar = files.filter(f -> f.getFileName().toString().startsWith("gravestone-neoforge")).findFirst().orElse(null);
        }
        Assumptions.assumeTrue(jar != null, "no Gravestone jar in the pack folder");
        try (ZipFile zip = new ZipFile(jar.toFile()); InputStream in = zip.getInputStream(zip.getEntry("de/maxhenkel/gravestone/corelib/death/DeathEvents.class"))) {
            String pool = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
            assertTrue(pool.contains("LOWEST"), "Gravestone no longer listens at LOWEST");
            for (String higher : new String[] {"HIGHEST", "HIGH", "NORMAL"}) {
                assertFalse(pool.contains(higher), "Gravestone now listens at " + higher + ": check the ring and FinalDeath order again");
            }
        }
    }
}
