package net.ofatech.supernaturalbloodlines.parts.hud.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.hud.OutputScroll;
import net.ofatech.supernaturalbloodlines.core.hud.SlotMode;
import net.ofatech.supernaturalbloodlines.parts.hud.client.tensura.TensuraOutput;

/**
 * The skill output key: while it is held the mouse wheel changes the output of the skill in the slot whose key is held, or else the last Tensura slot used, instead of
 * the hotbar. This replaces Tensura's own way (its slot key plus the wheel), which our slots lose because they cover Tensura's slot keys. Only Tensura's skills have an
 * output, so without Tensura the wheel is left alone.
 */
public final class OutputKey {
    /** How long a slot's output stands out after a scroll, in milliseconds. */
    static final long SHOWN_MS = 1500;
    private static final OutputScroll SCROLL = new OutputScroll();
    private static int lastUsed = -1;
    private static int scrolledSlot = -1;
    private static long scrolledAt;

    private OutputKey() {
    }

    public static void register() {
        if (!ModList.get().isLoaded("tensura")) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, OutputKey::onScroll);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            lastUsed = -1;
            scrolledSlot = -1;
            SCROLL.reset();
        });
    }

    /** A Tensura-mode slot key was pressed: the slot the output key turns when no slot key is held. */
    public static void used(int slot) {
        lastUsed = slot;
    }

    /** The slot that was scrolled within the last {@link #SHOWN_MS}, -1 for none. */
    public static int recentlyScrolled() {
        if (net.ofatech.supernaturalbloodlines.shared.hud.DevHud.on && net.ofatech.supernaturalbloodlines.shared.hud.DevHud.output == 2) {
            return 1; // the screenshots: the demo's Reflector was just scrolled
        }
        return scrolledSlot >= 0 && System.currentTimeMillis() - scrolledAt < SHOWN_MS ? scrolledSlot : -1;
    }

    private static void onScroll(InputEvent.MouseScrollingEvent e) {
        if (!ModList.get().isLoaded("tensura")) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !HudClientConfig.hudEnabled() || !HudInput.physicallyDown(mc, HudKeys.SKILL_OUTPUT)) {
            SCROLL.reset();
            return;
        }
        e.setCanceled(true); // the hotbar stays put while the key is held, even for a skill without an output
        int notches = SCROLL.take(e.getScrollDeltaY());
        if (notches == 0) {
            return;
        }
        // the slots hold Tensura's skills only in Tensura mode
        int slot = HudModeState.current().orElse(null) == SlotMode.TENSURA ? OutputScroll.target(heldSlot(mc), lastUsed) : -1;
        Component note = TensuraOutput.scroll(mc.player, slot, notches);
        if (note != null) {
            mc.player.displayClientMessage(note, true);
            return;
        }
        HudActivity.touch();
        scrolledSlot = slot;
        scrolledAt = System.currentTimeMillis();
    }

    private static int heldSlot(Minecraft mc) {
        for (int i = 0; i < HudKeys.SLOTS.length; i++) {
            if (HudInput.physicallyDown(mc, HudKeys.SLOTS[i])) {
                return i;
            }
        }
        return -1;
    }
}
