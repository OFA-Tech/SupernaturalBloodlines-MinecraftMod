package net.ofatech.supernaturalbloodlines.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/** A toast, because the action bar is behind a screen (the hub's, a book's). Its own class, so a refusal loads neither the book nor the hub. */
public final class Toasts {
    private Toasts() {
    }

    public static void tell(Component text) {
        SystemToast.add(Minecraft.getInstance().getToasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION, text, null);
    }
}
