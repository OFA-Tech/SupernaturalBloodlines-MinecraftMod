package net.ofatech.supernaturalbloodlines.parts.supernatural.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.player.ITensuraPlayer;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution;
import net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolutionBridge;

/** The hub TEN tab's row is Tensura's own progress toward the evolution the player tracks, read the way Tensura reads it. Registered only with Tensura. */
@PrefixGameTestTemplate(false)
public final class TensuraEvolutionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TensuraEvolutionGameTests() {}

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLizardmansRowsAreItsNextEvolutionsWithTheirOwnRequirementsAndTensurasProgress(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lizardman"), false);
        ManasRaceInstance instance = RaceAPI.getRaceFrom(p).getRace().orElseThrow();
        List<ManasRace> next = instance.getNextEvolutions(p);
        helper.assertTrue(!next.isEmpty(), "Tensura gives a Lizardman no next evolution");
        ITensuraPlayer data = TensuraStorages.getPlayerDataFrom(p);
        data.setTrackedEvolution(null);
        List<TensuraEvolution> none = TensuraEvolutionBridge.of(p);
        helper.assertTrue(none.size() == 1 && none.get(0).isUntracked(), "nothing tracked is not one untracked row: " + none);
        for (int i = 0; i < next.size(); i++) {
            ManasRace target = next.get(i);
            data.setTrackedEvolution(target);
            List<TensuraEvolution> rows = TensuraEvolutionBridge.of(p);
            helper.assertTrue(rows.size() == 1, "tracking " + target.getName().getString() + " lists " + rows.size() + " rows: " + rows);
            TensuraEvolution row = rows.get(0);
            helper.assertTrue(row.targetName().getString().equals(target.getName().getString()), "row " + i + " is not " + target.getName().getString() + ": " + row.targetName());
            helper.assertTrue(row.readable() && !row.requirements().isEmpty(), "row " + i + " is not read: " + row);
            row.requirements().forEach(l -> helper.assertTrue(l.readable() && l.progress() <= 1f && !l.text().getString().isBlank(), "a requirement line is not read: " + l));
            // the same number Tensura's own menu shows: getEvolutionProgress is a percent
            float tensura = instance.getEvolutionProgress(p, target) / 100f;
            helper.assertTrue(Math.abs(row.progress() - tensura) < 1e-4f, "row " + i + " says " + row.progress() + ", Tensura " + tensura);
            int reqs = ((io.github.manasmods.tensura.race.TensuraRace) target).getEvolutionRequirements(instance, p).size();
            helper.assertTrue(row.requirements().size() == reqs, "row " + i + " lists " + row.requirements().size() + " requirements, the target has " + reqs);
        }
        data.setTrackedEvolution(null);
        helper.succeed();
    }
}
