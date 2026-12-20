package net.ofatech.supernaturalbloodlines.parts.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.ForgematicaClashes;

/**
 * Turns off Forgematica's main menu hotkey and its hotkeys that clash with a bound key mapping, each time MaFgLib has loaded litematica.json: at the
 * first client tick (it loads at the end of Minecraft's constructor) and after each world join (it loads again there). Through MaFgLib's own {@code setValueFromString("")}, never by writing the file;
 * MaFgLib saves the empty binds on quit, and a restored file is turned off again at the next start. Reflection only: Forgematica is optional.
 */
final class ForgematicaHotkeys {
    static final String LITEMATICA = "fi.dy.masa.litematica.config.Hotkeys";
    static final String PRINTER = "me.aleksilassila.litematica.printer.config.Hotkeys";
    private static boolean done;

    private ForgematicaHotkeys() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (done) {
                return;
            }
            done = true;
            ClassLoader l = ForgematicaHotkeys.class.getClassLoader();
            try {
                apply(l);
                // MaFgLib loads litematica.json again on each world join (WorldLoadHandler.onWorldLoadPost), before it calls its post listeners
                Class<?> listener = Class.forName("fi.dy.masa.malilib.interfaces.IWorldLoadListener", true, l);
                Object proxy = Proxy.newProxyInstance(l, new Class<?>[] {listener}, (p, m, a) -> switch (m.getName()) {
                    case "onWorldLoadPost" -> {
                        apply(l);
                        yield null;
                    }
                    case "equals" -> p == a[0];
                    case "hashCode" -> System.identityHashCode(p);
                    case "toString" -> "supernaturalbloodlines: Forgematica hotkeys";
                    default -> InvocationHandler.invokeDefault(p, m, a);
                });
                Object worlds = Class.forName("fi.dy.masa.malilib.event.WorldLoadHandler", true, l).getMethod("getInstance").invoke(null);
                worlds.getClass().getMethod("registerWorldLoadPostHandler", listener).invoke(worlds, proxy);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                SupernaturalBloodlines.LOGGER.warn("Forgematica: could not turn off its clashing hotkeys; they stay as they are", ex);
            }
        });
    }

    private static void apply(ClassLoader l) {
        try {
            Set<String> bound = new HashSet<>();
            for (KeyMapping m : Minecraft.getInstance().options.keyMappings) {
                if (!m.isUnbound()) {
                    bound.add(m.getKey().getName());
                }
            }
            List<String> off = turnOff(l, bound);
            if (!off.isEmpty()) {
                Object manager = Class.forName("fi.dy.masa.malilib.event.InputEventHandler", true, l).getMethod("getKeybindManager").invoke(null);
                manager.getClass().getMethod("updateUsedKeys").invoke(manager);
                SupernaturalBloodlines.LOGGER.info("Forgematica: turned off the hotkeys {} (main menu, and clashes with bound keys)", off);
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            SupernaturalBloodlines.LOGGER.warn("Forgematica: could not turn off its clashing hotkeys; they stay as they are", ex);
        }
    }

    /** Forgematica's hotkeys and, with the printer, its two. */
    static List<Object> all(ClassLoader l) throws ReflectiveOperationException {
        List<Object> hotkeys = new ArrayList<>((List<?>) Class.forName(LITEMATICA, true, l).getField("HOTKEY_LIST").get(null));
        try {
            // the printer's list is Forgematica's plus its own two
            for (Object h : (List<?>) Class.forName(PRINTER, true, l).getMethod("getHotkeyList").invoke(null)) {
                if (hotkeys.stream().noneMatch(o -> o == h)) {
                    hotkeys.add(h);
                }
            }
        } catch (ClassNotFoundException noPrinter) {
            // the printer is optional
        }
        return hotkeys;
    }

    /** Clears each hotkey {@link ForgematicaClashes} turns off, given the bound keys' names; returns their names. */
    @SuppressWarnings("unchecked")
    static List<String> turnOff(ClassLoader l, Set<String> bound) throws ReflectiveOperationException {
        List<String> off = new ArrayList<>();
        for (Object h : all(l)) {
            String name = (String) h.getClass().getMethod("getName").invoke(h);
            Object keybind = h.getClass().getMethod("getKeybind").invoke(h);
            List<Integer> keys = (List<Integer>) keybind.getClass().getMethod("getKeys").invoke(keybind);
            // MaFgLib stores a mouse button as its button number minus 100
            List<String> names = keys.stream().map(k -> k < 0 ? "key.mouse." + (k + 100) : InputConstants.Type.KEYSYM.getOrCreate(k).getName()).toList();
            if (ForgematicaClashes.turnOff(name, names, bound)) {
                h.getClass().getMethod("setValueFromString", String.class).invoke(h, "");
                off.add(name);
            }
        }
        return off;
    }
}
