package net.ofatech.supernaturalbloodlines.parts.enchantedcurses;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.curse.PlagueCurses;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest.EnchantedCursesPoppetGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest.EnchantedCursesSilverPoppetGameTests;
import net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest.PlagueCurseGameTests;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminSpecs;

/**
 * The curses and poppets that need Enchanted and nothing else: the Curses of Insanity and Susceptibility and the Sun and Silver poppets. The
 * Silver poppet needs Werewolves too, so it is registered only with it.
 */
public final class EnchantedCursesPart {
    private EnchantedCursesPart() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, EnchantedCursesConfig.SPEC, EnchantedCursesConfig.FILE);
        AdminSpecs.register(EnchantedCursesConfig.FILE, EnchantedCursesConfig.SPEC);
        PlagueCurses.register();
        PartItems.register(modBus);
        boolean werewolves = ModList.get().isLoaded("werewolves");
        modBus.addListener((RegisterGameTestsEvent e) -> {
            e.register(PlagueCurseGameTests.class);
            e.register(net.ofatech.supernaturalbloodlines.parts.enchantedcurses.gametest.NecromancerCurseGameTests.class);
            if (ModList.get().isLoaded("vampirism")) {
                e.register(EnchantedCursesPoppetGameTests.class);
            }
            if (werewolves) {
                e.register(EnchantedCursesSilverPoppetGameTests.class);
            }
        });
        SupernaturalBloodlines.LOGGER.info("EnchantedCursesPart enabled");
    }
}
