package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Does what another mod's key does without the key being bound: it finds the key mapping by its id and presses it for one tick (a click and a held state),
 * the way the game's own key handling would, so the mod's own handler runs as it always did. Used by the Other mods page and the wheel's context entries for the
 * keys we hide. A screen opened by the key needs no screen to be open, so a caller that is on a screen closes it first and presses on the next tick.
 */
public final class KeyPress {
    private static Field clickCount;
    private static boolean probed;
    private static final List<KeyMapping> HELD = new ArrayList<>();
    private static boolean registered;

    private KeyPress() {
    }

    /** The key mapping with this id, if the mod is there. */
    public static Optional<KeyMapping> find(String keyId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return Optional.empty();
        }
        for (KeyMapping km : mc.options.keyMappings) {
            if (km.getName().equals(keyId)) {
                return Optional.of(km);
            }
        }
        return Optional.empty();
    }

    /** Whether the click count of a key mapping can be reached: without it a press cannot be made. */
    public static boolean usable() {
        return field() != null;
    }

    private static synchronized Field field() {
        if (!probed) {
            probed = true;
            try {
                clickCount = KeyMapping.class.getDeclaredField("clickCount");
                clickCount.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Key press: the click count of a key could not be reached ({}); the buttons that press a hidden key stay off", e.toString());
                clickCount = null;
            }
        }
        return clickCount;
    }

    /** Presses the key once. False when there is no such key or the press could not be made. */
    public static boolean press(String keyId) {
        Optional<KeyMapping> km = find(keyId);
        Field f = field();
        if (km.isEmpty() || f == null) {
            return false;
        }
        try {
            f.setInt(km.get(), f.getInt(km.get()) + 1);
            km.get().setDown(true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Key press of {} failed: {}", keyId, e.toString());
            return false;
        }
        synchronized (HELD) {
            HELD.add(km.get());
            if (!registered) {
                registered = true;
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> release());
            }
        }
        return true;
    }

    private static void release() {
        synchronized (HELD) {
            // one full tick has passed since the press: the mod's handler has read the click
            if (!HELD.isEmpty()) {
                HELD.forEach(k -> k.setDown(false));
                HELD.clear();
            }
        }
    }
}
