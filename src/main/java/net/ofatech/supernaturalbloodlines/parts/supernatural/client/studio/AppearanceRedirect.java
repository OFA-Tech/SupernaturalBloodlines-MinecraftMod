package net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.appearance.ScreenRedirect;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;

/**
 * One place to change how you look: when Vampirism's or Werewolves' own player appearance screen is about to open (from their keys or menus), it is cancelled and
 * the hub's Appearance gallery opens on the matching group instead. The decision is {@link ScreenRedirect} (by class name, so neither mod's classes are loaded); the
 * gallery's own "Open Werewolves' screen" link is let through ({@link #through}). Their minions' screens are not touched. Client only, and only with one of the
 * two mods there.
 */
public final class AppearanceRedirect {
    private static boolean letThrough;

    private AppearanceRedirect() {
    }

    public static void register() {
        ModList mods = ModList.get();
        if (mods.isLoaded("vampirism") || mods.isLoaded("werewolves")) {
            NeoForge.EVENT_BUS.addListener(AppearanceRedirect::onOpening);
        }
    }

    /** Runs an open that must not be redirected (the gallery's own link to Werewolves' screen). */
    public static void through(Runnable open) {
        letThrough = true;
        try {
            open.run();
        } finally {
            letThrough = false;
        }
    }

    private static void onOpening(ScreenEvent.Opening e) {
        Screen next = e.getNewScreen();
        if (next == null || next instanceof HubScreen || !HubHooks.hubAvailable()) {
            return;
        }
        List<String> chain = new ArrayList<>();
        for (Class<?> c = next.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            chain.add(c.getName());
        }
        ScreenRedirect.tabForChain(chain, letThrough).ifPresent(tab -> {
            e.setCanceled(true);
            GalleryState.request(tab);
            Minecraft.getInstance().tell(HubHooks::openAppearance);
        });
    }
}
