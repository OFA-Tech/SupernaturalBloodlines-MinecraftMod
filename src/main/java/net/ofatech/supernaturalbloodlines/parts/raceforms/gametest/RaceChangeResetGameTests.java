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

/** An evolution inside the tree keeps the gallery's choices; a jump outside it keeps only what the new tree offers, and always the Face fit and the saved looks. */
@PrefixGameTestTemplate(false)
public final class RaceChangeResetGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RaceChangeResetGameTests() {
    }

    private static void setRace(ServerPlayer p, String id) {
        RaceAPI.getRaceFrom(p).setRace(ResourceLocation.parse(id), false);
    }

    private static SlotChoice wear(String piece) {
        return new SlotChoice(Optional.of(List.of(piece)), -1, 0, 0, 100, false);
    }

    /** Owner rule: Lizardman to Dragonewt to True Dragonewt is an evolution inside one tree, so every choice, hidden and shown piece stays. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void anEvolutionInsideTheTreeKeepsEveryChoice(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        AppearanceService.choose(p, Form.HUMAN, Slot.EYES, wear("wolf_eyes"));
        AppearanceService.choose(p, Form.HUMAN, Slot.WINGS, wear("gabiru_wings_swept"));
        AppearanceService.toggle(p, "tail_fox", true);
        AppearanceService.show(p, "horns_large", true);
        var looks = p.getData(AppearanceSaved.LOOKS);
        var hidden = p.getData(AppearanceSaved.HIDDEN);
        var shown = p.getData(AppearanceSaved.SHOWN);
        helper.assertTrue(!looks.isEmpty() && !hidden.names().isEmpty() && !shown.names().isEmpty(), "setup: the choices were not stored");
        for (String race : List.of("tensura:dragonewt", "tensura:true_dragonewt")) {
            setRace(p, race);
            RaceChangeReset.settle(p);
            helper.assertTrue(p.getData(AppearanceSaved.LOOKS).equals(looks), "the choices changed on evolving to " + race + ": " + p.getData(AppearanceSaved.LOOKS));
            helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).equals(hidden) && p.getData(AppearanceSaved.SHOWN).equals(shown), "hidden or shown pieces changed on evolving to " + race);
        }
        helper.succeed();
    }

    /**
     * Owner 2026-12-18: a client still sending the old Supernatural tile is stored as Natural with the Glow (flare) box, its colours kept; the box and the calm picks
     * survive a jump to a race outside the tree, and unticking it leaves Natural with the same picks.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theOldSupernaturalTileIsStoredAsNaturalWithTheGlowBox(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        var natural = net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL;
        var flare = net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.FLARE;
        AppearanceService.choose(p, Form.HUMAN, Slot.EYES, wear(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.SUPERNATURAL).withTint(SlotChoice.RANK)
                .withSclera(SlotChoice.custom(0xF0A0C0)));
        SlotChoice want = new SlotChoice(Optional.of(List.of(natural, flare)), SlotChoice.RANK, 0, 0, 100, false, SlotChoice.custom(0xF0A0C0));
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES).equals(want), "stored " + p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES));
        setRace(p, "tensura:goblin");
        RaceChangeReset.settle(p);
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES).equals(want), "lost on a race change: " + p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES));
        AppearanceService.choose(p, Form.HUMAN, Slot.EYES, net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.withFlare(want, false, List.of()));
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES).equals(wear(natural).withTint(SlotChoice.RANK).withSclera(SlotChoice.custom(0xF0A0C0))),
                "unticked: " + p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.EYES));
        helper.succeed();
    }

    /** A jump to a race outside the tree starts from the new race but keeps each choice the new tree still offers, and always the Face fit and the saved looks. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aJumpOutsideTheTreeKeepsOnlyWhatTheNewTreeOffers(GameTestHelper helper) {
        if (!EnabledParts.isEnabled("raceForms")) {
            helper.succeed();
            return;
        }
        RaceChangeReset.clear();
        List<String> goblin = net.ofatech.supernaturalbloodlines.parts.raceforms.RaceTreeSync.pieces("tensura:goblin");
        String ears = goblin.stream().filter(n -> net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog.slotOf(n).filter(Slot.EARS::equals).isPresent()).findFirst().orElse(null);
        helper.assertTrue(ears != null && !goblin.contains("gabiru_wings_swept"), "setup: the goblin tree offers " + goblin);
        ServerPlayer p = TestPlayers.create(helper);
        setRace(p, "tensura:lizardman");
        RaceChangeReset.settle(p);
        AppearanceService.choose(p, Form.HUMAN, Slot.EARS, wear(ears));
        AppearanceService.choose(p, Form.HUMAN, Slot.WINGS, wear("gabiru_wings_swept"));
        AppearanceService.choose(p, Form.HUMAN, Slot.HAIR, wear("hair_crimson"));
        AppearanceService.toggle(p, "gabiru_wings", true);
        FaceFit fit = FaceFit.AUTO.with(FaceFit.EYE_ROW, 1);
        AppearanceService.setFace(p, fit);
        PresetBook book = PresetBook.EMPTY.with(1, new LookPreset("Kept", Set.of(), Optional.empty(), java.util.Map.of(), Optional.empty()));
        p.setData(AppearanceSaved.PRESETS, book);
        setRace(p, "tensura:goblin");
        RaceChangeReset.settle(p);
        var human = p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN);
        helper.assertTrue(human.of(Slot.EARS).equals(wear(ears)), "the ears the goblin tree offers were cleared: " + human);
        helper.assertTrue(human.of(Slot.HAIR).equals(wear("hair_crimson")), "the hair colour was cleared: " + human);
        helper.assertTrue(!human.of(Slot.WINGS).pieces().orElse(List.of()).contains("gabiru_wings_swept"), "Gabiru's wings stayed on a goblin: " + human);
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).equals(HiddenPieces.NONE), "a hidden piece the goblin tree does not offer stayed");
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
