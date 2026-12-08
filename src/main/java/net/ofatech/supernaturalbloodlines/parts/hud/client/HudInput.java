package net.ofatech.supernaturalbloodlines.parts.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.ofatech.supernaturalbloodlines.parts.hud.net.TriggerActionPayload;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.hud.Loadout;
import net.ofatech.supernaturalbloodlines.core.hud.ModeKeyRule;
import net.ofatech.supernaturalbloodlines.core.hud.SlotMode;
import net.ofatech.supernaturalbloodlines.core.wheel.SageLink;
import net.ofatech.supernaturalbloodlines.parts.hud.client.tensura.RaceSlot;
import net.ofatech.supernaturalbloodlines.parts.hud.client.tensura.TensuraInput;
import org.lwjgl.glfw.GLFW;

/**
 * The six slot keys and the mode key. A slot key is not read through {@code KeyMapping.isDown()}: NeoForge only fires a mapping whose modifier matches
 * the modifiers held, so a plain R mapping would be silent while Alt is held, and Alt + slot key is how Tensura changes a skill's mode. Instead the raw
 * key events are noted (so a tap shorter than a tick is not lost) and acted on in the next client tick, in order. A mapping bound with its own modifier
 * still needs it held; NONE means no Ctrl or Shift (Alt is allowed: it is Tensura's mode change; Ctrl + Z must never fire a slot, see {@link #slotAllowed}). Only while a world is open with no screen. A key that is held when a screen opens is released at once,
 * and one still held when the screen closes needs a fresh press; a press in the tick a screen closed is ignored too (a slot key that is also the inventory key,
 * or another screen's close key, must not fire as the screen goes). With no connection (the world is closing) nothing is sent and the held state is dropped. Press and release go to the source of the mode the key was pressed in ({@link HudModeState}).
 */
public final class HudInput {
    private static final boolean[] DOWN = new boolean[Loadout.SLOTS];
    private static final boolean[] PENDING_PRESS = new boolean[Loadout.SLOTS];
    private static final boolean[] PENDING_RELEASE = new boolean[Loadout.SLOTS];
    /** The mode each held key was pressed in, so its release goes to the same source even if the mode was toggled meanwhile. */
    private static final SlotMode[] PRESSED_IN = new SlotMode[Loadout.SLOTS];
    /** Tensura-mode slots whose press went to the race ability, so their release goes there too even if the Loadout changed meanwhile. */
    private static final boolean[] RACE_DOWN = new boolean[Loadout.SLOTS];
    /** A screen was open at the end of the last tick. */
    private static boolean screenWasOpen;

