package net.ofatech.supernaturalbloodlines.parts.supernatural.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.hud.BloodSpotRule;
import net.ofatech.supernaturalbloodlines.core.witch.WitchView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.witch.WitchMagicService;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;

/**
 * R781: ten orbs above the food bar for a witch type with the spells on: her mana (blue), or a siphoner's or heretic's siphon meter (purple). Not drawn with Tensura,
 * whose own bars show the magicule. Also (R786) hides the name above a player that Deep Mist hides: an invisible player under the fog's quiet effect.
 */
public final class WitchBar {
    private static final ResourceLocation MANA_FULL = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/mana_full.png");
    private static final ResourceLocation MANA_EMPTY = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/mana_empty.png");
    private static final ResourceLocation SIPHON_FULL = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/siphon_full.png");
    private static final ResourceLocation SIPHON_EMPTY = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/siphon_empty.png");
    private static final int ORBS = 10;
    private static boolean installed;

    private WitchBar() {
    }

    public static void register() {
        if (installed) {
            return;
        }
        installed = true;
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Post e) -> {
            if (!VanillaGuiLayers.FOOD_LEVEL.equals(e.getName())) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            if (p == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || WitchPurse.get() != null || !BloodlineAccess.get(p).species().witchType()) {
                return;
            }
            if (p.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) {
                return;
            }
            boolean siphon = WitchMagicService.siphonKind(p);
            double fraction = siphon ? siphonFraction(p) : manaFraction(p);
            if (fraction < 0.0) {
                return;
            }
            draw(e.getGuiGraphics(), mc, fraction, siphon ? SIPHON_FULL : MANA_FULL, siphon ? SIPHON_EMPTY : MANA_EMPTY);
        });
        NeoForge.EVENT_BUS.addListener((RenderNameTagEvent e) -> {
            if (e.getEntity() instanceof Player p && p.isInvisible() && p.getEffect(MobEffects.INVISIBILITY) != null && p.getEffect(MobEffects.INVISIBILITY).isAmbient()) {
                e.setCanRender(TriState.FALSE);
            }
        });
    }

    /** -1 when there is nothing to show (the server has not said, or the spells are off). */
    static double manaFraction(Player p) {
        double max = WitchView.max();
        return max <= 0.0 ? -1.0 : Math.max(0.0, Math.min(1.0, WitchMagicService.get(p).mana() / max));
    }

    static double siphonFraction(Player p) {
        double cap = LadderQuery.value(p, "S-SIP-1", "cap", 1000);
        return cap <= 0 ? -1.0 : Math.max(0.0, Math.min(1.0, BloodlineAccess.get(p).siphonedPower() / cap));
    }

    private static void draw(GuiGraphics g, Minecraft mc, double fraction, ResourceLocation full, ResourceLocation empty) {
        int right = g.guiWidth() / 2 + 91;
        int top = g.guiHeight() - mc.gui.rightHeight;
        mc.gui.rightHeight += 10;
        int whole = BloodSpotRule.fullDrops((int) Math.round(fraction * 20));
        boolean half = BloodSpotRule.halfDrop((int) Math.round(fraction * 20));
        for (int i = 0; i < ORBS; i++) {
            int x = right - i * 8 - 9;
            g.blit(empty, x, top, 0, 0, 9, 9, 9, 9);
            if (i < whole) {
                g.blit(full, x, top, 0, 0, 9, 9, 9, 9);
            } else if (i == whole && half) {
                g.blit(full, x, top + 4, 0, 4, 9, 5, 9, 9);
            }
        }
    }
}
