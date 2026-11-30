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
            inv.children().removeIf(child -> {
                if (!(child instanceof AbstractWidget widget)) return false;
                String className = child.getClass().getName();
                if (className.contains("teamlapen") || className.contains("vampirism") || className.contains("werewolves")) {
                    return true;
                }
                // Fallback: match by tooltip/message text
                String msg = widget.getMessage() != null ? widget.getMessage().getString() : "";
                return msg.contains("Skill") || msg.contains("Appearance") || msg.contains("vampirism") || msg.contains("werewolf");
            });
        });
    }
}