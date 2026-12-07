package net.ofatech.supernaturalbloodlines.compat.backpacks;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;

/** What the Sophisticated Backpacks GameTests share: a backpack with things in it, with an upgrade, worn, ticked; named only in GameTests. */
final class BackpackKit {
    private BackpackKit() {
    }

    private static boolean loaded() {
        return ModList.get().isLoaded("sophisticatedbackpacks") && ModList.get().isLoaded("sophisticatedcore");
    }

    /** Every test starts with a backpack, so this is the gate: a helper reached without the mods fails here, with a message, not with a missing class. */
    static ItemStack backpack(ItemStack... contents) {
        if (!loaded()) {
            throw new IllegalStateException("Sophisticated Backpacks is not loaded");
        }
        ItemStack backpack = new ItemStack(ModItems.BACKPACK.get());
        IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
        wrapper.getInventoryHandler(); // sizes the inventory and upgrade slots; an upgrade cannot go in before it
        for (int i = 0; i < contents.length; i++) {
            wrapper.getInventoryHandler().setStackInSlot(i, contents[i]);
        }
        return backpack;
    }

    /** The upgrade sits in the first upgrade slot of the backpack. */
    static ItemStack upgraded(ItemStack backpack, Item upgrade) {
        BackpackWrapper.fromStack(backpack).getUpgradeHandler().setStackInSlot(0, new ItemStack(upgrade));
        return backpack;
    }

    static Item item(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
    }

    /** Worn: the chest slot, where Backpacks puts it without Curios or Accessories. */
    static void wear(ServerPlayer p, ItemStack backpack) {
        p.getInventory().armor.set(EquipmentSlot.CHEST.getIndex(), backpack);
    }

    /** In the pack, in a slot that is not the selected one. */
    static void carry(ServerPlayer p, ItemStack backpack) {
        p.getInventory().setItem(20, backpack);
    }

    static int inside(ItemStack backpack, Item item) {
        int n = 0;
        var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
        for (int i = 0; i < handler.getSlots(); i++) {
            n += handler.getStackInSlot(i).is(item) ? handler.getStackInSlot(i).getCount() : 0;
        }
        return n;
    }

    /** One tick of every upgrade of the backpack that ticks, for {@code p} wearing it (what Backpacks does each game tick for a player). */
    static void tickUpgrades(ServerPlayer p, ItemStack backpack) {
        tick(BackpackWrapper.fromStack(backpack), p, p.level(), p.blockPosition());
    }

    /**
     * {@code who} is the wearer, or null for a placed backpack. The magnet's player cooldown is one static tick counter that three levels move, so a test cannot
     * count on its free tick: the counter is cleared first (what a world unload does).
     */
    static void tick(IBackpackWrapper wrapper, net.minecraft.world.entity.Entity who, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        MagnetUpgradeWrapper.onWorldUnload(null);
        wrapper.getUpgradeHandler().getWrappersThatImplement(ITickableUpgrade.class).forEach(u -> u.tick(who, level, pos));
    }

    /** {@code count} of {@code item} on the ground next to the player, ready to be picked up. */
    static ItemEntity drop(GameTestHelper helper, ServerPlayer near, Item item, int count) {
        Vec3 at = near.position().add(1, 0.25, 0);
        ItemEntity e = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(item, count));
        e.setPickUpDelay(0);
        e.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    static long onTheGround(GameTestHelper helper, ServerPlayer near, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(near.blockPosition()).inflate(8), e -> e.getItem().is(item)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    static ServerPlayer human(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        p.setPos(helper.absoluteVec(new Vec3(4.5, 1, 1.5)));
        return p;
    }

    static ServerPlayer vampire(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded("vampirism"), "Vampirism is not loaded");
        ServerPlayer p = human(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }
}