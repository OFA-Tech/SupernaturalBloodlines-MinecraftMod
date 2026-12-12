package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;

/** The show defaults (Ogre, Kijin, Oni horns, marks and eyes) reach new players, a Reset and a race change, and nobody else: nobody's current look changes. */
@PrefixGameTestTemplate(false)
public final class ShowLooksGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private ShowLooksGameTests() {
    }

    private static void setRace(ServerPlayer p, String id) {
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
    }

    private static boolean off() {
        return !EnabledParts.isEnabled("raceForms");
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNewPlayerGetsTheirFirstRacesDefaults(GameTestHelper helper) {
        if (off()) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        setRace(p, "tensura:ogre");
        RaceChangeReset.firstLogin(p);
        var true_ = p.getData(AppearanceSaved.LOOKS).of(Form.TRUE);
        helper.assertTrue(SlotOffer.chosenIn(true_, Slot.HORNS).equals(java.util.List.of("ogre_pair")), "no Ogre horns: " + p.getData(AppearanceSaved.LOOKS));
        helper.assertTrue(SlotOffer.chosenIn(true_, Slot.EYES).equals(java.util.List.of("crimson_eyes")), "no Ogre eyes");
        helper.assertTrue(SlotOffer.chosenIn(true_, Slot.MARKS).equals(java.util.List.of("tear_lines")), "no tear lines");
        helper.assertTrue(p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("sblShowLooks"), "the player was not flagged");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anExistingPlayerKeepsTheirLookByteForByte(GameTestHelper helper) {
        if (off()) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:ogre");
        LookChoices mine = LookChoices.EMPTY.with(Form.TRUE, Slot.HORNS, ShowLooks.choice("horns_small"));
        p.setData(AppearanceSaved.LOOKS, mine);
        RaceChangeReset.firstLogin(p);
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).equals(mine), "a player with choices had their look changed");
        helper.assertTrue(!p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("sblShowLooks"), "an existing player was flagged");

        ServerPlayer played = TestPlayers.create(helper);
        setRace(played, "tensura:ogre");
        played.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        played.getStats().setValue(played, Stats.CUSTOM.get(Stats.PLAY_TIME), 1200);
        RaceChangeReset.firstLogin(played);
        helper.assertTrue(played.getData(AppearanceSaved.LOOKS).isEmpty(), "a player who has played got the defaults: " + played.getData(AppearanceSaved.LOOKS));
        helper.assertTrue(!played.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBoolean("sblShowLooks"), "a player who has played was flagged");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void resetWritesTheRacesDefaultsFromTheRaceThePlayerHasNow(GameTestHelper helper) {
        if (off()) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:ogre");
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY.with(Form.TRUE, Slot.HORNS, ShowLooks.choice("horns_small")));
        helper.assertTrue(AppearanceService.reset(p, Form.TRUE), "the reset was refused");
        var after = p.getData(AppearanceSaved.LOOKS).of(Form.TRUE);
        helper.assertTrue(SlotOffer.chosenIn(after, Slot.HORNS).equals(java.util.List.of("ogre_pair")), "the Ogre's horns were not written: " + p.getData(AppearanceSaved.LOOKS));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFlaggedPlayerWhoChangesRaceGetsTheNewRacesDefaults(GameTestHelper helper) {
        if (off()) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        ServerPlayer p = TestPlayers.create(helper);
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        setRace(p, "tensura:ogre");
        RaceChangeReset.firstLogin(p);
        setRace(p, "tensura:kijin");
        RaceChangeReset.settle(p);
        var human = p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN);
        helper.assertTrue(SlotOffer.chosenIn(human, Slot.HORNS).equals(java.util.List.of("oni_pair")), "the Kijin's horns were not written: " + p.getData(AppearanceSaved.LOOKS));
        helper.assertTrue(SlotOffer.chosenIn(p.getData(AppearanceSaved.LOOKS).of(Form.TRUE), Slot.HORNS).isEmpty(), "the Ogre's true form choices stayed");
        helper.succeed();
    }
}
