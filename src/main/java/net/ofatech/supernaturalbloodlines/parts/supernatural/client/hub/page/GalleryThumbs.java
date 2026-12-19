package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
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
        ThumbFraming frame = ThumbFraming.of(slot, choice.pieces().filter(list -> !list.isEmpty()).map(java.util.List::getFirst).orElse(""));
        boolean drake = form == Form.TRUE && choice.pieces().orElse(java.util.List.of()).stream()
                .anyMatch(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.DRAKE::contains);
        if (drake) {
            frame = switch (slot) {
                case HORNS -> new ThumbFraming(-60f, .69f, .52f);
                case EYES -> new ThumbFraming(-15f, .63f, .36f);
                case SPINES, TAIL -> new ThumbFraming(90f, .46f, 1.1f);
                default -> new ThumbFraming(-30f, .46f, 1.15f);
            };
        }
        boolean newt = choice.pieces().orElse(java.util.List.of()).stream().anyMatch(n -> !n.equals("dnewt_humanoid")
                && net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.ONE_FORM_PARTS.contains(n));
        if (newt) {
            frame = switch (slot) {
                case HORNS -> new ThumbFraming(-60f, .86f, .45f);
                case EYES -> new ThumbFraming(-10f, .8f, .28f);
                default -> new ThumbFraming(-35f, .49f, 1.1f);
            };
        }
        if (slot == Slot.BODY && choice.pieces().orElse(java.util.List.of()).contains("dnewt_humanoid")) {
            frame = ThumbFraming.BODY;
        }
        if (slot == Slot.HORNS && choice.pieces().orElse(java.util.List.of()).stream().anyMatch(n -> n.startsWith("milim_horn") || n.startsWith("gabiru_horn"))) {
            frame = ThumbFraming.TALL_HORN;
        }
        // Milim's shoulder gem is a few pixels on the outside of the upper arm: the shoulder, close and turned to it
        if (slot == Slot.AURA && choice.pieces().orElse(java.util.List.of()).stream().anyMatch(n -> n.startsWith("milim_gem"))) {
            frame = new ThumbFraming(-70f, .68f, .38f);
        }
        // Milim's tails hang behind the wings from the back: from the side, where the bands show
        if (slot == Slot.TAIL && choice.pieces().orElse(java.util.List.of()).stream().anyMatch(n -> n.startsWith("milim_tail"))) {
            frame = new ThumbFraming(100f, .42f, .9f);
        }
        // a wolf of ours is a long body over two blocks high: all of it in the tile, from the side and a little in front
        boolean wolf = slot == Slot.BODY && choice.pieces().orElse(java.util.List.of()).stream().anyMatch(n -> n.startsWith("wolf_"));
        if (wolf) {
            frame = new ThumbFraming(-55f, .5f, 1.25f);
        }
        LivingEntity shown = StudioHooks.bodyOf(p.getUUID()).orElse(p);
        float height = drake || wolf || newt ? 2.2f : shown.getBbHeight();
        int scale = frame.scale(y1 - y0, height);
        int footY = frame.footY((y0 + y1) / 2, scale, height);
        float yaw = frame.yaw();
        // the claws are the point of their tile: nothing is held over the hand
        net.minecraft.world.item.ItemStack main = p.getMainHandItem();
        net.minecraft.world.item.ItemStack off = p.getOffhandItem();
        boolean handsFree = slot.base() == Slot.CLAWS;
        if (handsFree) {
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        }
        try {
            // an Eyes tile is neutral (#1930): its design only, no colours and no Glow (flare) box
            SlotChoice shownChoice = slot == Slot.EYES ? net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.calm(choice).withTint(-1).withSclera(-1) : choice;
            PreviewOverride.thumb(p, form, slot, shownChoice, () -> PreviewPane.drawAt(g, x0, y0, x1, y1, (x0 + x1) / 2, footY, scale, yaw, p, false));
        } finally {
            if (handsFree) {
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, main);
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, off);
            }
        }
    }

    /**
     * Draws the wolf {@code form} wearing {@code look} inside the box: the whole body for a wolf's skin tile, the head for a wolf's eyes and for the human form's ears and
     * glow (the ears are small, so the head fills the tile). The human form shows the rank's colour on its eyes in its ears tiles and in a Glow tile that is On. False when
     * Werewolves' models cannot be built (the tile then shows its number).
     */
    public static boolean drawWolf(GuiGraphics g, int x0, int y0, int x1, int y1, AbstractClientPlayer p, String form, GalleryModel.WolfTab tab, LookPreset.Wolf look) {
        if (!ModList.get().isLoaded("werewolves")) {
            return false;
        }
        boolean human = "HUMAN".equals(form);
        ThumbFraming frame = human ? ThumbFraming.EARS : tab == GalleryModel.WolfTab.SKIN ? ThumbFraming.BODY : ThumbFraming.wolfHead(form);
        float height = WolfPreview.height(form);
        int scale = frame.scale(y1 - y0, height);
        int footY = frame.footY((y0 + y1) / 2, scale, height);
        boolean eyes = tab != GalleryModel.WolfTab.GLOW || look.glowing();
        return WolfPreview.draw(g, p, form, look, GalleryModel.furDrawn(tab, true, GalleryState.furNow(p, form)), eyes, x0, y0, x1, y1, (x0 + x1) / 2, footY, scale, frame.yaw());
    }

    /** The big picture of the Werewolves group: the form standing in the box, sized to fit it, turned to the dragged angle. */
    public static void drawWolfBig(GuiGraphics g, int x0, int y0, int x1, int y1, float yaw, AbstractClientPlayer p, String form, LookPreset.Wolf look, boolean humanEyes, GalleryModel.WolfTab tab) {
        if (!ModList.get().isLoaded("werewolves")) {
            return;
        }
        float size = Math.max(0.5f, Math.max(WolfPreview.height(form), WolfPreview.width(form)));
        int scale = Math.max(10, Math.min(120, (int) ((y1 - y0 - 24) / size)));
        WolfPreview.draw(g, p, form, look, GalleryModel.furDrawn(tab, GalleryState.shownWolf != null, GalleryState.furNow(p, form)), humanEyes, x0, y0, x1, y1, (x0 + x1) / 2, y1 - 12, scale, yaw);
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
