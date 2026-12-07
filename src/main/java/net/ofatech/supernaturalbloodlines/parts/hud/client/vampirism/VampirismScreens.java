package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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

    /** R500, R520: the skill trees this player can look at in Vampirism's screen: their faction's and, for a hybrid type outside the vampire faction, the vampire tree. */
    public static List<SkillTreeViews.View> treeViews() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return List.of();
        }
        List<SkillTreeViews.View> views = new ArrayList<>(SkillTreeViews.of(PlayerRaces.of(mc.player).get(0), hasFaction()));
        if (VampirismAPI.factionPlayerHandler(mc.player).getCurrentFaction() == VReference.VAMPIRE_FACTION) {
            views.remove(SkillTreeViews.View.VAMPIRE_SIDE); // the faction's own screen already is the vampire tree
        }
        return views;
    }

    public static Component factionName() {
        Minecraft mc = Minecraft.getInstance();
        var faction = VampirismAPI.factionPlayerHandler(mc.player).getCurrentFaction();
        return faction == null ? Component.empty() : faction.getName();
    }

    /** The skill tree of the player's trees: Vampirism's screen, or the chooser when a hybrid type has the vampire tree as well (R500, R520). */
    public static void openTree() {
        List<SkillTreeViews.View> views = treeViews();
        if (views.size() > 1) {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new SkillTreeChooser(mc.screen));
        } else if (views.contains(SkillTreeViews.View.FACTION)) {
            openSkillTree();
        } else if (views.contains(SkillTreeViews.View.VAMPIRE_SIDE)) {
            openVampireTree();
        } else {
            net.ofatech.supernaturalbloodlines.shared.hub.HubHooks.openSkills();
        }
    }

    /** The skill tree of the current faction ({@code ModKeys#openSkillScreen}); Werewolves draws its tree with the same screen. */
    public static void openSkillTree() {
        Minecraft mc = Minecraft.getInstance();
        open(VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().orElseThrow(), false);
    }

    /** R520: the same screen for the player's VampirePlayer (a hybrid type's vampire tree, with its own points); its reset button is taken off, see {@link SkillTreeChooser}. */
    public static void openVampireTree() {
        open(VampirismAPI.vampirePlayer(Minecraft.getInstance().player), true);
    }

    private static void open(IFactionPlayer<?> factionPlayer, boolean vampireSide) {
        Minecraft mc = Minecraft.getInstance();
        try {
            Class<?> screen = Class.forName(SKILLS_SCREEN);
            Screen opened = (Screen) screen.getConstructor(IFactionPlayer.class, Screen.class).newInstance(factionPlayer, null);
            vampireScreen = vampireSide ? new WeakReference<>(opened) : null;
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
    private static WeakReference<Screen> vampireScreen;

    /** Whether this is the screen {@link #openVampireTree} opened (R520). */
    static boolean isVampireScreen(Screen screen) {
        return vampireScreen != null && vampireScreen.get() == screen;
    }

    /** True while {@link #openSkillTree} is opening Vampirism's screen on purpose. */
    static boolean openingDirect() {
        return direct;
    }

    /**
     * R526: the reset of the current faction's skills, as Vampirism's own screen sends it ({@code ServerboundSimpleInputEvent(RESET_SKILLS)}): the server applies its own
     * rules (an Oblivion potion unless creative). Offered by the skill map for the current faction only.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void resetSkills() {
        try {
            Class<?> event = Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent$Event");
            Object payload = Class.forName("de.teamlapen.vampirism.network.ServerboundSimpleInputEvent").getConstructor(event)
                    .newInstance(Enum.valueOf((Class<Enum>) event, "RESET_SKILLS"));
            Object proxy = Class.forName("de.teamlapen.vampirism.VampirismMod").getField("proxy").get(null);
            Class.forName("de.teamlapen.vampirism.proxy.IProxy").getMethod("sendToServer", CustomPacketPayload.class).invoke(proxy, payload);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Vampirism's reset packet is not there", e);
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
