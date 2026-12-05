package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.RaceMapSync;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.RaceSettled;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.RaceMapperConfig;

/**
 * A Tensura race pick gives its kind a tick later (R347 to R351). A pick is a race set while the player's reincarnation menu is open; the same race
 * set with the menu closed (an admin, another mod, our own writes) gives nothing.
 */
@PrefixGameTestTemplate(false)
public final class RaceMapperGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String WEREWOLF_FACTION = "werewolves:werewolf";

    private RaceMapperGameTests() {}

    private static void note(String proof, String text) {
        SupernaturalBloodlines.LOGGER.info("PLAN23 {} {}", proof, text);
    }

    private static boolean runnable(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("species") || !EnabledParts.isEnabled("speciesTensura")) {
            note("T14", "SKIPPED: needs species and species_tensura");
            helper.succeed();
            return false;
        }
        return true;
    }

    private static boolean setRace(ServerPlayer p, String id) {
        return RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
    }

    private static String race(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("none");
    }

    /** A player's own pick: the race set while the reincarnation menu is open. */
    private static void pick(ServerPlayer p, String id) {
        p.containerMenu = new ReincarnationMenu(1, p.getInventory(), p);
        try {
            ReincarnationMenu.setRace(p, RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id)), false, false);
        } finally {
            p.containerMenu = p.inventoryMenu;
        }
    }

    private static final java.util.List<ServerPlayer> MADE = new java.util.ArrayList<>();

    /** A test player is not in the player list, so the server tick does not find them: settle the queued mappings by hand. */
    private static void settleAll() {
        MADE.forEach(RaceSettled::settle);
    }

    private static ServerPlayer human(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        MADE.add(p);
        setRace(p, "tensura:human");
        return p;
    }

    private static IFactionPlayerHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p);
    }

    private static String factionId(ServerPlayer p) {
        var f = handler(p).getCurrentFaction();
        return f == null ? "null" : f.getID().toString();
    }

    /** The wolf race this setup can use: a real Mysticism wolf when the addon is loaded, else the Beastfolk. */
    private static String wolfRace() {
        return ModList.get().isLoaded("mysticism") ? "mysticism:direwolf" : "tensura:beastfolk";
    }

    private static boolean werewolves(GameTestHelper helper) {
        if (!ModList.get().isLoaded("werewolves")) {
            note("T14", "SKIPPED: Werewolves not loaded");
            helper.succeed();
            return false;
        }
        return true;
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGhoulPickMakesAGhoulInTransition(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        pick(p, "tensura:ghoul");
        helper.assertTrue(handler(p).getCurrentFaction() == null, "the faction was set in the event, not a tick later");
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(BloodlineAccess.get(p).ghoul(), "no Ghoul flag after the pick");
            helper.assertTrue(handler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION && handler(p).getCurrentLevel() == 1,
                    "not a level 1 vampire: " + factionId(p) + " " + handler(p).getCurrentLevel());
            helper.assertTrue("tensura:ghoul".equals(race(p)), "the race moved: " + race(p));
            helper.assertTrue(BloodlineAccess.get(p).sire() == null && !BloodlineAccess.get(p).inTurning(), "a pick gives no sire and no turning clock");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGhoulPickByAHunterDoesNothing(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        helper.assertTrue(handler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1), "setup: the hunter could not join");
        pick(p, "tensura:ghoul");
        settleAll();
        helper.runAfterDelay(3, () -> {
            // the Ghoul is an undead race, so the existing rule (R103) takes the hunter out of the hunters; the mapping adds no kind on top of that
            helper.assertTrue(handler(p).getCurrentFaction() != VReference.VAMPIRE_FACTION && !BloodlineAccess.get(p).ghoul(),
                    "a hunter was given a kind by a Ghoul pick: " + factionId(p) + " ghoul=" + BloodlineAccess.get(p).ghoul());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWolfPickMakesAnOmegaBornAndNothingElse(GameTestHelper helper) {
        if (!runnable(helper) || !werewolves(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        pick(p, wolfRace());
        settleAll();
        helper.runAfterDelay(3, () -> {
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(WEREWOLF_FACTION.equals(factionId(p)), "not a werewolf: " + factionId(p));
            helper.assertTrue(s.wolf().lineage() == Lineage.BORN && s.wolf().rank() == Rank.OMEGA, "not an Omega, born: " + s.wolf().lineage() + " " + s.wolf().rank());
            helper.assertTrue(s.wolf().packAlpha() == null, "a pick gave a pack");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyBeastfolkRaceMakesAnOmega(GameTestHelper helper) {
        if (!runnable(helper) || !werewolves(helper)) {
            return;
        }
        List<String> failed = new ArrayList<>();
        List<ServerPlayer> players = new ArrayList<>();
        List<String> ids = List.of("tensura:beastfolk", "tensura:beast_lord", "tensura:spirit_beast", "tensura:divine_beast");
        for (String id : ids) {
            ServerPlayer p = human(helper);
            players.add(p);
            pick(p, id);
        }
        settleAll();
        helper.runAfterDelay(3, () -> {
            for (int i = 0; i < ids.size(); i++) {
                ServerPlayer p = players.get(i);
                BloodlineState s = BloodlineAccess.get(p);
                // the spiritual races are bloodless: the existing rule keeps them from the werewolves, so a pick of one is refused and grants nothing
                boolean bloodless = ids.get(i).equals("tensura:spirit_beast") || ids.get(i).equals("tensura:divine_beast");
                boolean mapped = WEREWOLF_FACTION.equals(factionId(p)) && s.wolf().rank() == Rank.OMEGA;
                if (mapped == bloodless) {
                    failed.add(ids.get(i) + " -> " + factionId(p) + " " + s.wolf().rank());
                }
            }
            helper.assertTrue(failed.isEmpty(), "beastfolk picks not mapped: " + failed);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWitchCanPickAWolf(GameTestHelper helper) {
        if (!runnable(helper) || !werewolves(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        pick(p, wolfRace());
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(WEREWOLF_FACTION.equals(factionId(p)), "a witch's wolf pick gave: " + factionId(p));
            helper.assertTrue(BloodlineAccess.get(p).species() == Species.WITCH, "the witch lost her species");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterWhoPicksAWolfRaceKeepsTheHunters(GameTestHelper helper) {
        if (!runnable(helper) || !werewolves(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        helper.assertTrue(handler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1), "setup: the hunter could not join");
        pick(p, wolfRace());
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(handler(p).getCurrentFaction() == VReference.HUNTER_FACTION, "a hunter was turned: " + factionId(p));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aVampireWhoPicksAWolfRaceKeepsTheVampires(GameTestHelper helper) {
        if (!runnable(helper) || !werewolves(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        helper.assertTrue(handler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 3), "setup: the vampire could not join");
        pick(p, wolfRace());
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(handler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION && handler(p).getCurrentLevel() == 3,
                    "a vampire was changed: " + factionId(p) + " " + handler(p).getCurrentLevel());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRefusedPickMapsNothing(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        RaceEvents.SetRaceEvent veto = (oldR, entity, newR, flag, changeable, message) ->
                entity == p ? EventResult.interruptFalse() : EventResult.pass();
        RaceEvents.SET_RACE.register(veto);
        try {
            pick(p, "tensura:ghoul");
        } finally {
            RaceEvents.SET_RACE.unregister(veto);
        }
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue("tensura:human".equals(race(p)), "setup: the pick was not refused: " + race(p));
            helper.assertTrue(!BloodlineAccess.get(p).ghoul() && handler(p).getCurrentFaction() == null,
                    "a refused pick still gave its kind: ghoul=" + BloodlineAccess.get(p).ghoul() + " " + factionId(p));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRaceSetWithTheMenuClosedMapsNothing(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        setRace(p, "tensura:ghoul");
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!BloodlineAccess.get(p).ghoul() && handler(p).getCurrentFaction() == null,
                    "an admin race edit was mapped: " + factionId(p));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSwitchesTurnEachKindOff(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer off = human(helper);
        ServerPlayer master = human(helper);
        RaceMapperConfig.override("race_map_ghoul", false);
        try {
            pick(off, "tensura:ghoul");
            settleAll();
        } finally {
            RaceMapperConfig.override("race_map_ghoul", null);
        }
        RaceMapperConfig.override("race_map_enabled", false);
        try {
            pick(master, "tensura:ghoul");
            settleAll();
        } finally {
            RaceMapperConfig.override("race_map_enabled", null);
        }
        helper.assertTrue(!BloodlineAccess.get(off).ghoul(), "the Ghoul switch off still mapped");
        helper.assertTrue(!BloodlineAccess.get(master).ghoul(), "the master switch off still mapped");
        helper.succeed();
    }
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLoginPassMapsOnceAndACureAfterItIsNeverUndone(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        setRace(p, "tensura:ghoul");
        helper.assertTrue(!BloodlineAccess.get(p).ghoul(), "setup: a race edit already mapped");
        RaceMapSync.loginPass(p, "tensura:ghoul");
        helper.assertTrue(BloodlineAccess.get(p).ghoul(), "the login pass did not map a Ghoul race");
        handler(p).leaveFaction(true);
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ghoul(false).build());
        RaceMapSync.loginPass(p, "tensura:ghoul");
        helper.assertTrue(!BloodlineAccess.get(p).ghoul() && handler(p).getCurrentFaction() == null, "a cure was undone at the next login");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theLoginSwitchOffMapsNothingAndAnOpSyncStillWorks(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        setRace(p, "tensura:ghoul");
        RaceMapperConfig.override("race_map_login", false);
        try {
            RaceMapSync.loginPass(p, "tensura:ghoul");
        } finally {
            RaceMapperConfig.override("race_map_login", null);
        }
        helper.assertTrue(!BloodlineAccess.get(p).ghoul(), "the login switch off still mapped");
        helper.assertTrue(RaceMapSync.sync(p) && BloodlineAccess.get(p).ghoul(), "an OP sync did not map");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGhoulCanEvolveToTheVampire(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        pick(p, "tensura:ghoul");
        settleAll();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(BloodlineAccess.get(p).ghoul(), "setup: not a Ghoul");
            boolean evolved = RaceAPI.getRaceFrom(p).evolveRace(ResourceLocation.parse("tensura:vampire"));
            helper.assertTrue(evolved, "the Ghoul evolution was refused");
            settleAll();
        helper.runAfterDelay(3, () -> {
                helper.assertTrue(!BloodlineAccess.get(p).ghoul(), "the Ghoul flag stayed after the evolution");
                helper.assertTrue(handler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION && handler(p).getCurrentLevel() == 1,
                        "the faction moved: " + factionId(p) + " " + handler(p).getCurrentLevel());
                helper.assertTrue("tensura:vampire".equals(race(p)), "the race is " + race(p));
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aGhoulCannotEvolveToAnythingElse(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        ServerPlayer p = human(helper);
        pick(p, "tensura:ghoul");
        settleAll();
        helper.runAfterDelay(3, () -> {
            boolean evolved = RaceAPI.getRaceFrom(p).evolveRace(ResourceLocation.parse("tensura:elf"));
            helper.assertTrue(!evolved && BloodlineAccess.get(p).ghoul() && "tensura:ghoul".equals(race(p)),
                    "a Ghoul took another evolution: " + race(p));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void bloodfiendPicksGetTheirFloorAndNeverLowerALevel(GameTestHelper helper) {
        if (!runnable(helper)) {
            return;
        }
        if (!ModList.get().isLoaded("ascension")) {
            note("T14", "SKIPPED: Ascension not loaded (run with -PaddonJars)");
            helper.succeed();
            return;
        }
        List<String> ids = List.of("ascension:fledgling_bloodfiend", "ascension:kindred_bloodfiend", "ascension:blood_noble",
                "ascension:elder_bloodfiend", "ascension:progenitor_bloodfiend");
        List<ServerPlayer> players = new ArrayList<>();
        for (String id : ids) {
            ServerPlayer p = human(helper);
            players.add(p);
            pick(p, id);
        }
        ServerPlayer tenth = human(helper);
        helper.assertTrue(handler(tenth).setFactionAndLevel(VReference.VAMPIRE_FACTION, 10), "setup: level 10");
        pick(tenth, "ascension:fledgling_bloodfiend");
        settleAll();
        helper.runAfterDelay(3, () -> {
            int max = VReference.VAMPIRE_FACTION.getHighestReachableLevel();
            int[] want = {1, 4, 7, 10, max};
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < ids.size(); i++) {
                int got = handler(players.get(i)).getCurrentLevel();
                if (handler(players.get(i)).getCurrentFaction() != VReference.VAMPIRE_FACTION || got != Math.min(want[i], max)) {
                    wrong.add(ids.get(i) + "=" + got);
                }
            }
            helper.assertTrue(wrong.isEmpty(), "floors: " + wrong);
            helper.assertTrue(handler(tenth).getCurrentLevel() == 10, "a level 10 vampire was lowered: " + handler(tenth).getCurrentLevel());
            helper.succeed();
        });
    }
}
