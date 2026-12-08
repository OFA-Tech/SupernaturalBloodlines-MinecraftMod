package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.hud.Loadout;
import net.ofatech.supernaturalbloodlines.core.hud.SlotView;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerKind;
import net.ofatech.supernaturalbloodlines.core.wheel.SageLink;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.GreatSageProvider;

/**
 * Great Sage's actions in a Loadout slot. The slot is saved with the loadout like any action (the server only keeps the id), but Great Sage runs on the client, so a press
 * runs it here through {@link GreatSageProvider} and sends nothing: Magic Sense and Assess toggle on the press, Scan is held until the key is up, Thought Acceleration and the
 * menu are one press. No link to Great Sage's classes: they are reached by reflection there. Client only.
 */
public final class SageSlots {
    public static final String GREY_MISSING = "supernaturalbloodlines.hud.slot.action_missing";
    public static final String GREY_LOCKED = "supernaturalbloodlines.hud.slot.locked";

    /** The held action each slot started (the scan), so its release matches even if the loadout changed meanwhile. */
    private static final ResourceLocation[] HELD = new ResourceLocation[Loadout.SLOTS];

    private SageSlots() {
    }

    public static void press(int slot, ResourceLocation id) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !GreatSageProvider.canRun(p)) {
            return;
        }
        if (GreatSageProvider.run(id, false) && SageLink.kind(id) == PowerKind.HELD) {
            HELD[slot] = id;
        }
    }

    public static void release(int slot) {
        ResourceLocation id = HELD[slot];
        HELD[slot] = null;
        if (id != null) {
            GreatSageProvider.run(id, true);
        }
    }

    /** The connection is gone: what was held is forgotten (Great Sage's own scan ends with its world). */
    public static void reset() {
        Arrays.fill(HELD, null);
    }

    /** What the slot shows: our icon for the action, on while its toggle is on, greyed when Great Sage is missing or does not let this player use it. */
    public static SlotView view(LocalPlayer p, ResourceLocation id, String key) {
        String name = net.minecraft.network.chat.Component.translatable("supernaturalbloodlines.wheel.greatsage." + id.getPath()).getString();
        String grey = !GreatSageProvider.available() ? GREY_MISSING : GreatSageProvider.canRun(p) ? null : GREY_LOCKED;
        String descKey = "supernaturalbloodlines.wheel.greatsage." + id.getPath() + ".desc";
        return new SlotView(GreatSageProvider.iconOf(id), key, 0f, 0, GreatSageProvider.active(id), grey, name, null)
                .withDescription(I18n.exists(descKey) ? I18n.get(descKey) : null).withKind(SageLink.kind(id));
    }
}
