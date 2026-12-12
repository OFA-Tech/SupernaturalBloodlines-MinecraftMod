package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;

/** A body of ours is saved, and so seen by everyone, only when the server's own tree for that player reaches it. */
@PrefixGameTestTemplate(false)
public final class WolfBodyGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WolfBodyGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlayerWhoseTreeDoesNotReachARangaBodyCannotSaveIt(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lizardman"), false);
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        helper.assertTrue(!AppearanceService.choose(p, Form.TRUE, Slot.BODY, ShowLooks.choice("wolf_star")), "a Lizardman saved Ranga's wolf");
        helper.assertTrue(SlotOffer.chosenIn(p.getData(AppearanceSaved.LOOKS).of(Form.TRUE), Slot.BODY).isEmpty(), "the refused body was stored: " + p.getData(AppearanceSaved.LOOKS));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSavedLookWithARangaBodyAppliedByALizardmanKeepsNoBody(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:lizardman"), false);
        var looks = LookChoices.EMPTY.with(Form.TRUE, Slot.BODY, ShowLooks.choice("wolf_star")).with(Form.TRUE, Slot.HORNS, ShowLooks.choice("gabiru_horns"));
        var preset = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset("old", java.util.Set.of(), java.util.Optional.empty(), java.util.Map.of(), java.util.Optional.empty(),
                net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO, looks);
        p.setData(AppearanceSaved.PRESETS, p.getData(AppearanceSaved.PRESETS).with(0, preset));
        helper.assertTrue(AppearanceService.apply(p, 0), "the look was not applied");
        var applied = p.getData(AppearanceSaved.LOOKS).of(Form.TRUE);
        helper.assertTrue(SlotOffer.chosenIn(applied, Slot.BODY).isEmpty(), "a body the tree does not reach was applied: " + applied);
        helper.assertTrue(!SlotOffer.chosenIn(applied, Slot.HORNS).isEmpty(), "the rest of the look was dropped with it");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSlimeSavesItsOwnBodyAndTheSyncedLookCarriesIt(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        ServerPlayer p = TestPlayers.create(helper);
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse("tensura:slime"), false);
        p.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
        helper.assertTrue(AppearanceService.choose(p, Form.TRUE, Slot.BODY, ShowLooks.choice("slime_metal")), "a Slime was refused its own body");
        // what an observer is sent is this attachment: it alone says which body to draw
        helper.assertTrue(SlotOffer.chosenIn(p.getData(AppearanceSaved.LOOKS).of(Form.TRUE), Slot.BODY).equals(java.util.List.of("slime_metal")), "the look an observer receives has no body");
        helper.succeed();
    }
}
