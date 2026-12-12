package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The custom colour of a werewolf's fur in each form that has one (the beast and the survivalist) and of the ears of the human form, as RGB; {@link #UNSET} (-1) is "no
 * custom colour": the numbered skin Werewolves keeps (one of its own presets) is drawn as it always was. A custom colour recolours one pattern ({@code FurTint}). Pure.
 */
public record WolfFur(int beast, int survivalist, int ears) {
    public static final int UNSET = -1;
    public static final WolfFur NONE = new WolfFur(UNSET, UNSET, UNSET);

    public static final Codec<WolfFur> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("beast", UNSET).forGetter(WolfFur::beast),
            Codec.INT.optionalFieldOf("survivalist", UNSET).forGetter(WolfFur::survivalist),
            Codec.INT.optionalFieldOf("ears", UNSET).forGetter(WolfFur::ears)).apply(i, WolfFur::new));

    public static final StreamCodec<ByteBuf, WolfFur> STREAM = StreamCodec.composite(ByteBufCodecs.INT, WolfFur::beast, ByteBufCodecs.INT, WolfFur::survivalist,
            ByteBufCodecs.INT, WolfFur::ears, WolfFur::new);

    public WolfFur {
        beast = clean(beast);
        survivalist = clean(survivalist);
        ears = clean(ears);
    }

    public WolfFur(int beast, int survivalist) {
        this(beast, survivalist, UNSET);
    }

    private static int clean(int rgb) {
        return rgb < 0 ? UNSET : rgb & 0xFFFFFF;
    }

    /** Whether this form has a colour to choose: the fur of a wolf form, the ears of the human form. */
    public static boolean hasFur(String form) {
        return "BEAST".equals(form) || "SURVIVALIST".equals(form) || "HUMAN".equals(form);
    }

    /** The custom colour of this form, or {@link #UNSET}. */
    public int of(String form) {
        return switch (form) {
            case "BEAST" -> beast;
            case "SURVIVALIST" -> survivalist;
            case "HUMAN" -> ears;
            default -> UNSET;
        };
    }

    /** With this form's custom colour set to {@code rgb} (negative: unset); another form is returned as it was. */
    public WolfFur with(String form, int rgb) {
        return switch (form) {
            case "BEAST" -> new WolfFur(rgb, survivalist, ears);
            case "SURVIVALIST" -> new WolfFur(beast, rgb, ears);
            case "HUMAN" -> new WolfFur(beast, survivalist, rgb);
            default -> this;
        };
    }
}
