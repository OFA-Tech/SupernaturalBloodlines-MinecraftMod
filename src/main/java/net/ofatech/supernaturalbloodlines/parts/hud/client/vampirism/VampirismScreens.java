package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SkillTreeViews;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;

/**
 * Vampirism's own screens, opened the way its own key handler opens them. Loaded only after {@code isLoaded("vampirism")} (see {@code OtherModsOpeners#install}).
 * shortcut: the screen and the packet are reached by reflection, because only Vampirism's api jar is on our compile classpath; switch to direct calls if the full jar is added.
 */
public final class VampirismScreens {
    private static final String SKILLS_SCREEN = "de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen";

    private VampirismScreens() {
    }

    /** Whether the player belongs to a faction (Vampirism or Werewolves): only then has the skill tree something to show. */
    public static boolean hasFaction() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().isPresent();
    }

    /** R500: the skill trees this player can look at: their faction's (Vampirism's screen) and, for a hybrid type, the vampire side (our hub). */
    public static List<SkillTreeViews.View> treeViews() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return List.of();
        }
        return SkillTreeViews.of(SkillTable.clientCopy(), PlayerRaces.of(mc.player).get(0), hasFaction());
    }

    public static Component factionName() {
        Minecraft mc = Minecraft.getInstance();
        var faction = VampirismAPI.factionPlayerHandler(mc.player).getCurrentFaction();
        return faction == null ? Component.empty() : faction.getName();
    }

    /** The skill tree of the player's trees: Vampirism's screen, or the chooser when a hybrid type has the vampire side as well (R500). */
    public static void openTree() {
        if (treeViews().size() > 1) {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new SkillTreeChooser(mc.screen));
        } else if (treeViews().contains(SkillTreeViews.View.FACTION)) {
            openSkillTree();
        } else {
            net.ofatech.supernaturalbloodlines.shared.hub.HubHooks.openSkills();
        }
    }

    /** The skill tree of the current faction ({@code ModKeys#openSkillScreen}); Werewolves draws its tree with the same screen. */
    public static void openSkillTree() {
        Minecraft mc = Minecraft.getInstance();
        IFactionPlayer<?> factionPlayer = VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().orElseThrow();
        try {
            Class<?> screen = Class.forName(SKILLS_SCREEN);
            Screen opened = (Screen) screen.getConstructor(IFactionPlayer.class, Screen.class).newInstance(factionPlayer, null);
            direct = true; // the screen-opening listener of the chooser must let this one through
            try {
                mc.setScreen(opened);
            } finally {
                direct = false;
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Vampirism's SkillsScreen(IFactionPlayer, Screen) is not there", e);
        }
    }

    private static boolean direct;

    /** True while {@link #openSkillTree} is opening Vampirism's screen on purpose. */
    static boolean openingDirect() {
        return direct;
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
