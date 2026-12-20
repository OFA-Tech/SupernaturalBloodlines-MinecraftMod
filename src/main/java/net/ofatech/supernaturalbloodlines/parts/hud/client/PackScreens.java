package net.ofatech.supernaturalbloodlines.parts.hud.client;

import com.google.common.base.Suppliers;
import java.lang.reflect.Constructor;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * The menus of the pack's other mods that open with no item in hand (the 2026-12-14 audit, docs/compat/other-mods-audit.md), made the way each mod's own key
 * makes them. None of these mods is on our compile classpath: every class is reached by name and resolved once, and a name or signature that is not there
 * leaves the entry off (nothing throws). Where the key opens the same screen the mod gives NeoForge's mod list ({@link IConfigScreenFactory}), that factory
 * is used. The caller checks {@code isLoaded} first; {@code PackScreensRealJarTest} checks every name here against the pack's jars.
 */
final class PackScreens {
    static final String INFINITY_CODEX = "com.infinitystones.tensura.client.codex.CodexScreen";
    static final String INFINITY_PANEL = "com.infinitystones.tensura.client.panel.ControlPanelScreen";
    static final String JES_SCREEN = "com.finndog.justenoughstructures.client.screen.JesScreen";
    static final String JES_STATE = "com.finndog.justenoughstructures.client.ClientState";
    static final String MOD_MENU = "com.terraformersmc.mod_menu.gui.ModsScreen";
    static final String ORE_SHAPES = "oreexcavation.client.GuiEditShapes";
    static final String CHUNK_SCREEN = "com.supermartijn642.chunkloaders.screen.ChunkLoaderScreen";
    static final String CHUNK_CONFIG = "com.supermartijn642.chunkloaders.ChunkLoadersConfig";
    static final String WIDGET_SCREEN = "com.supermartijn642.core.gui.WidgetScreen";
    static final String WIDGET = "com.supermartijn642.core.gui.widget.Widget";
    static final String XAERO_FUNCTIONS = "xaero.hud.minimap.controls.key.function.MinimapKeyMappingFunctions";
    static final String XAERO_FUNCTION = "xaero.hud.controls.key.function.KeyMappingFunction";
    static final String OPAC_HUB = "xaero.pac.client.gui.hub.HubTabs";
    static final String OPAC_MAIN = "xaero.pac.client.gui.MainMenu";
    static final String OPAC_PARTY = "xaero.pac.client.gui.party.PartyScreen";
    static final String LITEMATICA_MENU = "fi.dy.masa.litematica.gui.GuiMainMenu";

    private static final String WHY = "supernaturalbloodlines.hub.other_mods.";

    private PackScreens() {
    }

    /** A menu: whether it can be made here, and how. */
    record Made(BooleanSupplier works, Runnable show) {
    }

    private interface Call {
        void run() throws ReflectiveOperationException;
    }

