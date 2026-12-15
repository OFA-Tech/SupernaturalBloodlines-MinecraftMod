package net.ofatech.supernaturalbloodlines.core.raceform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The visible form, its final hitbox, and the multiplier on top of the body's authored render scale. */
public record FormView(String family, Form form, Optional<Dims> dims, float bodyScale) {
    public static final FormView NONE = new FormView("", Form.TRUE, Optional.empty());

    public FormView(String family, Form form, Optional<Dims> dims) {
        this(family, form, dims, 1f);
    }

    public static final Codec<Dims> DIMS = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("width").forGetter(Dims::width),
            Codec.FLOAT.fieldOf("height").forGetter(Dims::height),
            Codec.FLOAT.fieldOf("eye").forGetter(Dims::eye)).apply(i, Dims::new));

    public static final Codec<FormView> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.lenientOptionalFieldOf("family", "").forGetter(FormView::family),
            FormState.FORM.lenientOptionalFieldOf("form", Form.TRUE).forGetter(FormView::form),
            DIMS.lenientOptionalFieldOf("dims").forGetter(FormView::dims),
            Codec.FLOAT.lenientOptionalFieldOf("bodyScale", 1f).forGetter(FormView::bodyScale)).apply(i, FormView::new));

    public static final StreamCodec<ByteBuf, Dims> DIMS_STREAM = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Dims::width, ByteBufCodecs.FLOAT, Dims::height, ByteBufCodecs.FLOAT, Dims::eye, Dims::new);

    private static final StreamCodec<ByteBuf, Form> FORM_STREAM = ByteBufCodecs.VAR_INT.map(n -> n == 1 ? Form.HUMAN : Form.TRUE, f -> f == Form.HUMAN ? 1 : 0);

    public static final StreamCodec<ByteBuf, FormView> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, FormView::family, FORM_STREAM, FormView::form, ByteBufCodecs.optional(DIMS_STREAM), FormView::dims,
            ByteBufCodecs.FLOAT, FormView::bodyScale, FormView::new);
}
