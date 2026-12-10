package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.hud.BiteAction;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;

/**
 * Owner 2026-12-09: a hybrid who can feed sees Vampirism's fang crosshair on a creature in bite reach, filled red by how much blood it has left, as a
 * Vampirism vampire does (Vampirism draws it only for its own vampires). Uses Vampirism's own fang sprite. Client only; registered when Vampirism is loaded.
 */
public final class HybridBiteCrosshair {
    private static final ResourceLocation FANG = ResourceLocation.parse("vampirism:fang/fang");

    private HybridBiteCrosshair() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (!VanillaGuiLayers.CROSSHAIR.equals(e.getName())) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.player.isSpectator() || !mc.options.getCameraType().isFirstPerson()
                    || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target) || target.isInvisible()) {
                return;
            }
            if (BiteService.actionFor(mc.player) != BiteAction.HYBRID_FEED || mc.player.distanceTo(target) > HudConfig.biteReach()) {
                return;
            }
            float blood = VampirismBite.relative(target);
            if (blood <= 0f) {
                return;
            }
            draw(e.getGuiGraphics(), Math.max(0.2f, blood));
            e.setCanceled(true);
        });
    }

    /** Vampirism's own drawing: the fang at 70% white, then its lower part filled red by {@code fill}. */
    private static void draw(GuiGraphics g, float fill) {
        int x = g.guiWidth() / 2 - 8;
        int y = g.guiHeight() / 2 - 4;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, 0.7f);
        g.blitSprite(FANG, x, y, 16, 10);
        int h = (int) (10 * fill);
        RenderSystem.setShaderColor(1f, 0f, 0f, 0.8f);
        g.blitSprite(FANG, 16, 10, 0, 10 - h, x, y + 10 - h, 16, h);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }
}
