package net.ofatech.supernaturalbloodlines.shared.hub.kit.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;

/**
 * The Guide's creature models (design doc §8.3): one screen copy per entity id, made on the client level by registry id, so no optional mod's class is named.
 * Dropped when the level changes and on logout. A type that throws when made or on its first draw is kept as empty and logged once; the caller then draws
 * its icon instead. Development only: {@code -Dsupernaturalbloodlines.devshots.bestiaryfail=<id>} (with the dev shots on) makes that id fail, for the shot
 * of the fallback.
 */
public final class BestiaryModels {
    public static final String FAIL_PROPERTY = "supernaturalbloodlines.devshots.bestiaryfail";
    private static final Map<String, Optional<LivingEntity>> MODELS = new HashMap<>();
    private static final Set<String> LOGGED = new HashSet<>();
    private static Level level;

    private BestiaryModels() {
    }

    /** The model of {@code id} on the current level, empty without a level or when it cannot be made. */
    public static Optional<LivingEntity> get(String id) {
        Level now = Minecraft.getInstance().level;
        if (now != level) {
            MODELS.clear();
            level = now;
        }
        return now == null ? Optional.empty() : MODELS.computeIfAbsent(id, BestiaryModels::create);
    }

    public static void clear() {
        MODELS.clear();
        level = null;
    }

    private static Optional<LivingEntity> create(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
            return Optional.empty();
        }
        try {
            if (System.getProperty("supernaturalbloodlines.devshots") != null && id.equals(System.getProperty(FAIL_PROPERTY))) {
                throw new IllegalStateException("forced by -D" + FAIL_PROPERTY);
            }
            return BuiltInRegistries.ENTITY_TYPE.get(rl).create(level) instanceof LivingEntity e ? Optional.of(e) : Optional.empty();
        } catch (RuntimeException | LinkageError bad) {
            failed(id, bad);
            return Optional.empty();
        }
    }

    /** Logs a type once; inside {@code computeIfAbsent} the map is not touched (the empty result is what is kept). */
    private static void failed(String id, Throwable bad) {
        if (LOGGED.add(id)) {
            SupernaturalBloodlines.LOGGER.warn("Guide: the model of {} cannot be drawn, showing its icon ({})", id, bad.toString());
        }
    }

    /**
     * Draws {@code id}'s model fitted into {@code box}, its body turned toward ({@code lookX}, {@code lookY}); a silhouette when {@code dark}. False when there
     * is no model to draw (the caller draws the icon).
     */
    public static boolean draw(GuiGraphics g, String id, Rect box, float lookX, float lookY, boolean dark) {
        Optional<LivingEntity> model = get(id);
        if (model.isEmpty()) {
            return false;
        }
        LivingEntity e = model.get();
        int scale = scale(box.w(), box.h(), e.getBbWidth(), e.getBbHeight());
        float[] c = dark ? GuiEntities.SILHOUETTE : new float[] {1f, 1f, 1f};
        try {
            GuiEntities.drawFollowingMouse(g, box.x(), box.y(), box.right(), box.bottom(), scale, 0.0625f, lookX, lookY, e, c[0], c[1], c[2]);
            return true;
        } catch (RuntimeException | LinkageError bad) {
            MODELS.put(id, Optional.empty());
            failed(id, bad);
            return false;
        }
    }

    /** Pixels per block so a {@code bbW × bbH} body fills about 85% of a {@code w × h} box (a body thinner than a player is fitted as a player). Pure. */
    public static int scale(int w, int h, float bbW, float bbH) {
        return Math.max(2, (int) Math.min(h * 0.85f / Math.max(0.1f, bbH), w * 0.85f / Math.max(0.6f, bbW)));
    }
}
