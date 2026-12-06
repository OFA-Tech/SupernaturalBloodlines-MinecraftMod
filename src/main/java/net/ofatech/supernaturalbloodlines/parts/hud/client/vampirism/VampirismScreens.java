package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Vampirism's own screens, opened the way its own key handler opens them. Loaded only after {@code isLoaded("vampirism")} (see {@code OtherModsOpeners#install}).
 * shortcut: the screen and the packet are reached by reflection, because only Vampirism's api jar is on our compile classpath; switch to direct calls if the full jar is added.
 */
public final class VampirismScreens {
    private VampirismScreens() {
    }

    /** Whether the player belongs to a faction (Vampirism or Werewolves): only then has the skill tree something to show. */
    public static boolean hasFaction() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().isPresent();
    }

    /** The skill tree of the current faction ({@code ModKeys#openSkillScreen}); Werewolves draws its tree with the same screen. */
    public static void openSkillTree() {
        Minecraft mc = Minecraft.getInstance();
        IFactionPlayer<?> factionPlayer = VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().orElseThrow();
        try {
            Class<?> screen = Class.forName("de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen");
            mc.setScreen((Screen) screen.getConstructor(IFactionPlayer.class, Screen.class).newInstance(factionPlayer, null));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Vampirism's SkillsScreen(IFactionPlayer, Screen) is not there", e);
        }
    }

    /** Whether the packet that asks the server for Vampirism's menu can be built. */
    public static boolean menuReachable() {
        try {
            Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent");
            Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent$Event");
            Class.forName("de.teamlapen.vampirism.VampirismMod").getField("proxy");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /**
     * Vampirism's menu is a container the server opens: its key sends {@code ServerboundSimpleInputEvent(VAMPIRISM_MENU)} through the proxy, and so does this.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void openMenu() {
        try {
            Class<?> event = Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent$Event");
            Object payload = Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent").getConstructor(event)
                    .newInstance(Enum.valueOf((Class<Enum>) event, "VAMPIRISM_MENU"));
            Object proxy = Class.forName("de.teamlapen.vampirism.VampirismMod").getField("proxy").get(null);
            Class.forName("de.teamlapen.vampirism.proxy.IProxy").getMethod("sendToServer", CustomPacketPayload.class).invoke(proxy, payload);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Vampirism's menu packet is not there", e);
        }
    }
}
