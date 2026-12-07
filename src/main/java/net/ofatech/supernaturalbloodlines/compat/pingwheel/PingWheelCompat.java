package net.ofatech.supernaturalbloodlines.compat.pingwheel;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Ping Wheel (MIT) with the players our mod hides (R643). A ping is drawn with the name and head of the player who made it (from the tab list) and follows the
 * entity it was made on. A ping whose author is drawn as a creature, is invisible or cloaked is drawn anonymous (no name, no head, the plain colour); a ping that
 * follows an invisible player is removed. Runs at the start of the GUI render, after Ping Wheel's world pass has updated the pings and before its overlay draws them.
 * Client only. This class names no Ping Wheel class (the event bus reads every method signature of a subscriber); {@link PingWheelWork} does, and is reached only
 * behind {@code isLoaded("pingwheel")}.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, value = Dist.CLIENT)
public final class PingWheelCompat {
    private PingWheelCompat() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGui(RenderGuiEvent.Pre e) {
        if (ModList.get().isLoaded("pingwheel")) {
            PingWheelWork.run();
        }
    }
}
