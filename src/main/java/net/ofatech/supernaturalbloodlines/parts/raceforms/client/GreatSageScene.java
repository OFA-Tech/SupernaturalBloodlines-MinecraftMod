package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.client.gui.screens.Screen;

/**
 * The Great Sage mod's race carousel ({@code dev.dedek.greatsage.client.ReincarnationScene}, 0.0.7.1) replaces Tensura's race screen with a plain screen of its
 * own, so the race on show can only be read from it by reflection: its scroll position and the race it has in front. Every read is optional; when the mod is
 * absent, another version, or the carousel is not on show, the answer is empty and nothing is drawn.
 */
final class GreatSageScene {
    private static final String SCENE = "dev.dedek.greatsage.client.ReincarnationScene";

    /** @param position the carousel's scroll position, in races */
    record Carousel(float position, int selected) {
    }

    private static Field act;
    private static Field carousel;
    private static Field glitch;
    private static Field position;
    private static Method selected;
    private static Method empty;
    private static Method glitching;
    private static Class<?> bound;

    private GreatSageScene() {
    }

    static boolean is(Screen screen) {
        return screen != null && screen.getClass().getName().equals(SCENE);
    }

    /** The carousel while its race cards are on show (not the dialogue acts, not the glitch), else empty. */
    static synchronized Optional<Carousel> read(Screen scene) throws ReflectiveOperationException {
        bind(scene.getClass());
        if (!"RACES".equals(((Enum<?>) act.get(scene)).name())) {
            return Optional.empty();
        }
        Object race = carousel.get(scene);
        if ((boolean) empty.invoke(race) || (boolean) glitching.invoke(glitch.get(scene))) {
            return Optional.empty();
        }
        return Optional.of(new Carousel(position.getFloat(race), (int) selected.invoke(race)));
    }

    private static void bind(Class<?> type) throws ReflectiveOperationException {
        if (bound == type) {
            return;
        }
        act = open(type.getDeclaredField("act"));
        carousel = open(type.getDeclaredField("carousel"));
        glitch = open(type.getDeclaredField("glitch"));
        Class<?> race = carousel.getType();
        position = open(race.getDeclaredField("position"));
        selected = open(race.getDeclaredMethod("selected"));
        empty = open(race.getDeclaredMethod("empty"));
        glitching = open(glitch.getType().getDeclaredMethod("on"));
        bound = type;
    }

    private static <T extends java.lang.reflect.AccessibleObject> T open(T member) {
        member.setAccessible(true);
        return member;
    }
}
