package net.ofatech.supernaturalbloodlines.parts.hud.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.hud.BloodSpotRule;

/**
 * A hybrid type's blood (its thirst, 0 to 20) as ten drops in vanilla's food bar spot (R544), for a game without Tensura (with Tensura {@code BloodInFoodSpot}
 * puts it in Tensura's food number instead). Vanilla's food layer is skipped, never removed, and the drops are drawn where its drumsticks stand, with the same
 * 9 px step; the food level itself is untouched and still fills and drains silently. Reads only our own data, so it links no other mod's class; registered when
 * Vampirism and Werewolves are both loaded and Tensura is not.
 */
public final class HybridBloodBar {
    private static final ResourceLocation FULL = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/blood_full.png");
    private static final ResourceLocation EMPTY = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/blood_empty.png");
    private static final int DROPS = 10;

    private static BloodSpotRule.Show show = BloodSpotRule.Show.VAMPIRISM_BAR;

    private HybridBloodBar() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            LocalPlayer p = Minecraft.getInstance().player;
            show = p == null ? BloodSpotRule.Show.VAMPIRISM_BAR
                    : BloodSpotRule.decide(false, true, true, BloodSpotRule.sourceOf(BloodlineAccess.get(p).species(), false, true), true);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> show = BloodSpotRule.Show.VAMPIRISM_BAR);
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!VanillaGuiLayers.FOOD_LEVEL.equals(e.getName()) || !show.hidesVanillaFood() || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) {
                return;
            }
            // a mount with its own hearts takes the food bar's place in vanilla; leave that to vanilla
            if (mc.player.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth()) {
                return;
            }
            e.setCanceled(true);
            draw(e.getGuiGraphics(), mc, BloodlineAccess.get(mc.player).thirst());
        });
    }

    private static void draw(GuiGraphics g, Minecraft mc, int blood) {
        int right = g.guiWidth() / 2 + 91;
        int top = g.guiHeight() - mc.gui.rightHeight;
        mc.gui.rightHeight += 10;
        int full = BloodSpotRule.fullDrops(blood);
        for (int i = 0; i < DROPS; i++) {
            int x = right - i * 8 - 9;
            g.blit(EMPTY, x, top, 0, 0, 9, 9, 9, 9);
            if (i < full) {
                g.blit(FULL, x, top, 0, 0, 9, 9, 9, 9);
            } else if (i == full && BloodSpotRule.halfDrop(blood)) {
                g.blit(FULL, x, top + 4, 0, 4, 9, 5, 9, 9);
            }
        }
    }
}
