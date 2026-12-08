package net.ofatech.supernaturalbloodlines.parts.racemerge.gametest;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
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
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.racemerge.RaceMergeConfig;

/**
 * R570: the nine start races that are not the first stage of their line are not offered (and a pick of one lands on the first stage), whatever list the menu is
 * asked for; with the switch off the pool is the mods' own again. Great Sage's carousel and Tensura's screen call the same two menu methods (checked in the jars).
 */
@PrefixGameTestTemplate(false)
public final class StartPoolGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    /** removed start race -> {the first stage a pick lands on, the addons that must be loaded besides Tensura}. */
    private static final Map<String, List<String>> EIGHT = new LinkedHashMap<>();

    static {
        EIGHT.put("tensura:ogre", List.of("tensura:goblin"));
        EIGHT.put("ascension:zombie", List.of("tensura:wight", "ascension"));
        EIGHT.put("mysticism:dragonoid", List.of("tensura:lizardman", "mysticism"));
        EIGHT.put("ascension:angel", List.of("mysticism:lesser_angel", "ascension", "mysticism"));
        EIGHT.put("ascension:fledgling_bloodfiend", List.of("tensura:ghoul", "ascension"));
        EIGHT.put("ascension:whisper_djinn", List.of("mysticism:lesser_elemental", "ascension", "mysticism"));
        EIGHT.put("mysticism:attuned_wyrm", List.of("tensurahorizons:lesser_wyvern", "mysticism", "tensurahorizons"));
        EIGHT.put("tensurahorizons:arachnid", List.of("tensura_kumodesu:small_lesser_taratect", "tensurahorizons", "tensura_kumodesu"));
        EIGHT.put("mysticism:forgotten", List.of("mysticism:phantom", "mysticism"));
    }

    private StartPoolGameTests() {
    }

    private static boolean live(String id) {
        List<String> row = EIGHT.get(id);
        return row.subList(1, row.size()).stream().allMatch(mod -> ModList.get().isLoaded(mod));
    }

    private static ManasRace race(String id) {
        return RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
    }

    private static List<String> ids(List<ManasRace> pool) {
        return pool.stream().map(r -> r.getRegistryName().toString()).toList();
    }

    private static ReincarnationMenu menu(ServerPlayer p) {
        return new ReincarnationMenu(1, p.getInventory(), p);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void startPoolExcludesTheRemovedStarts(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ReincarnationMenu menu = menu(p);
        List<String> start = ids(menu.getRacePool());
        List<String> random = ids(menu.getRandomRacePool());
        int checked = 0;
        for (String id : EIGHT.keySet()) {
            if (race(id) == null || !live(id)) {
                continue;
            }
            checked++;
            helper.assertTrue(!start.contains(id), id + " is still in the start pool");
            helper.assertTrue(!random.contains(id), id + " is still in the random pool");
        }
        helper.assertTrue(checked >= 1, "no removed start race is registered: the test proves nothing");
        for (String keep : List.of("tensura:goblin", "tensura:human", "tensura:slime")) {
            helper.assertTrue(start.contains(keep), keep + " left the start pool");
        }
        if (ModList.get().isLoaded("mysticism")) {
            helper.assertTrue(start.contains("mysticism:phantom"), "the Phantom left the start pool: Forgotten's pick lands on it");
        }
        SupernaturalBloodlines.LOGGER.info("RACEMERGE start pool {} races, {} of the nine checked", start.size(), checked);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void pickingARemovedStartLandsOnTheFirstStage(GameTestHelper helper) {
        int checked = 0;
        for (Map.Entry<String, List<String>> e : EIGHT.entrySet()) {
            if (race(e.getKey()) == null || !live(e.getKey())) {
                continue;
            }
            checked++;
            ServerPlayer p = TestPlayers.create(helper);
            p.containerMenu = menu(p);
            try {
                ReincarnationMenu.setRace(p, race(e.getKey()), false, false);
            } finally {
                p.containerMenu = p.inventoryMenu;
            }
            String now = RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("none");
            helper.assertTrue(e.getValue().get(0).equals(now), "a pick of " + e.getKey() + " gave " + now + ", not " + e.getValue().get(0));
        }
        helper.assertTrue(checked >= 1, "no removed start race is registered");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void switchOffGivesTheModsOwnPoolBack(GameTestHelper helper) {
        RaceMergeConfig.override("race_merge", false);
        try {
            ServerPlayer p = TestPlayers.create(helper);
            List<String> start = ids(menu(p).getRacePool());
            helper.assertTrue(start.contains("tensura:ogre"), "the switch is off but the ogre is still not a start race");
            p.containerMenu = menu(p);
            try {
                ReincarnationMenu.setRace(p, race("tensura:ogre"), false, false);
            } finally {
                p.containerMenu = p.inventoryMenu;
            }
            helper.assertTrue("tensura:ogre".equals(RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("none")), "the switch is off but a pick of the ogre was redirected");
        } finally {
            RaceMergeConfig.override("race_merge", null);
        }
        helper.succeed();
    }
}
