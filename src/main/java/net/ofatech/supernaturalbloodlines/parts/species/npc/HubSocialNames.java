package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/** A creature's name as a component: its custom name, else its type's name, which each client words in its own language. */
public final class HubSocialNames {
    /** A saved notice argument that is an entity type id ({@code #type:minecraft:wolf}), not text. */
    public static final String TYPE = "#type:";

    private HubSocialNames() {
    }

    public static Component of(String customName, String typeId) {
        return customName.isEmpty() ? typeName(typeId) : Component.literal(customName);
    }

    /** A creature's name as a saved notice argument: its custom name, else its type id marked with {@link #TYPE}, read back by {@link #arg}. */
    public static String saved(String customName, String typeId) {
        return customName.isEmpty() ? TYPE + typeId : customName;
    }

    /** A saved notice argument as a component: a type id becomes the type's name, anything else stays as it is. */
    public static Object arg(String saved) {
        return saved.startsWith(TYPE) ? typeName(saved.substring(TYPE.length())) : saved;
    }

    private static Component typeName(String typeId) {
        return EntityType.byString(typeId).map(EntityType::getDescription).orElseGet(() -> Component.literal(typeId));
    }
}
