package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Owner rule (2026-12-12): rings work only bound to their wearer, and the Ward of Return used to make unbound Resurrection Rings. Once per player, on the first login
 * after that change, every unbound Sun, Moon and Resurrection Ring they carry (inventory, armour and offhand, Curios or Accessories slots, ender chest) is bound to them;
 * the charges stay. Rings in containers or on the ground are left alone, and a flag in the player's persisted data stops it ever running again.
 */
public final class RingMigration {
    /** Kept in the player's persisted data (it survives death): set once the rings have been bound. */
    public static final String FLAG = "sblRingsBound";
    /** Set once every carried legacy ring has its metal component filled. */
    public static final String METAL_FLAG = "sblJewelleryMetal";
    public static final String MESSAGE = "supernaturalbloodlines.ring.migrated";

    private RingMigration() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                run(p);
                runMetal(p);
            }
        });
    }

    /** Binds the player's unbound rings unless done before; returns how many were bound (0 when it already ran). Public for the tests. */
    public static int run(ServerPlayer p) {
        var data = p.getPersistentData();
        var persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(FLAG)) {
            return 0;
        }
        int bound = 0;
        for (ItemStack s : carried(p)) {
            if (isRing(s.getItem()) && s.get(ArtifactItems.BOUND_TO.get()) == null) {
                s.set(ArtifactItems.BOUND_TO.get(), p.getUUID());
                bound++;
            }
        }
        persisted.putBoolean(FLAG, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        if (bound > 0) {
            p.inventoryMenu.broadcastChanges();
            p.sendSystemMessage(Component.translatable(MESSAGE, bound));
        }
        return bound;
    }

    /** Fills the metal component on every carried legacy ring that lacks it; returns how many were filled (0 when already done). */
    public static int runMetal(ServerPlayer p) {
        var data = p.getPersistentData();
        var persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(METAL_FLAG)) {
            return 0;
        }
        int filled = 0;
        for (ItemStack s : carried(p)) {
            if (isJewellery(s.getItem()) && s.get(ArtifactItems.METAL.get()) == null) {
                s.set(ArtifactItems.METAL.get(), Metal.defaultFor(s.getItem()));
                filled++;
            }
        }
        persisted.putBoolean(METAL_FLAG, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        if (filled > 0) {
            p.inventoryMenu.broadcastChanges();
        }
        return filled;
    }

    private static boolean isRing(Item item) {
        return item == ArtifactItems.SUN_RING.get() || item == ArtifactItems.RESURRECTION_RING.get()
                || ArtifactItems.MOON_RING != null && item == ArtifactItems.MOON_RING.get();
    }

    private static boolean isJewellery(Item item) {
        return isRing(item)
                || item == ArtifactItems.VERVAIN_RING.get()
                || item == ArtifactItems.SUN_NECKLACE.get()
                || item == ArtifactItems.VERVAIN_NECKLACE.get()
                || item == ArtifactItems.SUN_BRACELET.get()
                || item == ArtifactItems.VERVAIN_BRACELET.get()
                || ArtifactItems.MOON_NECKLACE != null && item == ArtifactItems.MOON_NECKLACE.get()
                || ArtifactItems.MOON_BRACELET != null && item == ArtifactItems.MOON_BRACELET.get();
    }

    /** The live stacks a player carries: inventory (with armour and offhand), the Curios or Accessories slots, the ender chest. */
    private static List<ItemStack> carried(ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            out.add(p.getInventory().getItem(i));
        }
        out.addAll(ArtifactSlots.slotted(p));
        for (int i = 0; i < p.getEnderChestInventory().getContainerSize(); i++) {
            out.add(p.getEnderChestInventory().getItem(i));
        }
        return out;
    }
}
