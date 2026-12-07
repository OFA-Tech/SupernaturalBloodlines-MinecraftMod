package net.ofatech.supernaturalbloodlines.restart;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.restart.gametest.RestartGameTests;

/** Registers the restart's GameTests; the classes that import a mod are named only after that mod is known to be loaded. */
final class RestartTests {
    private RestartTests() {
    }

    static void register(RegisterGameTestsEvent e, ModList mods) {
        e.register(RestartGameTests.class);
        if (mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.restart.gametest.RestartVampirismGameTests.class);
            if (mods.isLoaded("werewolves")) {
                e.register(net.ofatech.supernaturalbloodlines.restart.gametest.RestartWolvesGameTests.class);
            }
        }
        if (mods.isLoaded("tensura")) {
            e.register(net.ofatech.supernaturalbloodlines.restart.gametest.RestartTensuraGameTests.class);
        }
    }
}
