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
        // the ash and jar tests use the artifacts part's blocks and items, which are not registered when it is off
        boolean artifacts = net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("artifacts");
        // the drink itself names no Book of Dragons class, so it is checked in every set
        e.register(net.ofatech.supernaturalbloodlines.compat.bookofdragons.DragonBloodGameTests.class);
        if (mods.isLoaded("create_vampirism") && mods.isLoaded("create") && mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.bloodaddons.BloodAddonGameTests.class);
            // the species part runs the hybrid blood these tests eat for
            if (mods.isLoaded("werewolves") && mods.isLoaded("tensura") && net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled(net.ofatech.supernaturalbloodlines.core.Part.SPECIES.configKey())) {
                e.register(net.ofatech.supernaturalbloodlines.compat.bloodaddons.RawFoodGameTests.class);
            }
        }
        if (mods.isLoaded("vampirism") && mods.isLoaded("werewolves") && mods.isLoaded("tensura")
                && net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled(net.ofatech.supernaturalbloodlines.core.Part.SPECIES.configKey())) {
            e.register(net.ofatech.supernaturalbloodlines.compat.bloodaddons.PackFoodGameTests.class);
        }
        if (mods.isLoaded("enchanted")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.riteitems.RiteItemTagGameTests.class);
        }
        if (mods.isLoaded("enchanted") && mods.isLoaded("werewolves")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.silver.SilverGameTests.class);
        }
        if (mods.isLoaded("burnt")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.burnt.BurntGameTests.class);
        }
        if (mods.isLoaded("burnt_additions") && mods.isLoaded("tensura")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.burnt.BlackFireSpreadGameTests.class);
        }
        if (mods.isLoaded("waystones")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.waystones.WaystonesGameTests.class);
            if (mods.isLoaded("vampirism") && artifacts) {
                e.register(net.ofatech.supernaturalbloodlines.compat.waystones.WaystonesAshGameTests.class);
            }
        }
        if (mods.isLoaded("swordblockingmechanics")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.swordblocking.SwordBlockingGameTests.class);
        }
        if (mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.sun.SunDimensionGameTests.class);
        }
        if (mods.isLoaded("smouldered") && mods.isLoaded("vampirism")) {
            e.register(net.ofatech.supernaturalbloodlines.compat.smouldered.SmoulderedGameTests.class);
        }
        if (mods.isLoaded("sophisticatedbackpacks") && mods.isLoaded("sophisticatedcore") && mods.isLoaded("vampirism")) {
            if (artifacts) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksGameTests.class);
            }
            if (mods.isLoaded("werewolves")) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksWerewolfGameTests.class);
            }
            if (mods.isLoaded("curios") && artifacts) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksCuriosGameTests.class);
            }
            if (mods.isLoaded("accessories") && artifacts) {
                e.register(net.ofatech.supernaturalbloodlines.compat.backpacks.BackpacksAccessoriesGameTests.class);
            }
        }
    }
}
