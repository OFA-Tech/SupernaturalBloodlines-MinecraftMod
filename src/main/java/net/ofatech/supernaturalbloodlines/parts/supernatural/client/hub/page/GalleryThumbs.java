package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.PreviewPane;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;

/** A variant tile's picture: the player wearing that tile's choice, framed on the slot's part of the body and cut at the tile. Nothing is saved or sent. */
public final class GalleryThumbs {
    private GalleryThumbs() {
    }

    /** Draws {@code p} inside ({@code x0..x1}, {@code y0..y1}) as if {@code choice} were set for {@code slot} of {@code form}. Without armour. */
    public static void draw(GuiGraphics g, int x0, int y0, int x1, int y1, Player p, Form form, Slot slot, SlotChoice choice) {
        ThumbFraming frame = ThumbFraming.of(slot);
        LivingEntity shown = StudioHooks.bodyOf(p.getUUID()).orElse(p);
        float height = shown.getBbHeight();
        int scale = frame.scale(y1 - y0, height);
        int footY = frame.footY((y0 + y1) / 2, scale, height);
        PreviewOverride.thumb(p, form, slot, choice, () -> PreviewPane.drawAt(g, x0, y0, x1, y1, (x0 + x1) / 2, footY, scale, frame.yaw(), p, false));
    }

    /** Draws {@code p}'s face inside the box wearing these Vampirism fangs, eyes and glow (fitted to their skin by the race-forms draw). Without armour. */
    public static void drawVampire(GuiGraphics g, int x0, int y0, int x1, int y1, Player p, LookPreset.Vampire look) {
        ThumbFraming frame = ThumbFraming.FACE;
        LivingEntity shown = StudioHooks.bodyOf(p.getUUID()).orElse(p);
        float height = shown.getBbHeight();
        int scale = frame.scale(y1 - y0, height);
        int footY = frame.footY((y0 + y1) / 2, scale, height);
        PreviewOverride.thumbVampire(p, look, () -> PreviewPane.drawAt(g, x0, y0, x1, y1, (x0 + x1) / 2, footY, scale, frame.yaw(), p, false));
    }
}
