package net.ofatech.supernaturalbloodlines.parts.racemerge.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeData;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceRedirect;

/** R571 and R572: no evolution list offers a merged race, an evolution into one lands on the kept stage, and the evolution fixes (B) are in. */
@PrefixGameTestTemplate(false)
public final class EvolutionRedirectGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private EvolutionRedirectGameTests() {
    }

    private static boolean loaded(String... mods) {
        for (String m : mods) {
            if (!ModList.get().isLoaded(m)) {
                return false;
            }
        }
        return true;
    }

    private static String raceOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("none");
    }

    private static ServerPlayer on(GameTestHelper helper, String id) {
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
        return p;
    }

    private static List<String> next(ServerPlayer p, String raceId) {
        ManasRace race = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(raceId));
        return race.createDefaultInstance().getNextEvolutions(p).stream().map(r -> r.getRegistryName().toString()).toList();
    }

    private static boolean evolveTo(ServerPlayer p, String id) {
        return RaceAPI.getRaceFrom(p).evolveRace(ResourceLocation.parse(id));
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void noEvolutionListOffersAMergedRace(GameTestHelper helper) {
        MergeTable table = RaceMergeData.table();
        ServerPlayer p = TestPlayers.create(helper);
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (ManasRace race : RaceAPI.getRaceRegistry()) {
            String id = race.getRegistryName().toString();
            checked++;
            for (String n : race.createDefaultInstance().getNextEvolutions(p).stream().map(r -> r.getRegistryName().toString()).toList()) {
                if (table.isMerged(n)) {
                    bad.add(id + " offers " + n);
                }
            }
        }
        helper.assertTrue(checked > 50, "only " + checked + " races registered");
        helper.assertTrue(bad.isEmpty(), bad.size() + " lists offer a merged race: " + bad.subList(0, Math.min(6, bad.size())));
        helper.succeed();
    }

    /** The edges B changes: the table's own rows, each on the kept race it names. Tensura alone has the hobgoblin saint row. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theEvolutionFixesAreInTheLists(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        Map<String, List<String>> want = new LinkedHashMap<>();
        want.put("tensura:hobgoblin_saint", List.of("tensura:mystic_oni"));
        helper.assertTrue(next(p, "tensura:hobgoblin_saint").equals(List.of("tensura:mystic_oni")),
                "the hobgoblin saint still reaches " + next(p, "tensura:hobgoblin_saint") + " (the divine oni skips the oni)");
        if (loaded("mysticism")) {
            helper.assertTrue(next(p, "tensura:beastfolk").contains("mysticism:tengu"), "the tengu is not under the beastfolk: " + next(p, "tensura:beastfolk"));
        }
        if (loaded("stextras")) {
            helper.assertTrue(next(p, "stextras:mystic_fox").contains("stextras:ninetail"), "the mystic fox does not reach the ninetail: " + next(p, "stextras:mystic_fox"));
        }
        if (loaded("mysticism", "tensurahorizons")) {
            helper.assertTrue(next(p, "mysticism:black_fang").equals(List.of("mysticism:magic_spirit_wolf")), "black fang: " + next(p, "mysticism:black_fang"));
        }
        if (loaded("tensura_kumodesu")) {
            helper.assertTrue(!next(p, "tensura:ogre").contains("tensura_kumodesu:ogre_shaman"), "the Kumodesu ogre shaman is still offered");
        }
        helper.succeed();
    }

    /** The Phantom line: the Field Officer is where the old Remnant's choice went; Empty -> Revenant -> Divine Inferius stay as its second path. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theFieldOfficerOffersTheGeneralAndTheEmpty(GameTestHelper helper) {
        if (!loaded("mysticism")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(next(p, "mysticism:field_officer").equals(List.of("mysticism:general", "mysticism:empty")), "the Field Officer offers " + next(p, "mysticism:field_officer"));
        helper.assertTrue(next(p, "mysticism:empty").equals(List.of("mysticism:revenant")), "the Empty offers " + next(p, "mysticism:empty"));
        helper.assertTrue(next(p, "mysticism:revenant").equals(List.of("mysticism:divine_inferius")), "the Revenant offers " + next(p, "mysticism:revenant"));
        helper.assertTrue(next(p, "mysticism:phantom").equals(List.of("mysticism:field_officer")), "the Phantom offers " + next(p, "mysticism:phantom"));
        ServerPlayer f = on(helper, "mysticism:field_officer");
        evolveTo(f, "mysticism:empty");
        helper.assertTrue("mysticism:empty".equals(raceOf(f)), "a Field Officer did not become an Empty: " + raceOf(f));
        ServerPlayer q = on(helper, "mysticism:phantom");
        evolveTo(q, "mysticism:remnant");
        helper.assertTrue("mysticism:field_officer".equals(raceOf(q)), "a Phantom evolving into the Remnant gave " + raceOf(q) + ", not the Field Officer");
        ServerPlayer g = on(helper, "mysticism:field_officer");
        evolveTo(g, "mysticism:whole");
        helper.assertTrue("mysticism:general".equals(raceOf(g)), "a Field Officer evolving into the Whole gave " + raceOf(g) + ", not the General");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchOffLeavesTheForgottenLineAlone(GameTestHelper helper) {
        if (!loaded("mysticism")) {
            helper.succeed();
            return;
        }
        RaceMergeConfig.override("race_merge", false);
        try {
            ServerPlayer p = TestPlayers.create(helper);
            helper.assertTrue(next(p, "mysticism:field_officer").equals(List.of("mysticism:general")), "off, the Field Officer offers " + next(p, "mysticism:field_officer"));
            helper.assertTrue(next(p, "mysticism:remnant").equals(List.of("mysticism:empty", "mysticism:whole")), "off, the Remnant offers " + next(p, "mysticism:remnant"));
            ServerPlayer q = on(helper, "mysticism:forgotten");
            helper.assertTrue("mysticism:forgotten".equals(raceOf(q)), "off, a Forgotten was redirected to " + raceOf(q));
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void evolvingIntoAMergedRaceLandsOnTheKeptStage(GameTestHelper helper) {
        Map<String, String[]> rows = new LinkedHashMap<>(); // from, merged target, kept stage, mods
        rows.put("A4", new String[] {"tensura:ghoul", "ascension:kindred_bloodfiend", "tensura:vampire", "ascension"});
        rows.put("A8", new String[] {"mysticism:greater_angel", "ascension:archangel", "mysticism:arch_angel", "ascension", "mysticism"});
        rows.put("A5", new String[] {"tensura:hobgoblin", "tensura_kumodesu:ogre_shaman", "tensura:ogre", "tensura_kumodesu"});
        rows.put("A11", new String[] {"stextras:mystic_fox", "ascension:nine_tail_fox", "stextras:ninetail", "ascension", "stextras"});
        int checked = 0;
        for (Map.Entry<String, String[]> e : rows.entrySet()) {
            String[] r = e.getValue();
            if (!loaded(java.util.Arrays.copyOfRange(r, 3, r.length))) {
                continue;
            }
            checked++;
            ServerPlayer p = on(helper, r[0]);
            evolveTo(p, r[1]);
            helper.assertTrue(r[2].equals(raceOf(p)) || (r[0].equals(r[2]) && r[0].equals(raceOf(p))), e.getKey() + ": evolving " + r[0] + " into " + r[1] + " gave " + raceOf(p) + ", not " + r[2]);
        }
        SupernaturalBloodlines.LOGGER.info("RACEMERGE evolution redirect rows checked {}", checked);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWrongAwakeningTargetBecomesTheRightOne(GameTestHelper helper) {
        if (!loaded("mysticism")) {
            helper.succeed();
            return;
        }
        String[][] rows = {{"mysticism:fire_ant", "mysticism:earth_soul_insect", "mysticism:flame_soul_insect"},
                {"mysticism:drone_beetle", "mysticism:fantasy_soul_insect", "mysticism:lightning_soul_insect"},
                {"mysticism:drone_beetle_insectar", "mysticism:fantasy_soul_insect", "mysticism:lightning_soul_insect"},
                {"mysticism:army_wasp", "mysticism:star_soul_insect", "mysticism:wind_soul_insect"},
                {"mysticism:army_wasp_insectar", "mysticism:star_soul_insect", "mysticism:wind_soul_insect"},
                {"mysticism:scorch_wolf", "mysticism:storm_spirit_wolf", "mysticism:molten_spirit_wolf"},
                {"mysticism:majin_lord", "mysticism:elemental_lord", "mysticism:divine_majin_elemental"}};
        for (String[] r : rows) {
            ServerPlayer p = on(helper, r[0]);
            helper.assertTrue(r[0].equals(raceOf(p)), "setup: " + r[0] + " is " + raceOf(p));
            evolveTo(p, r[1]);
            helper.assertTrue(r[2].equals(raceOf(p)), r[0] + " awakening to " + r[1] + " gave " + raceOf(p) + ", not " + r[2]);
        }
        helper.succeed();
    }

    /** Setting a merged race (the menu closed, an admin or a mod) ends exactly where setting its kept stage does, for every one of the merged ids. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 600)
    public static void settingAMergedRaceEndsWhereSettingTheKeptStageDoes(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (Map.Entry<String, String> e : RaceMergeData.table().merged().entrySet()) {
            ServerPlayer p = TestPlayers.create(helper);
            String got;
            try {
                RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(e.getKey()), false);
                RaceRedirect.flush(p); // the rare redirect that had to be set again outside the event (a test player is not in the tick's player list)
                got = raceOf(p);
            } catch (RuntimeException ex) {
                SupernaturalBloodlines.LOGGER.error("RACEMERGE set of " + e.getKey() + " threw", ex);
                got = "threw " + ex.getMessage();
            }
            checked++;
            // Mysticism swaps its base insect for a random base the moment it is set (audit B7): landing on a base is landing on the kept stage
            boolean insectBase = e.getValue().equals("mysticism:insect")
                    && java.util.Set.of("mysticism:ant", "mysticism:beetle", "mysticism:centipede", "mysticism:mantis", "mysticism:scorpion", "mysticism:wasp").contains(got);
            if (!e.getValue().equals(got) && !insectBase) {
                bad.add(e.getKey() + " -> " + got + " (want " + e.getValue() + ")");
            }
        }
        helper.assertTrue(checked > 0 || RaceMergeData.table().merged().isEmpty(), "no merged race is registered");
        helper.assertTrue(bad.isEmpty(), bad.size() + " of " + checked + " merged races did not land on their kept stage: " + bad.subList(0, Math.min(6, bad.size())));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchOffLeavesTheModsOwnEvolutions(GameTestHelper helper) {
        RaceMergeConfig.override("race_merge", false);
        try {
            ServerPlayer p = TestPlayers.create(helper);
            helper.assertTrue(next(p, "tensura:hobgoblin_saint").equals(List.of("tensura:divine_oni")), "off, the hobgoblin saint reaches " + next(p, "tensura:hobgoblin_saint"));
            if (loaded("ascension")) {
                ServerPlayer q = on(helper, "tensura:ghoul");
                evolveTo(q, "ascension:kindred_bloodfiend");
                helper.assertTrue("ascension:kindred_bloodfiend".equals(raceOf(q)), "off, the Kindred Bloodfiend was redirected to " + raceOf(q));
            }
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
        helper.succeed();
    }
}
