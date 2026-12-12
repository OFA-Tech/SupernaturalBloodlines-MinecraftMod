package net.ofatech.supernaturalbloodlines.parts.raceforms.gametest;

import io.github.manasmods.manascore.race.api.RaceAPI;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.HiddenPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;

/** A change of Tensura race clears the gallery's choices (and the hidden and shown pieces) and keeps the Face fit and the saved looks. */
@PrefixGameTestTemplate(false)
public final class RaceChangeResetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RaceChangeResetGameTests() {
    }

    private static void setRace(ServerPlayer p, String id) {
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void changingRaceClearsTheChoices(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        AppearanceService.choose(p, Form.HUMAN, Slot.EYES, new SlotChoice(Optional.of(List.of("wolf_eyes")), -1, 0, 0, 100, false));
        AppearanceService.toggle(p, "tail_fox", true);
        AppearanceService.show(p, "horns_large", true);
        FaceFit fit = FaceFit.AUTO.with(FaceFit.EYE_ROW, 1);
        AppearanceService.setFace(p, fit);
        PresetBook book = PresetBook.EMPTY.with(1, new LookPreset("Kept", Set.of(), Optional.empty(), java.util.Map.of(), Optional.empty()));
        p.setData(AppearanceSaved.PRESETS, book);
        helper.assertTrue(!p.getData(AppearanceSaved.LOOKS).isEmpty(), "the choice was not stored");
        setRace(p, "tensura:dragonewt");
        RaceChangeReset.settle(p);
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).isEmpty(), "the choices stayed after a race change: " + p.getData(AppearanceSaved.LOOKS));
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).equals(HiddenPieces.NONE) && p.getData(AppearanceSaved.SHOWN).equals(HiddenPieces.NONE), "hidden or shown pieces stayed");
        helper.assertTrue(p.getData(AppearanceSaved.FACE_FIT).equals(fit), "the face fit was cleared");
        helper.assertTrue(p.getData(AppearanceSaved.PRESETS).equals(book), "the saved looks were cleared");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSameRaceKeepsTheChoices(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        AppearanceService.choose(p, Form.HUMAN, Slot.EYES, new SlotChoice(Optional.of(List.of("wolf_eyes")), -1, 0, 0, 100, false));
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        helper.assertTrue(!p.getData(AppearanceSaved.LOOKS).isEmpty(), "setting the same race cleared the choices");
        helper.succeed();
    }
}
