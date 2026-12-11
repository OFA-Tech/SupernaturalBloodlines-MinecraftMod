package net.ofatech.supernaturalbloodlines.shared.appearance.gametest;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.HiddenPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;

/** The gallery's saved choices on the server, in every mod set: stored cleaned, refused when garbage, kept through death, synced, reset and kept in the ten saved looks. */
@PrefixGameTestTemplate(false)
public final class AppearanceGalleryGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AppearanceGalleryGameTests() {
    }

    private static SlotChoice curved() {
        return new SlotChoice(Optional.of(List.of("horns_curved")), 3, 2, -1, 120, false);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void chooseStoresCleanedChoice(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        SlotChoice raw = new SlotChoice(Optional.of(List.of("horns_curved", "tail_fox")), 99, 1000, -1000, 1000, true);
        if (!AppearanceService.piecesOn()) {
            helper.assertTrue(!AppearanceService.choose(p, Form.HUMAN, Slot.HORNS, raw) && p.getData(AppearanceSaved.LOOKS).isEmpty(), "a choice was taken with the race forms part off");
            helper.succeed();
            return;
        }
        helper.assertTrue(AppearanceService.choose(p, Form.HUMAN, Slot.HORNS, new SlotChoice(Optional.of(List.of("horns_curved", "tail_fox")), 99, 0, 0, 100, false)), "the choice was refused");
        SlotChoice stored = p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(Slot.HORNS);
        helper.assertTrue(stored.pieces().equals(Optional.of(List.of("horns_curved"))) && stored.tint() == -1, "the choice was not cleaned: " + stored);
        helper.assertTrue(AppearanceService.choose(p, Form.TRUE, Slot.HORNS, raw), "the wild choice was refused");
        SlotChoice wild = p.getData(AppearanceSaved.LOOKS).of(Form.TRUE).of(Slot.HORNS);
        helper.assertTrue(wild.up() == SlotChoice.MAX_SHIFT && wild.forward() == -SlotChoice.MAX_SHIFT && wild.size() == SlotChoice.MAX_SIZE && wild.tint() == -1,
                "the numbers were not brought in range: " + wild);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void garbageChoiceChangesNothing(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!AppearanceNet.handleChoose(p, new AppearanceNet.Choose("WEREWOLF", "nope", curved())), "garbage names were accepted");
        helper.assertTrue(!AppearanceNet.handleChoose(p, new AppearanceNet.Choose("human", "nope", curved())), "an unknown slot was accepted");
        helper.assertTrue(!AppearanceNet.handleChoose(p, new AppearanceNet.Choose("werewolf", "horns", curved())), "an unknown form was accepted");
        helper.assertTrue(!AppearanceNet.handleReset(p, new AppearanceNet.Reset("WEREWOLF")), "a reset of an unknown form was accepted");
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).equals(LookChoices.EMPTY), "the choices changed: " + p.getData(AppearanceSaved.LOOKS));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void choicesSurviveDeathAndSyncToTrackers(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = TestPlayers.create(helper);
        if (!AppearanceService.piecesOn()) {
            helper.succeed();
            return;
        }
        helper.assertTrue(AppearanceService.choose(p, Form.HUMAN, Slot.HORNS, curved()), "the choice was refused");
        LookChoices now = p.getData(AppearanceSaved.LOOKS);
        CompoundTag nbt = new CompoundTag();
        p.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(loaded.getData(AppearanceSaved.LOOKS).equals(now), "the choices were lost on save and load: " + loaded.getData(AppearanceSaved.LOOKS));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(p, false);
        helper.assertTrue(reborn.getData(AppearanceSaved.LOOKS).equals(now), "a death cleared the choices");
        Field f = AttachmentType.class.getDeclaredField("syncHandler");
        f.setAccessible(true);
        AttachmentSyncHandler<?> sync = (AttachmentSyncHandler<?>) f.get(AppearanceSaved.LOOKS.get());
        ServerPlayer other = TestPlayers.create(helper);
        helper.assertTrue(sync != null && sync.sendToPlayer(p, other) && sync.sendToPlayer(p, p), "trackers are not told the choices");
        var buf = Unpooled.buffer();
        LookChoices.STREAM.encode(buf, now);
        ServerPlayer seen = TestPlayers.create(helper);
        seen.setData(AppearanceSaved.LOOKS, LookChoices.STREAM.decode(buf));
        helper.assertTrue(seen.getData(AppearanceSaved.LOOKS).equals(now) && other.getData(AppearanceSaved.LOOKS).isEmpty(), "the second player's view is not the first's choices");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void resetHumanClearsLegacySets(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        if (!AppearanceService.piecesOn()) {
            helper.assertTrue(!AppearanceService.reset(p, Form.HUMAN), "a reset worked with the race forms part off");
            helper.succeed();
            return;
        }
        p.setData(AppearanceSaved.HIDDEN, new HiddenPieces(Set.of("tail_fox")));
        p.setData(AppearanceSaved.SHOWN, new HiddenPieces(Set.of("horns_large")));
        AppearanceService.choose(p, Form.HUMAN, Slot.HORNS, curved());
        AppearanceService.choose(p, Form.TRUE, Slot.HORNS, curved());
        helper.assertTrue(AppearanceService.reset(p, Form.HUMAN), "the reset was refused");
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().isEmpty() && p.getData(AppearanceSaved.SHOWN).names().isEmpty() && p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN).slots().isEmpty(),
                "the human form is not back to the race default");
        helper.assertTrue(!p.getData(AppearanceSaved.LOOKS).of(Form.TRUE).slots().isEmpty(), "resetting the human form cleared the true form");
        helper.assertTrue(AppearanceService.reset(p, Form.TRUE) && p.getData(AppearanceSaved.LOOKS).isEmpty(), "the true form was not reset");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void presetSavesAndAppliesChoices(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        if (!AppearanceService.piecesOn()) {
            helper.succeed();
            return;
        }
        AppearanceService.choose(p, Form.HUMAN, Slot.HORNS, curved());
        LookChoices chosen = p.getData(AppearanceSaved.LOOKS);
        helper.assertTrue(AppearanceService.save(p, 7, "x") && p.getData(AppearanceSaved.PRESETS).slot(7).looks().equals(chosen), "the preset did not keep the choices");
        AppearanceService.reset(p, Form.HUMAN);
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).isEmpty(), "the reset left choices");
        helper.assertTrue(AppearanceService.apply(p, 7) && p.getData(AppearanceSaved.LOOKS).equals(chosen), "applying the preset did not bring the choices back");
        helper.assertTrue(AppearanceService.save(p, 9, "last") && !AppearanceService.save(p, 10, "x") && !AppearanceService.apply(p, 10), "the ten slots are not 0 to 9");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void oldPresetWithoutLooksApplies(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        LookPreset old = new LookPreset("Old", Set.of("tail_fox"), Optional.empty(), Map.of(), Optional.empty(), FaceFit.AUTO);
        p.setData(AppearanceSaved.PRESETS, PresetBook.EMPTY.with(2, old));
        helper.assertTrue(AppearanceService.apply(p, 2), "an old preset was refused");
        Set<String> expected = AppearanceService.piecesOn() ? Set.of("tail_fox") : Set.of();
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().equals(expected), "the hidden set is " + p.getData(AppearanceSaved.HIDDEN));
        helper.assertTrue(p.getData(AppearanceSaved.LOOKS).isEmpty(), "an old preset set choices");
        helper.succeed();
    }
}
