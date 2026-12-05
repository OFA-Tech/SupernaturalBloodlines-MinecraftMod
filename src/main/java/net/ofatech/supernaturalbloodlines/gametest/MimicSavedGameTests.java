package net.ofatech.supernaturalbloodlines.gametest;

import java.lang.reflect.Field;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicBook;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicState;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.parts.mimicry.MimicryPart;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;

/**
 * What Mimicry saves is dormant, never lost: the three attachments are registered with every part and mod off, each field survives a save, the
 * private two are never synced and survive death. Runs in every matrix run, so the sets without Tensura or with the part off are the proof of the off side.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class MimicSavedGameTests {
    private MimicSavedGameTests() {
    }

    private static MimicKey key(String text) {
        return MimicKey.parse(text).orElseThrow();
    }

    private static MimicBook book() {
        return MimicBook.NONE.withAbsorbed(key("minecraft:zombie"), 9).withAnalysed(key("minecraft:zombie"), 9).withAbsorbed(key("minecraft:villager#profession=minecraft:smith"), 9);
    }

    private static MimicState everyField() {
        return new MimicState(Optional.of(key("minecraft:zombie")), Optional.of(key("minecraft:cow#baby=1")), 6.5, 123456L);
    }

    private static MimicView view() {
        return new MimicView(Optional.of(key("minecraft:bat")), Optional.of(new Dims(0.5f, 0.9f, 0.45f)), true);
    }

    @GameTest(template = "empty")
    public static void threeAttachmentsAreRegisteredWithEveryPartOff(GameTestHelper helper) {
        for (String name : new String[] {"mimic_book", "mimic_state", "mimic_view"}) {
            helper.assertTrue(NeoForgeRegistries.ATTACHMENT_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name)), name + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachFieldSurvivesASaveLoad(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(MimicSaved.BOOK, book());
        saved.setData(MimicSaved.STATE, everyField());
        saved.setData(MimicSaved.VIEW, view());
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        MimicBook b = loaded.getData(MimicSaved.BOOK);
        helper.assertTrue(b.equals(book()), "the book changed on the way through a save: " + b);
        helper.assertTrue(b.absorbed().size() == 2 && b.analysed().size() == 1, "a set was dropped: " + b);
        MimicState s = loaded.getData(MimicSaved.STATE);
        helper.assertTrue(s.equals(everyField()), "the state changed on the way through a save: " + s);
        helper.assertTrue(s.shield() == 6.5 && s.mistEndedAt() == 123456L && s.last().isPresent() && s.current().isPresent(), "a state field was dropped: " + s);
        MimicView v = loaded.getData(MimicSaved.VIEW);
        helper.assertTrue(v.equals(view()) && v.human() && v.dims().isPresent(), "the view was dropped: " + v);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePrivateTwoAreNeverSyncedAndTheViewIs(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(syncHandler(MimicSaved.BOOK.get()) == null, "the book has a sync handler");
        helper.assertTrue(syncHandler(MimicSaved.STATE.get()) == null, "the private state has a sync handler");
        helper.assertTrue(syncHandler(MimicSaved.VIEW.get()) != null, "the view is not synced to the players who see its holder");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bookAndStateAreCopiedOnDeathAndTheViewIsNot(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(copyOnDeath(MimicSaved.BOOK.get()), "the book is not copied on death");
        helper.assertTrue(copyOnDeath(MimicSaved.STATE.get()), "the state is not copied on death");
        helper.assertTrue(!copyOnDeath(MimicSaved.VIEW.get()), "the view is copied on death: a respawned player is in their own shape");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBookIsKeptThroughDeath(GameTestHelper helper) {
        ServerPlayer old = TestPlayers.create(helper);
        old.setData(MimicSaved.BOOK, book());
        old.setData(MimicSaved.STATE, everyField());
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(old, false);
        helper.assertTrue(reborn.getData(MimicSaved.BOOK).equals(book()), "a death cleared the book: " + reborn.getData(MimicSaved.BOOK));
        MimicState expected = everyField();
        if (EnabledParts.isEnabled("mimicry")) {
            // with the part on a death ends the form and its mist; the last form and the cooldown clock stay
            expected = new MimicState(Optional.empty(), expected.last(), 0.0, expected.mistEndedAt());
        }
        helper.assertTrue(reborn.getData(MimicSaved.STATE).equals(expected), "a death changed the state: " + reborn.getData(MimicSaved.STATE));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNewPlayerHasNothingAtAll(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(p.getData(MimicSaved.BOOK).equals(MimicBook.NONE), "a new player has a book: " + p.getData(MimicSaved.BOOK));
        helper.assertTrue(p.getData(MimicSaved.STATE).equals(MimicState.NONE), "a new player has a state: " + p.getData(MimicSaved.STATE));
        helper.assertTrue(p.getData(MimicSaved.VIEW).equals(MimicView.NONE), "a new player has a view: " + p.getData(MimicSaved.VIEW));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePartIsLoadedExactlyWhileItIsOn(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("mimicry");
        helper.assertTrue(MimicryPart.loaded() == on, "the part is " + (on ? "on" : "off") + " and loaded() says " + MimicryPart.loaded());
        helper.succeed();
    }

    private static boolean copyOnDeath(AttachmentType<?> type) throws ReflectiveOperationException {
        Field f = AttachmentType.class.getDeclaredField("copyOnDeath");
        f.setAccessible(true);
        return f.getBoolean(type);
    }

    private static Object syncHandler(AttachmentType<?> type) throws ReflectiveOperationException {
        Field f = AttachmentType.class.getDeclaredField("syncHandler");
        f.setAccessible(true);
        return f.get(type);
    }
}
