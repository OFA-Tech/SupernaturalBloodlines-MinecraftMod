package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;

/** The metal a jewellery piece was made from: decided by the ingot at craft time, kept as a data component. */
public enum Metal {
    SILVER,
    IRON,
    GOLD,
    NETHERITE,
    /**
     * A name this build does not know (another version's metal, a typo in a /give or a datapack). Never made by a recipe or rite; {@code ArtifactItems.metal} reads it as
     * the item's default. Failing the decode instead would fail the whole item stack, and a saved item would be lost.
     */
    UNKNOWN;

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    public static final Codec<Metal> CODEC = Codec.STRING.xmap(Metal::byName, m -> m.name().toLowerCase(Locale.ROOT));
    public static final StreamCodec<ByteBuf, Metal> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> i >= 0 && i < values().length ? values()[i] : UNKNOWN, Metal::ordinal);

    /** The metal of a saved name, or {@link #UNKNOWN} (logged) when this build has no such metal. */
    public static Metal byName(String name) {
        for (Metal m : values()) {
            if (m.name().equalsIgnoreCase(name)) {
                return m;
            }
        }
        LOG.warn("Unknown jewellery metal '{}': the piece shows its item's default metal", name);
        return UNKNOWN;
    }

    /** The metal a legacy ring without the component reads: netherite for the resurrection ring, silver for everything else. */
    public static Metal defaultFor(Item item) {
        return item == ArtifactItems.RESURRECTION_RING.get() ? NETHERITE : SILVER;
    }

    /** Unit-test hook: the item registry is not on the unit classpath. */
    public static Metal defaultForName(String id) {
        return "resurrection_ring".equals(id) ? NETHERITE : SILVER;
    }
}