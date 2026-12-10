package net.ofatech.supernaturalbloodlines.parts.hud.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Simple Voice Chat's own screens (owner 2026-12-09), for the Other mods page. Only its plugin API is on our compile classpath, so the screens are built by
 * reflection on the runtime jar (2.6.x), the way its own keys open them: the main menu, the settings, and the group screen (the group the player is in, or
 * the join list). The group badge is greyed while the server has groups off or the player is not connected to voice chat.
 */
final class VoiceChatScreens {
    private static final String GUI = "de.maxhenkel.voicechat.gui.";
    private static final String CLIENT = "de.maxhenkel.voicechat.voice.client.ClientManager";

    private VoiceChatScreens() {
    }

    static boolean reachable() {
        try {
            Class.forName(GUI + "VoiceChatScreen");
            Class.forName(GUI + "VoiceChatSettingsScreen");
            Class.forName(GUI + "group.JoinGroupScreen");
            Class.forName(CLIENT);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    static void openMenu() {
        show(GUI + "VoiceChatScreen");
    }

    static void openSettings() {
        show(GUI + "VoiceChatSettingsScreen");
    }

    /** Why the group screen cannot open now (a lang key), or null: as its own key, it needs a voice connection with groups on. */
    static String groupBlocked() {
        try {
            Object client = Class.forName(CLIENT).getMethod("getClient").invoke(null);
            Object conn = client == null ? null : client.getClass().getMethod("getConnection").invoke(client);
            Object data = conn == null ? null : conn.getClass().getMethod("getData").invoke(conn);
            if (data == null) {
                return "supernaturalbloodlines.hub.other_mods.voicechat_offline";
            }
            return (boolean) data.getClass().getMethod("groupsEnabled").invoke(data) ? null : "supernaturalbloodlines.hub.other_mods.voicechat_no_groups";
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return "supernaturalbloodlines.hub.other_mods.voicechat_offline";
        }
    }

    static void openGroups() {
        try {
            Object state = Class.forName(CLIENT).getMethod("getPlayerStateManager").invoke(null);
            Object group = state.getClass().getMethod("getGroup").invoke(state);
            if (group == null) {
                show(GUI + "group.JoinGroupScreen");
                return;
            }
            Class<?> screen = Class.forName(GUI + "group.GroupScreen");
            Minecraft.getInstance().setScreen((Screen) screen.getConstructor(group.getClass()).newInstance(group));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void show(String type) {
        try {
            Minecraft.getInstance().setScreen((Screen) Class.forName(type).getConstructor().newInstance());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