    private static Runnable unchecked(Call call) {
        return () -> {
            try {
                call.run();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    private static Made byConstructor(String cls, Class<?>[] params, Object... args) {
        Supplier<Optional<Constructor<?>>> ctor = Suppliers.memoize(() -> {
            try {
                return Optional.of(Class.forName(cls).getConstructor(params));
            } catch (ReflectiveOperationException | LinkageError e) {
                return Optional.empty();
            }
        });
        return new Made(() -> ctor.get().isPresent(), unchecked(() -> Minecraft.getInstance().setScreen((Screen) ctor.get().orElseThrow().newInstance(args))));
    }

    /** {@code new <cls>()}, as the key does (Infinity's Codex and Control Panel, Just Enough Structures, OreExcavation's shapes). */
    static Made noArgs(String cls) {
        return byConstructor(cls, new Class<?>[0]);
    }

    /** {@code new <cls>(null)}: no parent, so closing it goes back to the game, as from the key (Better Mod List). */
    static Made withParent(String cls) {
        return byConstructor(cls, new Class<?>[] {Screen.class}, (Object) null);
    }

    /** {@code new <cls>(null, null)}: Open Parties and Claims' screens, as its keys make them. */
    static Made withTwoParents(String cls) {
        return byConstructor(cls, new Class<?>[] {Screen.class, Screen.class}, null, null);
    }

    private static Optional<IConfigScreenFactory> factory(String modId) {
        return ModList.get().getModContainerById(modId).flatMap(c -> c.getCustomExtension(IConfigScreenFactory.class));
    }

    /** The mod's config screen, the one its key opens too (Jade, Ping Wheel, Voice Physics, Iris, ModernFix, Xaero's settings). */
    static Made config(String modId) {
        return new Made(() -> factory(modId).isPresent(), () -> {
            ModContainer c = ModList.get().getModContainerById(modId).orElseThrow();
            Minecraft.getInstance().setScreen(factory(modId).orElseThrow().createScreen(c, null));
        });
    }

    /** Just Enough Structures opens nothing from its key while the server keeps it to commands ({@code ClientState.isCommandOnly}). */
    static String jesBlocked() {
        try {
            return Boolean.TRUE.equals(Class.forName(JES_STATE).getMethod("isCommandOnly").invoke(null)) ? WHY + "jes_command_only" : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static final Supplier<Boolean> CHUNK_MAP = Suppliers.memoize(() -> {
        try {
            Class.forName(CHUNK_SCREEN).getConstructor(ChunkPos.class, UUID.class, int.class, int.class, int.class);
            Class.forName(WIDGET_SCREEN).getMethod("of", Class.forName(WIDGET));
            Class.forName(CHUNK_CONFIG).getField("canPlayersUseMap");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    });

    /** The chunk map round the player, as Chunk Loaders' key opens it: {@code WidgetScreen.of(new ChunkLoaderScreen(chunk, uuid, y, 15, 11))}. */
    static final Made CHUNK_LOADERS = new Made(CHUNK_MAP::get, unchecked(() -> {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            Object map = Class.forName(CHUNK_SCREEN).getConstructor(ChunkPos.class, UUID.class, int.class, int.class, int.class)
                    .newInstance(new ChunkPos(player.blockPosition()), player.getUUID(), player.blockPosition().getY(), 15, 11);
            Minecraft.getInstance().setScreen((Screen) Class.forName(WIDGET_SCREEN).getMethod("of", Class.forName(WIDGET)).invoke(null, map));
        }
    }));

    /** The server's {@code canPlayersUseMap} switch: off, the key only says so in chat. */
    static String chunkMapBlocked() {
        try {
            Object on = ((Supplier<?>) Class.forName(CHUNK_CONFIG).getField("canPlayersUseMap").get(null)).get();
            return Boolean.FALSE.equals(on) ? WHY + "chunkloaders_off" : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static final Supplier<Optional<Object>> WAYPOINT_MENU = Suppliers.memoize(() -> {
        try {
            Class.forName(XAERO_FUNCTION).getMethod("onPress");
            return Optional.ofNullable(Class.forName(XAERO_FUNCTIONS).getField("WAYPOINT_MENU").get(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            return Optional.empty();
        }
    });

    /** Xaero's waypoint menu: its key's own function ({@code MinimapKeyMappingFunctions.WAYPOINT_MENU.onPress()}), which checks the minimap allows it. */
    static final Made WAYPOINTS = new Made(() -> WAYPOINT_MENU.get().isPresent(),
            unchecked(() -> Class.forName(XAERO_FUNCTION).getMethod("onPress").invoke(WAYPOINT_MENU.get().orElseThrow())));

    /** Open Parties and Claims: Team Claims (the same mod id) has a tabbed hub that both its keys open, in place of the main and party screens' keys. */
    static boolean opacTeam() {
        try {
            Class.forName(OPAC_HUB, false, PackScreens.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** The Team Claims hub, as its keys open it: {@code HubTabs.openLast(mc, null, null)}. */
    static final Made OPAC_TEAM_HUB = new Made(PackScreens::opacTeam,
            unchecked(() -> Class.forName(OPAC_HUB).getMethod("openLast", Minecraft.class, Screen.class, Screen.class).invoke(null, Minecraft.getInstance(), null, null)));
}
