package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/** Opens another mod's screen by class name (the mod is optional): its public no-argument constructor, found once. Null when the class or constructor is missing. */
final class ForeignScreens {
    private static final Map<String, Optional<Constructor<?>>> FOUND = new ConcurrentHashMap<>();

    private ForeignScreens() {
    }

    @Nullable
    static Runnable opener(String mod, String className) {
        if (!net.neoforged.fml.ModList.get().isLoaded(mod)) {
            return null;
        }
        Constructor<?> c = FOUND.computeIfAbsent(className, ForeignScreens::find).orElse(null);
        if (c == null) {
            return null;
        }
        return () -> {
            try {
                Minecraft.getInstance().setScreen((Screen) c.newInstance());
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                // the other mod's screen failed to build: the hub stays open
            }
        };
    }

    private static Optional<Constructor<?>> find(String className) {
        try {
            Class<?> cls = Class.forName(className);
            return Screen.class.isAssignableFrom(cls) ? Optional.of(cls.getConstructor()) : Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return Optional.empty();
        }
    }
}
