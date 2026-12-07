package net.ofatech.supernaturalbloodlines.compat.waystones;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Waystones (optional): a warp is refused in a boss fight, mid-rite and across a closed ash ring (R624). Names no Waystones class itself. */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class WaystonesCompat {
    private WaystonesCompat() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent e) {
        if (ModList.get().isLoaded("waystones")) {
            e.enqueueWork(WaystonesGuard::register);
        }
    }
}
