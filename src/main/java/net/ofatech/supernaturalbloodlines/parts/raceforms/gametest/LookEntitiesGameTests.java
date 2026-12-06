package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.Looks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;

/**
 * The looks against the live registries: every creature a look names exists when its mod is loaded, and every race that is registered resolves to a look
 * (or is drawn by another mod, or already looks human). Run in the set with all the mods and in the addon run, where the 454 races are registered.
 */
@PrefixGameTestTemplate(false)
public final class LookEntitiesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private LookEntitiesGameTests() {
    }

    private static Looks looks() {
        try (InputStream in = LookEntitiesGameTests.class.getResourceAsStream("/assets/supernaturalbloodlines/race_forms/looks.json")) {
            return LookAssets.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean present(String namespace) {
        return namespace.equals("minecraft") || ModList.get().isLoaded(namespace);
    }

    private static List<RaceLook> every(Looks looks) {
        List<RaceLook> out = new ArrayList<>();
        looks.families().values().forEach(spec -> {
            out.add(spec.family());
            out.addAll(spec.races().values());
        });
        return out;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyCreatureOfALoadedModExists(GameTestHelper helper) {
        Set<ResourceLocation> missing = new LinkedHashSet<>();
        int checked = 0;
        for (RaceLook look : every(looks())) {
            for (ResourceLocation id : look.creatures()) {
                if (present(id.getNamespace())) {
                    checked++;
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                        missing.add(id);
                    }
                }
            }
        }
        helper.assertTrue(missing.isEmpty(), "looks name entity types that their mod does not register: " + missing);
        helper.assertTrue(checked > 0, "no creature was checked");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyRegisteredRaceResolvesToALook(GameTestHelper helper) {
        Looks looks = looks();
        List<String> bad = new ArrayList<>();
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            ResourceLocation id = RaceAPI.getRaceRegistry().getId(race);
            if (id == null) {
                continue;
            }
            var found = FamilyTables.current().resolve(id.toString());
            if (found.isEmpty() || found.get().family().rendersItself() || found.get().family().unchanged()) {
                continue;
            }
            LookAssets.LookSpec spec = looks.families().get(found.get().family().id());
            if (spec == null) {
                bad.add(id + " (family " + found.get().family().id() + " has no look)");
                continue;
            }
            RaceLook look = spec.of(id.toString());
            if (look.creatures().isEmpty() && look.model().isEmpty() && look.pieces().isEmpty() && !look.plain()) {
                bad.add(id + " (draws nothing)");
            }
        }
        helper.assertTrue(bad.isEmpty(), "races with no look: " + bad);
        helper.succeed();
    }
}
