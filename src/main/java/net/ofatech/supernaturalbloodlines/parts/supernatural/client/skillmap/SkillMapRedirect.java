package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.skillmap.SkillMapRedirectRules;
import org.slf4j.Logger;

/**
 * R527, R530: when Vampirism's skill screen (the same class serves Werewolves) is about to open, from either mod's key or menu, the hub opens on its Skills page instead,
 * where the skill map is drawn, so there is one place for skills (the full-screen map when the hub cannot show that page). The decision is {@link SkillMapRedirectRules} (by class name, so neither mod's classes are loaded). If the map cannot be built, Vampirism's own
 * screen opens as it would have, with one warning: a player is never locked out of skills. Client only, and only with one of the two mods there.
 */
public final class SkillMapRedirect {
    private static final Logger LOG = LogUtils.getLogger();

    private SkillMapRedirect() {
    }

    public static void register() {
        ModList mods = ModList.get();
        if (mods.isLoaded("vampirism") || mods.isLoaded("werewolves")) {
            NeoForge.EVENT_BUS.addListener(SkillMapRedirect::onOpening);
        }
    }

    private static void onOpening(ScreenEvent.Opening e) {
        Screen next = e.getNewScreen();
        if (next == null || next instanceof SkillMapScreen) {
            return;
        }
        List<String> chain = new ArrayList<>();
        for (Class<?> c = next.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            chain.add(c.getName());
        }
        if (!SkillMapRedirectRules.isSkillsScreen(chain)) {
            return;
        }
        try {
            // the hub on its Skills page, where the map is drawn in the page itself; the full-screen map when the hub cannot show that page
            SkillMapScreen map = new SkillMapScreen(e.getCurrentScreen(), null);
            if (map.works()) {
                Screen hub = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClient.skillsScreen();
                e.setNewScreen(hub != null ? hub : map);
                return;
            }
        } catch (RuntimeException | LinkageError ex) {
            LOG.warn("The skill map could not open", ex);
        }
        LOG.warn("The skill map could not be built; Vampirism's own skill screen opens instead");
    }
}
