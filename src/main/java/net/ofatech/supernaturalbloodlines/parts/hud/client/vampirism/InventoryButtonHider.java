package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Removes Vampirism's skill button and Werewolves' appearance button from the vanilla inventory screen.
 * These are redirected to our Hub's Profile page actions instead.
 */
public final class InventoryButtonHider {
 private InventoryButtonHider() {}

 public static void register() {
 NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ScreenEvent.Init.Post.class, e -> {
 if (!(e.getScreen() instanceof InventoryScreen inv)) return;
 // Move matched widgets off-screen so they neither draw nor receive clicks
 inv.children().removeIf(child -> {
 if (!(child instanceof AbstractWidget widget)) return false;
 String className = child.getClass().getName();
 if (!className.contains("de.teamlapen")) return false;
 widget.setPosition(-9999, -9999);
 return true;
 });
 });
 }
}