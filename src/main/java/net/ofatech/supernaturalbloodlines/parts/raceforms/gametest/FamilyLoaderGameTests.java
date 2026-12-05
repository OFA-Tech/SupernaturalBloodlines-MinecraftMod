package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;

/** The data reload fills the family table, and a file whose mod is not loaded adds no race. */
@PrefixGameTestTemplate(false)
public final class FamilyLoaderGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String[] ADDONS = {"mysticism", "ascension", "tensurahorizons", "stextras", "tensura_kumodesu"};

    private FamilyLoaderGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loaderReadsTheTensuraFile(GameTestHelper helper) {
        var slime = FamilyTables.current().resolve("tensura:slime");
        helper.assertTrue(slime.isPresent(), "tensura:slime has no family; problems: " + FamilyTables.current().problems());
        helper.assertTrue(slime.get().family().id().equals("slime"), "slime is in " + slime.get().family().id());
        helper.assertTrue(FamilyTables.current().problems().isEmpty(), "the shipped files have problems: " + FamilyTables.current().problems());
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFileForAMissingModAddsNoRace(GameTestHelper helper) {
        for (String mod : ADDONS) {
            boolean loaded = ModList.get().isLoaded(mod);
            boolean hasRows = FamilyTables.current().rowFamilies().keySet().stream().anyMatch(id -> id.startsWith(mod + ":"));
            helper.assertTrue(loaded == hasRows, mod + (loaded ? " is loaded but has no rows" : " is missing but its races were loaded"));
        }
        helper.succeed();
    }
}
