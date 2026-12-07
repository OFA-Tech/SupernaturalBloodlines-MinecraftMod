package net.ofatech.supernaturalbloodlines.compat;

import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Registers the GameTests of the Burnt and Smouldered compat, each only when the mod it links is loaded. */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID)
public final class CompatGameTests {
    private CompatGameTests() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent e) {
        ModList mods = ModList.get();
        if (mods.isLoaded("enchanted")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.riteitems.RiteItemTagGameTests.class);
        }
        if (mods.isLoaded("enchanted") && mods.isLoaded("werewolves")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.silver.SilverGameTests.class);
        }
        if (mods.isLoaded("burnt")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.burnt.BurntGameTests.class);
        }
        if (mods.isLoaded("waystones")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.waystones.WaystonesGameTests.class);
            if (mods.isLoaded("vampirism")) {
                e.register(net.ofatech.supernaturalbloodlines.compat.waystones.WaystonesAshGameTests.class);
            }
        }
        if (mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.sun.SunDimensionGameTests.class);
        }
        if (mods.isLoaded("smouldered") && mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.smouldered.SmoulderedGameTests.class);
        }
        if (mods.isLoaded("sophisticatedbackpacks") && mods.isLoaded("sophisticatedcore") && mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksGameTests.class);
            if (mods.isLoaded("werewolves")) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksWerewolfGameTests.class);
            }
            if (mods.isLoaded("curios")) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksCuriosGameTests.class);
            }
            if (mods.isLoaded("accessories")) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksAccessoriesGameTests.class);
            }
        }
    }
}
