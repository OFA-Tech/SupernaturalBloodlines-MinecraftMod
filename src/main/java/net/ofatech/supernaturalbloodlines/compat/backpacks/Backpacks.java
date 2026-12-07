package net.ofatech.supernaturalbloodlines.compat.backpacks;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/**
 * Sophisticated Backpacks compat (R610 to R613; docs/superpowers/specs/2026-12-07-sophisticated-backpacks-compat.md). Nothing in this class names a class of
 * theirs, so the three mixins can ask it without loading anything: {@link BackpackCarrier} is the only class here that does, and it is made by
 * {@link #register} only when both mods are loaded.
 */
public final class Backpacks {
    private static volatile boolean active;

    private Backpacks() {
    }

    /** Both the backpacks and their library are loaded. */
    public static boolean loaded() {
        return ModList.get().isLoaded("sophisticatedbackpacks") && ModList.get().isLoaded("sophisticatedcore");
    }

    /** Called by the artifacts part after {@link Touch#register}: what is inside a carried backpack counts for the touch rules, and the mixins start asking. */
    public static void register() {
        if (!loaded()) {
            return;
        }
        Touch.addCarrier(new BackpackCarrier());
        active = true;
    }

    /** R611: asked by the mixins on Backpacks' pickup upgrade (the pickup event) and on Core's magnet upgrade, for the player they work for. */
    public static boolean refusesPickup(Player p, ItemStack stack) {
        return active && Touch.refusesPickup(p, stack);
    }
}
