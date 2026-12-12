package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;

/** The recoloured fur texture of a player's wolf form, for Werewolves' renderers to draw ({@code WerewolfSkinMixin}); null when they chose no colour or it cannot be made. */
public final class WolfFurSkin {
    private WolfFurSkin() {
    }

    public static ResourceLocation of(AbstractClientPlayer player, String form) {
        try {
            int rgb = player.getData(AppearanceSaved.FUR).of(form);
            return rgb == WolfFur.UNSET ? null : WolfTextures.fur(form, rgb).orElse(null);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }
}
