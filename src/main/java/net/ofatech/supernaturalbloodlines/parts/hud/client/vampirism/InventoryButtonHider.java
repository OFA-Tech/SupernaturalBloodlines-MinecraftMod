package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import java.util.Iterator;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Removes Vampirism's skill button and Werewolves' appearance button from the vanilla inventory screen.
 * These are redirected to our Hub's Profile page actions instead.
 */
public final class InventoryButtonHider {
    private InventoryButtonHider() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ScreenEvent.Init.Post.class, e -> {
            if (!(e.getScreen() instanceof InventoryScreen inv)) return;
            Iterator it = inv.children().iterator();
            while (it.hasNext()) {
                Object child = it.next();
                if (child instanceof GuiEventListener) {
                    String className = child.getClass().getName();
                    if (className.contains("teamlapen")) {
                        it.remove();
                    }
                }
            }
        });
    }
}