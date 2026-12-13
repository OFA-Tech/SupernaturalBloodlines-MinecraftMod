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
    NETHERITE;

    public static final Codec<Metal> CODEC = Codec.STRING.xmap(s -> Metal.valueOf(s.toUpperCase(Locale.ROOT)), m -> m.name().toLowerCase(Locale.ROOT));
    public static final StreamCodec<ByteBuf, Metal> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> Metal.values()[i], Metal::ordinal);

    /** The metal a legacy ring without the component reads: netherite for the resurrection ring, silver for everything else. */
    public static Metal defaultFor(Item item) {
        return item == ArtifactItems.RESURRECTION_RING.get() ? NETHERITE : SILVER;
    }

    /** Unit-test hook: the item registry is not on the unit classpath. */
    public static Metal defaultForName(String id) {
        return "resurrection_ring".equals(id) ? NETHERITE : SILVER;
    }
}