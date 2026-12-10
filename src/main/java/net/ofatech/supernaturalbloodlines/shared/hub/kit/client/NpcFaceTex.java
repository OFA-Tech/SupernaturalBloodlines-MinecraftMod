package net.ofatech.supernaturalbloodlines.shared.hub.kit.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Draws a boss portrait ({@code textures/gui/boss/<name>.png}, see {@code NpcFaces}) as a face in the hub. Each picture's size is read once (a resource pack may draw
 * it larger); one that cannot be read is left undrawn and the caller falls back to the player face. Client only.
 */
public final class NpcFaceTex {
    private record Tex(ResourceLocation id, int w, int h) {
    }

    private static final Map<String, Tex> TEXTURES = new HashMap<>();
    private static boolean registered;

    private NpcFaceTex() {
    }

    private static Tex tex(String name) {
        if (!registered) {
            registered = true;
            KitClient.onReload(TEXTURES::clear);
        }
        return TEXTURES.computeIfAbsent(name, n -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/boss/" + n + ".png");
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(id); NativeImage img = NativeImage.read(in)) {
                return new Tex(id, img.getWidth(), img.getHeight());
            } catch (IOException | RuntimeException unreadable) {
                SupernaturalBloodlines.LOGGER.warn("Could not read the boss portrait {} ({}): its face is the player face", id, unreadable.toString());
                return new Tex(id, 0, 0);
            }
        });
    }

    /** @return whether the portrait was drawn, whole, into the {@code size} square at ({@code x}, {@code y}) */
    public static boolean draw(GuiGraphics g, String name, int x, int y, int size) {
        Tex t = tex(name);
        if (t.w() <= 0 || t.h() <= 0) {
            return false;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(t.id(), x, y, size, size, 0f, 0f, t.w(), t.h(), t.w(), t.h());
        RenderSystem.disableBlend();
        return true;
    }
}
