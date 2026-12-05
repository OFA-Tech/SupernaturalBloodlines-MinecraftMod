package net.ofatech.supernaturalbloodlines.gametest;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * What the Rite of Elemental Communion saves is dormant, never lost (R376): the six contracts stay registered and a spirit's cooldown stays on the
 * player whether Enchanted, Tensura or the part is on. Runs in every matrix run, so the sets without those mods are the proof of the off side.
 */
@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class SpiritSavedGameTests {
    private SpiritSavedGameTests() {
    }

    @GameTest(template = "empty")
    public static void theCooldownIsSavedAndLoadedWhateverIsOn(GameTestHelper helper) {
        ServerPlayer saved = TestPlayers.create(helper);
        Map<String, Long> held = new HashMap<>(Map.of("fire", 123456L, "dark", 987654L));
        saved.setData(SpiritSaved.READY, held);
        CompoundTag nbt = new CompoundTag();
        saved.saveWithoutId(nbt);
        ServerPlayer loaded = TestPlayers.create(helper);
        loaded.load(nbt);
        helper.assertTrue(loaded.getData(SpiritSaved.READY).equals(held), "the spirit cooldowns were dropped: " + loaded.getData(SpiritSaved.READY));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCooldownIsKeptThroughDeath(GameTestHelper helper) {
        ServerPlayer old = TestPlayers.create(helper);
        old.setData(SpiritSaved.READY, new HashMap<>(Map.of("water", 555L)));
        ServerPlayer reborn = TestPlayers.create(helper);
        reborn.restoreFrom(old, false); // what a respawn does with a player's attachments
        helper.assertTrue(reborn.getData(SpiritSaved.READY).equals(Map.of("water", 555L)), "a death cleared the cooldown: " + reborn.getData(SpiritSaved.READY));
        helper.succeed();
    }

    /** The spirits are the part's: present exactly when it is on. The contracts and the cooldown are not (the tests above), which is the whole point. */
    @GameTest(template = "empty")
    public static void theTwoSpiritsExistExactlyWhileThePartIsOn(GameTestHelper helper) {
        boolean on = net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("enchantedTensura");
        for (String name : java.util.List.of("light_spirit", "darkness_spirit")) {
            boolean there = BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, name));
            helper.assertTrue(there == on, name + (there ? " is registered" : " is not registered") + " with the enchantedTensura part " + (on ? "on" : "off"));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theSixContractsAreRegisteredAndSurviveSaving(GameTestHelper helper) {
        for (Spirit s : Spirit.values()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, s.contractItem());
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "the contract of " + s + " is not registered");
            ItemStack stack = new ItemStack(SpiritSaved.contract(s).get());
            ItemStack back = ItemStack.parse(helper.getLevel().registryAccess(), stack.save(helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(SpiritSaved.spiritOf(back).orElse(null) == s, "the contract of " + s + " did not come back from saving: " + back);
            helper.assertTrue(stack.getMaxStackSize() == 1, "a contract stacks");
        }
        helper.succeed();
    }
}
