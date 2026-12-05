package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.ManasRace;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;

/** The race registry against the family files: tools/race_forms/seed_families.py reads what {@link #dump} writes. */
@PrefixGameTestTemplate(false)
public final class RaceInventoryGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    /** The namespaces the family files cover. */
    private static final Set<String> COVERED = Set.of("tensura", "mysticism", "ascension", "tensurahorizons", "stextras", "tensura_kumodesu", SupernaturalBloodlines.MODID);

    private RaceInventoryGameTests() {
    }

    private static List<String> registered() {
        List<String> ids = new ArrayList<>();
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            ResourceLocation id = RaceAPI.getRaceRegistry().getId(race);
            if (id != null) {
                ids.add(id.toString());
            }
        }
        ids.sort(String::compareTo);
        return ids;
    }

    /** Writes every registered race id, one per line, to {@code $RACE_INVENTORY_OUT} (default {@code race-inventory.txt} in the run directory). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void dump(GameTestHelper helper) {
        try {
            Files.write(Path.of(System.getenv().getOrDefault("RACE_INVENTORY_OUT", "race-inventory.txt")), registered(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyRegisteredRaceHasAFamily(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        for (String id : registered()) {
            if (COVERED.contains(id.substring(0, id.indexOf(':'))) && FamilyTables.current().resolve(id).isEmpty()) {
                missing.add(id);
            }
        }
        helper.assertTrue(missing.isEmpty(), missing.size() + " registered races have no family: " + missing);
        helper.succeed();
    }
}
