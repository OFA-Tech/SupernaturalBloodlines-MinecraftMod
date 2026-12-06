package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The menus of Ascension and Tensura Horizons, opened the way those mods open them. Neither mod is on our compile classpath, so every class is reached by
 * name; a name that is not there makes the entry unavailable (nothing throws), and the caller checks {@code isLoaded} first.
 */
final class AddonScreens {
    private static final String CODEX_CLIENT = "com.simplygray.tensuraaddon.client.CodexClient";
    private static final String CODEX_HUB = "com.simplygray.tensuraaddon.client.CodexHubScreen";
    private static final String JOURNAL_PAYLOAD = "com.scyvix.tensurahorizons.network.JournalActionPayload";
    private static final String NETWORK_MANAGER = "dev.architectury.networking.NetworkManager";

    private static Field awakened;

    private AddonScreens() {
    }

    /** The Codex screen and its awakening flag can be reached. */
    static synchronized boolean codexReachable() {
        if (awakened == null) {
            try {
                Class.forName(CODEX_HUB);
                awakened = Class.forName(CODEX_CLIENT).getDeclaredField("awakened");
                awakened.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return false;
            }
        }
        return true;
    }

    /** Ascension's key does nothing until the Codex has awakened ({@code CodexClient#onTick}), so the entry says so instead of failing quietly. */
    static boolean codexAwake() {
        try {
            return codexReachable() && awakened.getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** {@code new CodexHubScreen()}, as the Codex key does. */
    static void openCodex() {
        try {
            Minecraft.getInstance().setScreen((Screen) Class.forName(CODEX_HUB).getConstructor().newInstance());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Ascension's CodexHubScreen() is not there", e);
        }
    }

    /** The journal's open packet and the Architectury call that sends it can be reached. */
    static boolean journalReachable() {
        try {
            Class.forName(JOURNAL_PAYLOAD).getConstructor(String.class, String.class, int.class);
            Class.forName(NETWORK_MANAGER).getMethod("sendToServer", CustomPacketPayload.class);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /** The journal is opened by the server: the key sends {@code JournalActionPayload("open", "abilities:all", 0)} with Architectury, and so does this. */
    static void openJournal() {
        try {
            Object payload = Class.forName(JOURNAL_PAYLOAD).getConstructor(String.class, String.class, int.class).newInstance("open", "abilities:all", 0);
            Class.forName(NETWORK_MANAGER).getMethod("sendToServer", CustomPacketPayload.class).invoke(null, payload);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Tensura Horizons' journal packet is not there", e);
        }
    }
}
