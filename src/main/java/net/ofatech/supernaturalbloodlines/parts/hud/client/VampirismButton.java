package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.lang.reflect.Method;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.hud.VampirismButtonRule;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;

/**
 * Hides Vampirism's skill button on the inventory screen while the Other mods page can open the same menu (R355). The button is a client option of Vampirism
 * ({@code guiSkillButton}); it is set to false in memory and put back to what it was when the hub cannot open the menu, when the setting is off, and when the
 * game closes. Nothing here saves a config file. Everything is reached by reflection and a failure leaves the button alone.
 */
public final class VampirismButton {
    private static final String MENU_ENTRY = "vampirism_skills";
    private static Method get;
    private static Method set;
    private static Object value;
    private static boolean probed;
    private static Boolean original;

    private VampirismButton() {
    }

    public static void register() {
        if (!ModList.get().isLoaded("vampirism")) {
            return;
        }
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        Runtime.getRuntime().addShutdownHook(new Thread(VampirismButton::restore, "supernaturalbloodlines-vampirism-button"));
    }

    private static synchronized boolean reachable() {
        if (!probed) {
            probed = true;
            try {
                Class<?> config = Class.forName("de.teamlapen.vampirism.config.VampirismConfig");
                Object client = config.getField("CLIENT").get(null);
                value = client.getClass().getField("guiSkillButton").get(client);
                get = value.getClass().getMethod("get");
                for (Method m : value.getClass().getMethods()) {
                    if (m.getName().equals("set") && m.getParameterCount() == 1) {
                        set = m;
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Vampirism's inventory button could not be reached ({}); it stays", e.toString());
                value = null;
            }
        }
        return value != null && get != null && set != null;
    }

    private static void tick() {
        boolean hubCanOpen = EnabledParts.isEnabled("supernatural") && OtherMods.installed().stream().anyMatch(e -> e.id().equals(MENU_ENTRY));
        boolean want = VampirismButtonRule.hide(hubCanOpen, HudClientConfig.hideVampirismButton(), reachable());
        if (want && original == null) {
            hide();
        } else if (!want && original != null) {
            restore();
        }
    }

    private static synchronized void hide() {
        try {
            original = (Boolean) get.invoke(value);
            set.invoke(value, Boolean.FALSE);
        } catch (ReflectiveOperationException | RuntimeException e) {
            original = null;
            SupernaturalBloodlines.LOGGER.warn("Vampirism's inventory button could not be hidden: {}", e.toString());
        }
    }

    /** Puts the option back to the value it had; a no-op when we never changed it. */
    public static synchronized void restore() {
        if (original == null || value == null) {
            return;
        }
        try {
            set.invoke(value, original);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // the config may already be unloaded at shutdown; nothing was saved by us, so there is nothing more to undo
        }
        original = null;
    }
}
