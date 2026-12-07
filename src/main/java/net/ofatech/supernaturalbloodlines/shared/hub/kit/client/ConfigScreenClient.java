package net.ofatech.supernaturalbloodlines.shared.hub.kit.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * The mod list's Config button: NeoForge's own configuration screen, which lists the files the mod container registered (one per part that is on, so a part
 * whose mods are absent has no page). The file titles, section names and entry names come from the language file ({@code <modid>.configuration.*}), and
 * {@code ConfigScreenNamesTest} fails the build for a key without its lines. The hub's Settings and Admin pages need a world, so they cannot serve the title
 * screen. Client only: load it behind a {@code Dist.CLIENT} check.
 */
public final class ConfigScreenClient {
    private ConfigScreenClient() {
    }

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
