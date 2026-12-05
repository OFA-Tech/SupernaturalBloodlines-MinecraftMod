package net.ofatech.supernaturalbloodlines.gametest;

import java.lang.reflect.Field;
import java.util.Optional;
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
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormState;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * What the race forms save is dormant, never lost: the two attachments are registered with every part and mod off, each field of the state
 * survives a save, and a death keeps both. Runs in every matrix run, so the sets without Tensura are the proof of the off side.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class RaceFormSavedGameTests {
    private RaceFormSavedGameTests() {
    }

    private static FormState everyField() {
        return new FormState(Form.HUMAN, 123456L, Set.of("rite:moon_bound", "rite:feast"), Optional.of(new FormState.Anchor("minecraft:overworld", 4, 70, -9)));
    }

    @GameTest(template = "empty")
    public static void viewAndStateAreRegisteredWithEveryPartOff(GameTestHelper helper) {
        for (String name : new String[] {"race_form", "race_form_state"}) {
            helper.assertTrue(NeoForgeRegistries.ATTACHMENT_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name)), name + " is not registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachStateFieldSurvivesASaveLoad(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        saved.setData(RaceFormSaved.STATE, everyField());
        saved.setData(RaceFormSaved.VIEW, new FormView("wolf", Form.HUMAN, Optional.of(new Dims(0.8f, 0.9f, 0.75f))));
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        FormState s = loaded.getData(RaceFormSaved.STATE);
        helper.assertTrue(s.equals(everyField()), "the state changed on the way through a save: " + s);
        helper.assertTrue(s.current() == Form.HUMAN && s.switchedAt() == 123456L, "current or switchedAt was dropped: " + s);
        helper.assertTrue(s.humanUnlocked().equals(Set.of("rite:moon_bound", "rite:feast")), "the unlocks were dropped: " + s.humanUnlocked());
        helper.assertTrue(s.anchor().isPresent() && s.anchor().get().x() == 4 && s.anchor().get().z() == -9, "the anchor was dropped: " + s.anchor());
        FormView v = loaded.getData(RaceFormSaved.VIEW);
        helper.assertTrue(v.family().equals("wolf") && v.form() == Form.HUMAN && v.dims().isPresent(), "the view was dropped: " + v);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theStateIsNeverSyncedAndTheViewIs(GameTestHelper helper) throws ReflectiveOperationException {
        helper.assertTrue(syncHandler(RaceFormSaved.STATE.get()) == null, "the private state has a sync handler");
        helper.assertTrue(syncHandler(RaceFormSaved.VIEW.get()) != null, "the view is not synced to the players who see its holder");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bothAreCopiedOnDeath(GameTestHelper helper) throws ReflectiveOperationException {
        for (AttachmentType<?> type : new AttachmentType<?>[] {RaceFormSaved.VIEW.get(), RaceFormSaved.STATE.get()}) {
            Field f = AttachmentType.class.getDeclaredField("copyOnDeath");
            f.setAccessible(true);
            helper.assertTrue(f.getBoolean(type), "an attachment is not copied on death");
        }
        helper.succeed();
    }

    private static Object syncHandler(AttachmentType<?> type) throws ReflectiveOperationException {
        Field f = AttachmentType.class.getDeclaredField("syncHandler");
        f.setAccessible(true);
        return f.get(type);
    }

    @GameTest(template = "empty")
    public static void theStateIsKeptThroughDeath(GameTestHelper helper) {
        ServerPlayer old = TestPlayers.create(helper);
        old.setData(RaceFormSaved.STATE, everyField());
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(old, false);
        helper.assertTrue(reborn.getData(RaceFormSaved.STATE).equals(everyField()), "a death cleared the state: " + reborn.getData(RaceFormSaved.STATE));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aNewPlayerHasNoFormAtAll(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(p.getData(RaceFormSaved.STATE).equals(FormState.NONE), "a new player has a saved form: " + p.getData(RaceFormSaved.STATE));
        helper.assertTrue(p.getData(RaceFormSaved.VIEW).equals(FormView.NONE), "a new player has a view: " + p.getData(RaceFormSaved.VIEW));
        helper.succeed();
    }
}
