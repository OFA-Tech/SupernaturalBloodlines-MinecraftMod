package net.ofatech.supernaturalbloodlines.parts.racemerge.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeData;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMigration;
import net.ofatech.supernaturalbloodlines.parts.racemerge.gametest.SetRaceMeasureGameTests.Snapshot;

/** R577: a saved player on a merged race is moved at login to its kept stage and keeps EP, magicule, aura and skills; the union is theirs; with the switch off nothing moves. */
@PrefixGameTestTemplate(false)
public final class MigrationGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    /** merged race, kept stage, the addons the row needs besides Tensura. */
    private static final Map<String, String[]> ROWS = new LinkedHashMap<>();

    static {
        ROWS.put("ascension:kindred_bloodfiend", new String[] {"tensura:vampire", "ascension"});
        ROWS.put("ascension:archangel", new String[] {"mysticism:arch_angel", "ascension", "mysticism"});
        ROWS.put("ascension:trickster_djinn", new String[] {"mysticism:medium_elemental", "ascension", "mysticism"});
        ROWS.put("ascension:kitsune", new String[] {"stextras:mystic_fox", "ascension", "stextras"});
        ROWS.put("mysticism:lesser_pyre_wyrm", new String[] {"tensurahorizons:greater_wyvern", "mysticism", "tensurahorizons"});
        ROWS.put("mysticism:dragonoid", new String[] {"tensura:dragonewt", "mysticism"});
        ROWS.put("tensurahorizons:greater_arachnid", new String[] {"tensura_kumodesu:taratect", "tensurahorizons", "tensura_kumodesu"});
        ROWS.put("mysticism:fire_ant_savant", new String[] {"mysticism:flame_soul_insect", "mysticism"});
        ROWS.put("mysticism:fallen_cherub", new String[] {"mysticism:fallen_lord", "mysticism"});
        ROWS.put("stextras:soul_beast", new String[] {"tensura:spirit_beast", "stextras"});
        ROWS.put("tensura_kumodesu:ogre_king", new String[] {"tensura:wicked_oni", "tensura_kumodesu"});
        ROWS.put("mysticism:forgotten", new String[] {"mysticism:phantom", "mysticism"});
        ROWS.put("mysticism:remnant", new String[] {"mysticism:field_officer", "mysticism"});
        ROWS.put("mysticism:whole", new String[] {"mysticism:general", "mysticism"});
        ROWS.put("mysticism:ascended", new String[] {"mysticism:staff_officer", "mysticism"});
        ROWS.put("mysticism:divine_excelsius", new String[] {"mysticism:mystic_angel", "mysticism"});
    }

    private MigrationGameTests() {
    }

    private static boolean live(String[] row) {
        for (int i = 1; i < row.length; i++) {
            if (!ModList.get().isLoaded(row[i])) {
                return false;
            }
        }
        return true;
    }

    private static String raceOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("none");
    }

    /** A player saved on the merged race: the merge was off when they were last here. */
    private static ServerPlayer saved(GameTestHelper helper, String merged) {
        RaceMergeConfig.override("race_merge", false);
        try {
            return SetRaceMeasureGameTests.heavy(helper, merged);
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void loginMovesAMergedPlayerAndKeepsTheirPower(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (Map.Entry<String, String[]> e : ROWS.entrySet()) {
            if (!live(e.getValue())) {
                continue;
            }
            ServerPlayer p = saved(helper, e.getKey());
            if (!e.getKey().equals(raceOf(p))) {
                bad.add("setup: " + e.getKey() + " is " + raceOf(p));
                continue;
            }
            checked++;
            Snapshot before = Snapshot.of(p);
            boolean moved = RaceMigration.onLogin(p);
            Snapshot after = Snapshot.of(p);
            if (!moved || !e.getValue()[0].equals(raceOf(p))) {
                bad.add(e.getKey() + " is " + raceOf(p) + " after login, not " + e.getValue()[0]);
            }
            String diff = before.diff(after);
            if (!diff.equals(" nothing changed") && !diff.matches(" (?:gained skills .*)")) {
                bad.add(e.getKey() + " -> " + e.getValue()[0] + ":" + diff);
            }
            for (String s : before.skills()) {
                if (SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse(s)).isEmpty()) {
                    bad.add(e.getKey() + " lost " + s);
                }
            }
        }
        SupernaturalBloodlines.LOGGER.info("RACEMERGE migration rows checked {}", checked);
        helper.assertTrue(checked > 0 || ROWS.values().stream().noneMatch(MigrationGameTests::live), "no merged race of the loaded addons is registered");
        helper.assertTrue(bad.isEmpty(), bad.size() + " problems: " + bad.subList(0, Math.min(5, bad.size())));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void loginGrantsTheUnionOfTheKeptStage(GameTestHelper helper) {
        if (!ModList.get().isLoaded("ascension") || !ModList.get().isLoaded("mysticism")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = saved(helper, "ascension:archangel");
        helper.assertTrue(RaceMigration.onLogin(p), "not moved");
        helper.assertTrue(SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse("ascension:angel_wings")).isPresent(), "an Archangel who is now an Arch Angel lost the angel wings");
        helper.succeed();
    }

    /** R576: after the move the player wears the look of the kept race (the race forms part's family of the kept id), whatever the merged race's own row said. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = 400)
    public static void aMovedPlayerWearsTheKeptRacesLook(GameTestHelper helper) {
        if (!net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, String[]> e : ROWS.entrySet()) {
            if (!live(e.getValue())) {
                continue;
            }
            ServerPlayer p = saved(helper, e.getKey());
            RaceMigration.onLogin(p);
            net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(p);
            String family = net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.view(p).family();
            var keptFamily = net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables.current().resolve(e.getValue()[0]);
            // a family that changes nothing (the plain Tensura bodies) keeps no view: the kept race's look is then the player's own
            String expected = keptFamily.map(r -> r.family().unchanged() ? "" : r.family().id()).orElse("none");
            if (!expected.equals(family)) {
                bad.add(e.getKey() + " -> " + e.getValue()[0] + ": family " + family + ", the kept race's is " + keptFamily.map(r -> r.family().id()).orElse("none"));
            }
        }
        helper.assertTrue(bad.isEmpty(), bad.size() + " moved players do not wear the kept race's look: " + bad.subList(0, Math.min(5, bad.size())));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theMessageNamesTheOldAndTheNewRace(GameTestHelper helper) {
        ManasRace from = RaceMergeData.race("tensura:ghoul");
        ManasRace to = RaceMergeData.race("tensura:vampire");
        Component c = RaceMigration.message(from, to);
        helper.assertTrue(c.getContents() instanceof TranslatableContents t && t.getKey().equals("supernaturalbloodlines.race_merge.moved") && t.getArgs().length == 2,
                "the message is not 'moved' with two names: " + c);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffNobodyMoves(GameTestHelper helper) {
        for (Map.Entry<String, String[]> e : ROWS.entrySet()) {
            if (!live(e.getValue())) {
                continue;
            }
            RaceMergeConfig.override("race_merge", false);
            try {
                ServerPlayer p = SetRaceMeasureGameTests.heavy(helper, e.getKey());
                helper.assertTrue(!RaceMigration.onLogin(p) && e.getKey().equals(raceOf(p)), e.getKey() + " moved with the switch off: " + raceOf(p));
            } finally {
                RaceMergeConfig.override("race_merge", null);
            }
            break;
        }
        helper.succeed();
    }

    /** A14: a Remnant becomes a Field Officer with the EP, aura, magicule and skills they had, and holds the Remnant's union. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRemnantBecomesAFieldOfficerWithEverythingTheyHad(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mysticism")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = saved(helper, "mysticism:remnant");
        helper.assertTrue("mysticism:remnant".equals(raceOf(p)), "setup: " + raceOf(p));
        Snapshot before = Snapshot.of(p);
        helper.assertTrue(RaceMigration.onLogin(p), "not moved");
        helper.assertTrue("mysticism:field_officer".equals(raceOf(p)), "a Remnant is " + raceOf(p) + " after login");
        String diff = before.diff(Snapshot.of(p));
        helper.assertTrue(diff.equals(" nothing changed"), "EP, aura, magicule or skills changed:" + diff);
        for (String s : List.of("tensura:magic_sense", "tensura:body_armor", "tensura:poison_resistance", "mysticism:relapse", "tensura:spiritual_attack_resistance")) {
            helper.assertTrue(SkillAPI.getSkillsFrom(p).getSkill(ResourceLocation.parse(s)).isPresent(), "a Field Officer who was a Remnant lacks " + s);
        }
        helper.succeed();
    }

    /** The Empty line is the Phantom line's second path: nobody on it moves. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void anEmptyRevenantOrDivineInferiusStays(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mysticism")) {
            helper.succeed();
            return;
        }
        for (String id : List.of("mysticism:empty", "mysticism:revenant", "mysticism:divine_inferius")) {
            ServerPlayer p = SetRaceMeasureGameTests.heavy(helper, id);
            Snapshot before = Snapshot.of(p);
            helper.assertTrue(!RaceMigration.onLogin(p) && id.equals(raceOf(p)), id + " was moved to " + raceOf(p));
            helper.assertTrue(before.diff(Snapshot.of(p)).equals(" nothing changed"), id + " changed at login:" + before.diff(Snapshot.of(p)));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void withTheSwitchOffARemnantStaysARemnant(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mysticism")) {
            helper.succeed();
            return;
        }
        RaceMergeConfig.override("race_merge", false);
        try {
            ServerPlayer p = SetRaceMeasureGameTests.heavy(helper, "mysticism:remnant");
            helper.assertTrue(!RaceMigration.onLogin(p) && "mysticism:remnant".equals(raceOf(p)), "a Remnant moved with the switch off: " + raceOf(p));
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerOnAKeptStageIsLeftAlone(GameTestHelper helper) {
        ServerPlayer p = SetRaceMeasureGameTests.heavy(helper, "tensura:ghoul");
        helper.assertTrue(!RaceMigration.onLogin(p) && "tensura:ghoul".equals(raceOf(p)), "a Ghoul was moved");
        helper.succeed();
    }
}
