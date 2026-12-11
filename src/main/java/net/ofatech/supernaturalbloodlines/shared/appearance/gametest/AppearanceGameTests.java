package net.ofatech.supernaturalbloodlines.shared.appearance.gametest;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.HiddenPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;

/** The Appearance Studio on the server, in every mod set: what is saved and synced, the toggles, the presets, and that a section without its mod or part is absent. */
@PrefixGameTestTemplate(false)
public final class AppearanceGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private AppearanceGameTests() {
    }

    private static Object syncHandler(AttachmentType<?> type) throws ReflectiveOperationException {
        Field f = AttachmentType.class.getDeclaredField("syncHandler");
        f.setAccessible(true);
        return f.get(type);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void savedDataIsRegisteredWithEveryPartOff(GameTestHelper helper) {
        for (String name : new String[] {"appearance_hidden", "appearance_presets", "appearance_face_fit"}) {
            helper.assertTrue(NeoForgeRegistries.ATTACHMENT_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath(NS, name)), name + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void hiddenPiecesAndPresetsSurviveASaveLoadAndADeath(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        LookPreset look = new LookPreset("Night", Set.of("tail_fox"), Optional.empty(), java.util.Map.of(), Optional.empty());
        saved.setData(AppearanceSaved.HIDDEN, new HiddenPieces(Set.of("tail_fox", "beast_ears")));
        saved.setData(AppearanceSaved.PRESETS, PresetBook.EMPTY.with(2, look));
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(loaded.getData(AppearanceSaved.HIDDEN).names().equals(Set.of("tail_fox", "beast_ears")), "the hidden set was lost: " + loaded.getData(AppearanceSaved.HIDDEN));
        helper.assertTrue(loaded.getData(AppearanceSaved.PRESETS).slot(2).equals(look), "the preset was lost: " + loaded.getData(AppearanceSaved.PRESETS));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(saved, false);
        helper.assertTrue(reborn.getData(AppearanceSaved.HIDDEN).names().size() == 2 && reborn.getData(AppearanceSaved.PRESETS).slot(2).equals(look), "a death cleared the look");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theHiddenSetIsSyncedToEveryoneAndThePresetsToTheOwnerOnly(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer owner = TestPlayers.create(helper);
        ServerPlayer other = TestPlayers.create(helper);
        AttachmentSyncHandler<?> hidden = (AttachmentSyncHandler<?>) syncHandler(AppearanceSaved.HIDDEN.get());
        AttachmentSyncHandler<?> presets = (AttachmentSyncHandler<?>) syncHandler(AppearanceSaved.PRESETS.get());
        helper.assertTrue(hidden != null && presets != null, "a saved look is not synced");
        helper.assertTrue(hidden.sendToPlayer(owner, other) && hidden.sendToPlayer(owner, owner), "trackers are not told what is hidden");
        helper.assertTrue(presets.sendToPlayer(owner, owner) && !presets.sendToPlayer(owner, other), "the presets are sent to someone but their owner");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void shownPiecesAreSanitizedAndSurviveADeath(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        if (!AppearanceService.piecesOn()) {
            helper.assertTrue(!AppearanceService.show(p, "horns_oni", true), "a show worked with the race forms part off");
            helper.succeed();
            return;
        }
        helper.assertTrue(!AppearanceService.show(p, "not_a_piece", true) && p.getData(AppearanceSaved.SHOWN).names().isEmpty(), "an unknown piece was shown");
        String piece = net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.ALL.get(0);
        helper.assertTrue(AppearanceService.show(p, piece, true) && p.getData(AppearanceSaved.SHOWN).names().equals(Set.of(piece)), "showing a piece did not work");
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(p, false);
        helper.assertTrue(reborn.getData(AppearanceSaved.SHOWN).names().equals(Set.of(piece)), "a death cleared the shown pieces");
        helper.assertTrue(AppearanceService.show(p, piece, false) && p.getData(AppearanceSaved.SHOWN).names().isEmpty(), "stopping a piece did not work");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aToggleStaysAndASecondPlayersViewReadsIt(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        if (!AppearanceService.piecesOn()) {
            helper.assertTrue(!AppearanceService.toggle(p, "tail_fox", true) && p.getData(AppearanceSaved.HIDDEN).names().isEmpty(), "a toggle worked with the race forms part off");
            helper.succeed();
            return;
        }
        helper.assertTrue(AppearanceService.toggle(p, "tail_fox", true) && AppearanceService.toggle(p, "beast_ears", true), "a toggle was refused");
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().equals(Set.of("tail_fox", "beast_ears")), "the set is " + p.getData(AppearanceSaved.HIDDEN));
        // what a tracker's client reads is what the stream codec carries
        var buf = Unpooled.buffer();
        HiddenPieces.STREAM.encode(buf, p.getData(AppearanceSaved.HIDDEN));
        ServerPlayer watcher = TestPlayers.create(helper);
        ServerPlayer seen = TestPlayers.create(helper);
        seen.setData(AppearanceSaved.HIDDEN, HiddenPieces.STREAM.decode(buf));
        helper.assertTrue(seen.getData(AppearanceSaved.HIDDEN).names().equals(Set.of("tail_fox", "beast_ears")) && watcher.getData(AppearanceSaved.HIDDEN).names().isEmpty(),
                "the second player's view is not the first's hidden set");
        helper.assertTrue(AppearanceService.toggle(p, "tail_fox", false) && p.getData(AppearanceSaved.HIDDEN).names().equals(Set.of("beast_ears")), "showing a piece did not work");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theFaceFitIsSavedSyncedToTrackersAndKeptInAPreset(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = TestPlayers.create(helper);
        FaceFit fit = new FaceFit(1, -1, 2, 3, -3, 1, -2, 2);
        if (!AppearanceService.piecesOn()) {
            helper.assertTrue(!AppearanceService.setFace(p, fit) && p.getData(AppearanceSaved.FACE_FIT).isAuto(), "a face fit was taken with the race forms part off");
            helper.succeed();
            return;
        }
        helper.assertTrue(AppearanceService.setFace(p, fit) && p.getData(AppearanceSaved.FACE_FIT).equals(fit), "the fit was not set: " + p.getData(AppearanceSaved.FACE_FIT));
        // the client's packet is cleaned again: a number out of range is brought in range
        helper.assertTrue(AppearanceService.setFace(p, new FaceFit(100, 0, 9, 0, 0, 0, 0, -100)) && p.getData(AppearanceSaved.FACE_FIT).equals(new FaceFit(3, 0, 2, 0, 0, 0, 0, -3)),
                "an out of range number was kept: " + p.getData(AppearanceSaved.FACE_FIT));
        AppearanceService.setFace(p, fit);
        // saved: through a save and load, and a death
        CompoundTag nbt = new CompoundTag();
        p.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(loaded.getData(AppearanceSaved.FACE_FIT).equals(fit), "the fit was lost on save and load: " + loaded.getData(AppearanceSaved.FACE_FIT));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(p, false);
        helper.assertTrue(reborn.getData(AppearanceSaved.FACE_FIT).equals(fit), "a death cleared the fit");
        // synced to everyone who can see the holder, small ints only
        AttachmentSyncHandler<?> sync = (AttachmentSyncHandler<?>) syncHandler(AppearanceSaved.FACE_FIT.get());
        ServerPlayer other = TestPlayers.create(helper);
        helper.assertTrue(sync != null && sync.sendToPlayer(p, other) && sync.sendToPlayer(p, p), "trackers are not told the face fit");
        var buf = Unpooled.buffer();
        FaceFit.STREAM.encode(buf, fit);
        helper.assertTrue(buf.readableBytes() == FaceFit.COUNT && FaceFit.STREAM.decode(buf).equals(fit), "the fit is not eight bytes that decode to itself");
        // in a preset
        helper.assertTrue(AppearanceService.save(p, 0, "Low eyes") && p.getData(AppearanceSaved.PRESETS).slot(0).face().equals(fit), "the preset did not keep the fit");
        AppearanceService.setFace(p, FaceFit.AUTO);
        helper.assertTrue(p.getData(AppearanceSaved.FACE_FIT).isAuto(), "auto was not set");
        helper.assertTrue(AppearanceService.apply(p, 0) && p.getData(AppearanceSaved.FACE_FIT).equals(fit), "applying the preset did not bring the fit back");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anUnknownPieceIsRefused(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!AppearanceService.toggle(p, "not_a_piece", true) && !AppearanceService.toggle(p, null, true) && !AppearanceService.toggle(p, "", true), "an unknown piece was accepted");
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().isEmpty(), "the set changed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void presetsSaveApplyClearAndRefuseABadSlot(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        if (AppearanceService.piecesOn()) {
            AppearanceService.toggle(p, "tail_fox", true);
        }
        Set<String> chosen = p.getData(AppearanceSaved.HIDDEN).names();
        helper.assertTrue(AppearanceService.save(p, 1, "  Out on the town with a very long name indeed  "), "save was refused");
        LookPreset saved = p.getData(AppearanceSaved.PRESETS).slot(1);
        helper.assertTrue(saved.name().length() == LookPreset.MAX_NAME && saved.hidden().equals(chosen), "the preset is wrong: " + saved);
        p.setData(AppearanceSaved.HIDDEN, HiddenPieces.NONE);
        helper.assertTrue(AppearanceService.apply(p, 1), "apply was refused");
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().equals(chosen), "apply did not restore the hidden set: " + p.getData(AppearanceSaved.HIDDEN));
        helper.assertTrue(!AppearanceService.apply(p, 0) && !AppearanceService.apply(p, 3) && !AppearanceService.apply(p, 10) && !AppearanceService.apply(p, -1), "an empty or missing slot applied");
        helper.assertTrue(!AppearanceService.save(p, 10, "x") && !AppearanceService.clear(p, -1), "a slot out of range was accepted");
        helper.assertTrue(AppearanceNet.handlePreset(p, new AppearanceNet.Preset(AppearanceNet.OP_CLEAR, 1, "")) && p.getData(AppearanceSaved.PRESETS).slot(1).isEmpty(), "clear did not empty the slot");
        helper.assertTrue(!AppearanceNet.handlePreset(p, new AppearanceNet.Preset(99, 0, "")), "an unknown operation was accepted");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPresetOfAbsentThingsAppliesWhatItCanAndSkipsTheRest(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        LookPreset big = new LookPreset("All", Set.of("tail_fox"), Optional.of(new LookPreset.Vampire(2, 2, true)),
                java.util.Map.of("BEAST", new LookPreset.Wolf(1, 1, true)), Optional.of("minecraft:cow"));
        p.setData(AppearanceSaved.PRESETS, PresetBook.EMPTY.with(0, big));
        helper.assertTrue(AppearanceService.apply(p, 0), "a preset with absent parts was refused outright");
        Set<String> expected = AppearanceService.piecesOn() ? Set.of("tail_fox") : Set.of();
        helper.assertTrue(p.getData(AppearanceSaved.HIDDEN).names().equals(expected), "the hidden set is " + p.getData(AppearanceSaved.HIDDEN));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSectionWithoutItsModOrPartIsAbsent(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        ModList mods = ModList.get();
        if (!mods.isLoaded("vampirism")) {
            helper.assertTrue(!VampireLook.isVampire(p) && VampireLook.read(p).isEmpty() && !AppearanceService.setVampire(p, new LookPreset.Vampire(1, 1, true)), "a Vampire section exists without Vampirism");
        }
        if (!mods.isLoaded("werewolves")) {
            helper.assertTrue(WolfLook.owned(p).isEmpty() && WolfLook.current(p).isEmpty() && !AppearanceService.setWolf(p, "HUMAN", new LookPreset.Wolf(0, 0, false)),
                    "a Werewolves section exists without Werewolves");
        }
        StudioTabs.Gates gates = new StudioTabs.Gates(AppearanceService.piecesOn(), AppearanceService.mimicryOn(), mods.isLoaded("vampirism"), mods.isLoaded("werewolves"));
        List<StudioTabs.Tab> tabs = StudioTabs.of(new StudioTabs.Owned(true, Set.of("HUMAN", "BEAST"), true, true), gates);
        helper.assertTrue(tabs.stream().noneMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF) == !mods.isLoaded("werewolves"), "werewolf tabs do not follow the mod");
        helper.assertTrue(tabs.stream().noneMatch(t -> t.kind() == StudioTabs.Kind.VAMPIRE) == !mods.isLoaded("vampirism"), "the vampire tab does not follow the mod");
        helper.assertTrue(tabs.stream().noneMatch(t -> t.kind() == StudioTabs.Kind.MIMICRY) == !AppearanceService.mimicryOn(), "the mimicry tab does not follow the part");
        helper.assertTrue(tabs.stream().noneMatch(t -> t.kind() == StudioTabs.Kind.HUMAN || t.kind() == StudioTabs.Kind.TRUE) == !AppearanceService.piecesOn(), "the form tabs do not follow the part");
        helper.succeed();
    }
}
