package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The body render service: one hidden, client-side {@link LivingEntity} per player, drawn in the player's place. It knows nothing of races: whoever asks says
 * which entity type a player is shown as ({@link #setBody}). The copy is created with {@code EntityType.create}, never added to the world, and nothing is
 * equipped on it. An entity type that does not exist or cannot be built is remembered as failed (one warning) and the player is drawn as themselves.
 */
public final class BodyRender {
    private record Body(ResourceLocation type, CompoundTag variant, LivingEntity copy, Level level) {
    }

    private static final Map<UUID, Body> BODIES = new ConcurrentHashMap<>();
    private static final Set<ResourceLocation> FAILED = new HashSet<>();

    private BodyRender() {
    }

    /** Shows the player as this entity type. Does nothing when they already are; a type that cannot be built clears the body. */
    public static void setBody(UUID player, ResourceLocation entityType, CompoundTag variant) {
        Level level = Minecraft.getInstance().level;
        if (level == null || FAILED.contains(entityType)) {
            BODIES.remove(player);
            return;
        }
        CompoundTag tag = variant == null ? new CompoundTag() : variant;
        Body now = BODIES.get(player);
        if (now != null && now.type.equals(entityType) && now.level == level && now.variant.equals(tag)) {
            return;
        }
        LivingEntity copy = create(entityType, level, tag);
        if (copy == null) {
            BODIES.remove(player);
            return;
        }
        BODIES.put(player, new Body(entityType, tag, copy, level));
        // EMF and ETF read the copy's level and uuid for their variables and random textures
        net.ofatech.supernaturalbloodlines.compat.render.RenderDebug.once("copy-" + entityType, () -> "creature copy " + entityType + " uuid=" + copy.getUUID()
                + " level=" + (copy.level() == level) + " renderer=" + Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy).getClass().getName());
    }

    private static LivingEntity create(ResourceLocation id, Level level, CompoundTag variant) {
        try {
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (type.isEmpty()) {
                return fail(id, "is not an entity type");
            }
            Entity entity = type.get().create(level);
            if (!(entity instanceof LivingEntity living)) {
                return fail(id, "is not a living entity");
            }
            net.ofatech.supernaturalbloodlines.parts.raceforms.LookVariant.apply(living, variant);
            return living;
        } catch (RuntimeException | LinkageError e) {
            return fail(id, "could not be built (" + e + ")");
        }
    }

    private static LivingEntity fail(ResourceLocation id, String why) {
        if (FAILED.add(id)) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: {} {}; players of that look are drawn as themselves", id, why);
        }
        return null;
    }

    /** Called when the draw of a type throws: the type is not tried again. */
    public static void drawFailed(UUID player, Throwable cause) {
        Body body = BODIES.remove(player);
        if (body != null && FAILED.add(body.type)) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: drawing {} failed ({}); players of that look are drawn as themselves", body.type, cause.toString());
        }
    }

    public static void clear(UUID player) {
        BODIES.remove(player);
    }

    public static void clearAll() {
        BODIES.clear();
    }

    public static boolean has(UUID player) {
        return BODIES.containsKey(player);
    }

    /** The copy of this player, if there is one. */
    public static Optional<LivingEntity> copyOf(UUID player) {
        Body b = BODIES.get(player);
        return b == null ? Optional.empty() : Optional.of(b.copy);
    }

    /** Drops the copies of players who are no longer in the level (they left the tracking range, or the world). */
    public static void retainOnly(Set<UUID> present) {
        Iterator<UUID> it = BODIES.keySet().iterator();
        while (it.hasNext()) {
            if (!present.contains(it.next())) {
                it.remove();
            }
        }
    }
}
