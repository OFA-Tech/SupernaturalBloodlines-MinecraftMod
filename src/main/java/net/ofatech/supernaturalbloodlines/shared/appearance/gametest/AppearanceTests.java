package net.ofatech.supernaturalbloodlines.shared.appearance.gametest;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Registers the GameTests of the Appearance Studio: the general ones in every set, the Vampirism and Werewolves ones only with the mod they link. */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID)
public final class AppearanceTests {
    private AppearanceTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent e) {
        ModList mods = ModList.get();
        e.register(AppearanceGameTests.class);
        e.register(AppearanceGalleryGameTests.class);
        if (mods.isLoaded("vampirism")) {
            e.register(AppearanceVampireGameTests.class);
        }
        if (mods.isLoaded("werewolves")) {
            e.register(AppearanceWolfGameTests.class);
        }
    }
}
