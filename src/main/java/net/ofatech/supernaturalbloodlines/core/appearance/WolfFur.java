package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The fur colour of a werewolf in each wolf form that has a fur (the beast and the survivalist), as RGB; {@link #UNSET} (-1) is "no colour chosen": Werewolves' own skin
 * is drawn as it always was. A colour recolours one fur pattern ({@code FurTint}). Pure.
 */
public record WolfFur(int beast, int survivalist) {
    public static final int UNSET = -1;
    public static final WolfFur NONE = new WolfFur(UNSET, UNSET);

    public static final Codec<WolfFur> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("beast", UNSET).forGetter(WolfFur::beast),
            Codec.INT.optionalFieldOf("survivalist", UNSET).forGetter(WolfFur::survivalist)).apply(i, WolfFur::new));

    public static final StreamCodec<ByteBuf, WolfFur> STREAM = StreamCodec.composite(ByteBufCodecs.INT, WolfFur::beast, ByteBufCodecs.INT, WolfFur::survivalist, WolfFur::new);

    public WolfFur {
        beast = clean(beast);
        survivalist = clean(survivalist);
    }

    private static int clean(int rgb) {
        return rgb < 0 ? UNSET : rgb & 0xFFFFFF;
    }

    /** Whether this form has a fur to colour. */
    public static boolean hasFur(String form) {
        return "BEAST".equals(form) || "SURVIVALIST".equals(form);
    }

    /** The colour of this form's fur, or {@link #UNSET}. */
    public int of(String form) {
        return switch (form) {
            case "BEAST" -> beast;
            case "SURVIVALIST" -> survivalist;
            default -> UNSET;
        };
    }

    /** With this form's fur set to {@code rgb} (negative: unset); another form is returned as it was. */
    public WolfFur with(String form, int rgb) {
        return switch (form) {
            case "BEAST" -> new WolfFur(rgb, survivalist);
            case "SURVIVALIST" -> new WolfFur(beast, rgb);
            default -> this;
        };
    }
}