    private HudInput() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> reset());
        NeoForge.EVENT_BUS.addListener((InputEvent.Key e) -> note(InputConstants.Type.KEYSYM, e.getKey(), e.getAction()));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseButton.Pre e) -> note(InputConstants.Type.MOUSE, e.getButton(), e.getAction()));
    }

    private static void note(InputConstants.Type type, int code, int action) {
        if (action == GLFW.GLFW_REPEAT) {
            return;
        }
        for (int i = 0; i < DOWN.length; i++) {
            InputConstants.Key key = HudKeys.SLOTS[i].getKey();
            if (key.getType() != type || key.getValue() != code) {
                continue;
            }
            if (action == GLFW.GLFW_PRESS) {
                // a key held over a screen needs a fresh press: events only come for presses, and a screen swallows its own
                PENDING_PRESS[i] = Minecraft.getInstance().screen == null && !screenWasOpen && modifierHeld(HudKeys.SLOTS[i].getKeyModifier())
                    && slotAllowed(Screen.hasControlDown(), Screen.hasShiftDown(), modeKeyHeld());
            } else {
                PENDING_RELEASE[i] = true;
            }
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.getConnection() == null) {
            reset();
            return;
        }
        boolean live = HudClientConfig.hudEnabled() && p != null && mc.screen == null && mc.getOverlay() == null;
        // the mode key's physical state is followed every tick, screen or not, so closing a screen while it is held is not a press
        KeyMapping mode = HudKeys.HUD_MODE;
        boolean capsDown = physicallyDown(mc, mode);
        if (live) {
            while (HudKeys.HUD_MODE.consumeClick()) {
                HudModeState.toggle();
            }
            // a plain mapping does not fire while Alt, Ctrl or Shift is held (NeoForge looks up the held modifier's mappings): a Caps press with one held still switches
            if (modePressedWithModifier(mode.getKeyModifier() != KeyModifier.NONE, capsDown, capsWasDown, Screen.hasAltDown() || Screen.hasControlDown() || Screen.hasShiftDown())) {
                HudModeState.toggle();
            }
        }
        capsWasDown = capsDown;
        for (int i = 0; i < DOWN.length; i++) {
            boolean press = PENDING_PRESS[i];
            boolean release = PENDING_RELEASE[i];
            PENDING_PRESS[i] = false;
            PENDING_RELEASE[i] = false;
            if (press && live) {
                if (DOWN[i]) {
                    end(i); // a press with the previous one never released (the release event was lost): close it first
                }
                DOWN[i] = true;
                PRESSED_IN[i] = HudModeState.current().orElse(null);
                press(p, i, PRESSED_IN[i]);
            }
            // the release of a key we pressed: its event, or the key is up or the keys went dead (a screen opened, the HUD was switched off)
            if (DOWN[i] && (release || !live || !physicallyDown(mc, HudKeys.SLOTS[i]))) {
                end(i);
            }
        }
        screenWasOpen = mc.screen != null;
    }


    /** Drops everything held and pending without sending a thing (the connection is gone or going). */
    public static void reset() {
        for (int i = 0; i < DOWN.length; i++) {
            DOWN[i] = false;
            PENDING_PRESS[i] = false;
            PENDING_RELEASE[i] = false;
            PRESSED_IN[i] = null;
            RACE_DOWN[i] = false;
        }
        screenWasOpen = false;
        SageSlots.reset();
        HybridLeapGuard.reset();
        if (net.neoforged.fml.ModList.get().isLoaded("tensura")) {
            TensuraInput.reset();
        }
    }

    private static void end(int slot) {
        DOWN[slot] = false;
        release(slot, PRESSED_IN[slot]);
        PRESSED_IN[slot] = null;
    }
    private static void press(LocalPlayer p, int slot, SlotMode mode) {
        HudActivity.touch();
        if (mode == SlotMode.TENSURA) {
            if (RaceSlot.pinned(slot)) {
                // the race ability is no skill: a Loadout slot holds it, and the server starts it the way Tensura's race key does (down starts, up ends)
                if (!modeKeyHeld()) {
                    RACE_DOWN[slot] = true;
                    HudSend.send(new TriggerActionPayload(slot, -1, false));
                }
            } else {
                TensuraInput.press(p, slot);
            }
        } else if (mode != null && mode.offersBite()) {
            var id = ClientLoadout.loadout().get(slot);
            if (id.isPresent() && SageLink.isAction(id.get())) {
                SageSlots.press(slot, id.get()); // Great Sage runs on the client: no packet
            } else if (id.isPresent()) {
                if (Loadout.BITE.equals(id.get())) {
                    BiteView.pressed();
                }
                Entity looked = Minecraft.getInstance().crosshairPickEntity;
                if (net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions.HYBRID_LEAP.equals(id.get())) {
                    // the game's own pick stops at 3 blocks: the leap aims as far as it reaches, and arms the guard the sprint-leap shares
                    looked = LeapAim.pick(p);
                    HybridLeapGuard.thrown(p.level().getGameTime());
                }
                HudSend.send(new TriggerActionPayload(slot, looked == null ? -1 : looked.getId(), false));
            }
        }
    }

    private static void release(int slot, SlotMode mode) {
        if (mode == SlotMode.TENSURA) {
            if (RACE_DOWN[slot]) {
                RACE_DOWN[slot] = false;
                HudSend.send(new TriggerActionPayload(slot, -1, true));
            } else {
                TensuraInput.release(slot);
            }
        } else if (mode == SlotMode.SUPERNATURAL && ClientLoadout.loadout().get(slot).isPresent()) {
            if (SageLink.isAction(ClientLoadout.loadout().get(slot).get())) {
                SageSlots.release(slot);
            } else {
                HudSend.send(new TriggerActionPayload(slot, -1, true));
            }
        }
    }

    /**
     * A slot key fires with no modifier or while the player's mode key is held (Alt by default: Alt + a slot key is Tensura's mode change, Alt + Shift + a slot key
     * changes it back); Ctrl and Shift on their own are other shortcuts' (Ctrl + Z), so the slot ignores them.
     */
    static boolean slotAllowed(boolean ctrl, boolean shift, boolean modeKeyHeld) {
        return ModeKeyRule.slotAllowed(ctrl, shift, modeKeyHeld);
    }

    /** Only Tensura has modes to change: without it a held Alt is not a mode key and Shift keeps being ignored. */
    private static boolean modeKeyHeld() {
        return net.neoforged.fml.ModList.get().isLoaded("tensura") && ModeKey.anyHeld();
    }

    private static boolean modifierHeld(net.neoforged.neoforge.client.settings.KeyModifier m) {
        return switch (m) {
            case CONTROL -> Screen.hasControlDown();
            case SHIFT -> Screen.hasShiftDown();
            case ALT -> Screen.hasAltDown();
            default -> true;
        };
    }

    private static boolean capsWasDown;

    /**
     * Whether the mode key was pressed this tick although the game's own key mapping stayed silent. NeoForge fires a plain mapping only while no Alt, Ctrl or Shift
     * is held, so a press with one of them down is read from the key's physical state: it counts on the tick the key goes down (not while it stays down, and not
     * for a key that was already down when a screen closed), and only if the mapping has no modifier of its own.
     *
     * @param mappingHasModifier the {@code hud_mode} mapping is bound with its own modifier (it then fires by itself)
     * @param down               the key is down now
     * @param wasDown            it was down on the previous tick
     * @param modifierHeld       Alt, Ctrl or Shift is held
     */
    static boolean modePressedWithModifier(boolean mappingHasModifier, boolean down, boolean wasDown, boolean modifierHeld) {
        return !mappingHasModifier && down && !wasDown && modifierHeld;
    }

    static boolean physicallyDown(Minecraft mc, KeyMapping km) {
        InputConstants.Key key = km.getKey();
        if (key.equals(InputConstants.UNKNOWN) || !modifierHeld(km.getKeyModifier())) {
            return false;
        }
        long window = mc.getWindow().getWindow();
        return key.getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS
                : InputConstants.isKeyDown(window, key.getValue());
    }
}
