package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import org.junit.jupiter.api.Test;

/** The two things {@link InfinityWheel} reads of his real jar: a public no-argument {@code WheelScreen} that is a Screen, and the static {@code WheelKeys.WHEEL} key mapping. Skipped without the jar. */
class InfinityWheelJarTest {
    private static final String ROOT = "com.infinitystones.tensura.client.wheel.";

    @Test
    void hisWheelScreenAndKeyAreTheShapeWeOpen() throws Exception {
        File jar = InfinityJar.get();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar.toURI().toURL()}, getClass().getClassLoader())) {
            Class<?> screen = Class.forName(ROOT + "WheelScreen", false, loader);
            assertTrue(Screen.class.isAssignableFrom(screen), "WheelScreen is a Screen");
            assertTrue(Modifier.isPublic(screen.getConstructor().getModifiers()), "a public no-argument constructor");
            Field key = Class.forName(ROOT + "WheelKeys", false, loader).getField("WHEEL");
            assertTrue(Modifier.isStatic(key.getModifiers()));
            assertEquals(KeyMapping.class, key.getType());
        }
    }
}
