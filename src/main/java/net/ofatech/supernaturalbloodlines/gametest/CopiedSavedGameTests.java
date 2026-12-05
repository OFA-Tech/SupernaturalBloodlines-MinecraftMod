package net.ofatech.supernaturalbloodlines.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import net.ofatech.supernaturalbloodlines.core.copied.CopiedState;
import net.ofatech.supernaturalbloodlines.core.copied.CopiedView;
import net.ofatech.supernaturalbloodlines.parts.copiedabilities.CopiedAbilitiesPart;
import net.ofatech.supernaturalbloodlines.shared.copied.CopiedSaved;

/**
 * What copied abilities save is dormant, never lost: both attachments are registered with every part and mod off, each field survives a save, the private
 * one is never synced and survives death. Runs in every matrix run, so the sets without Tensura or with the part off are the proof of the off side.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class CopiedSavedGameTests {
    private CopiedSavedGameTests() {
    }

    private static CopiedState state() {
        return new CopiedState(Map.of("flap", 777L, "blink", 12L), Set.of("minecraft:zombie|analysed", "minecraft:cow|eaten"), 3);
    }

    private static CopiedView view() {
        return new CopiedView(List.of("flap", "leap"), List.of("no_fall", "sunburn"));
    }

    @GameTest(template = "empty")
    public static void twoAttachmentsAreRegisteredWithEveryPartOff(GameTestHelper helper) {
        for (String name : new String[] {"copied_state", "copied_view"}) {
            helper.assertTrue(NeoForgeRegistries.ATTACHMENT_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name)), name + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachFieldSurvivesASaveLoad(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(CopiedSaved.STATE, state());
        saved.setData(CopiedSaved.VIEW, view());
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        CopiedState s = loaded.getData(CopiedSaved.STATE);
        helper.assertTrue(s.equals(state()), "the state changed on the way through a save: " + s);
        helper.assertTrue(s.readyAt().get("flap") == 777L && s.tried().size() == 2 && s.copied() == 3, "a state field was dropped: " + s);
        CopiedView v = loaded.getData(CopiedSaved.VIEW);
        helper.assertTrue(v.equals(view()) && v.has("leap") && v.hasTrait("sunburn"), "the view was dropped: " + v);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePrivateStateIsNeverSyncedAndTheViewIs(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(syncHandler(CopiedSaved.STATE.get()) == null, "the private state has a sync handler");
        helper.assertTrue(syncHandler(CopiedSaved.VIEW.get()) != null, "the view is not synced to the players who see its holder");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theStateIsCopiedOnDeathAndTheViewIsNot(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(copyOnDeath(CopiedSaved.STATE.get()), "the state is not copied on death");
        helper.assertTrue(!copyOnDeath(CopiedSaved.VIEW.get()), "the view is copied on death: a respawned player is in their own shape");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNewPlayerHasNothingAtAll(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(p.getData(CopiedSaved.STATE).equals(CopiedState.NONE), "a new player has a state: " + p.getData(CopiedSaved.STATE));
        helper.assertTrue(p.getData(CopiedSaved.VIEW).equals(CopiedView.NONE), "a new player has a view: " + p.getData(CopiedSaved.VIEW));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePartIsLoadedExactlyWhileItIsOn(GameTestHelper helper) {
        boolean on = EnabledParts.isEnabled("copiedAbilities");
        helper.assertTrue(CopiedAbilitiesPart.loaded() == on, "the part is " + (on ? "on" : "off") + " and loaded() says " + CopiedAbilitiesPart.loaded());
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
