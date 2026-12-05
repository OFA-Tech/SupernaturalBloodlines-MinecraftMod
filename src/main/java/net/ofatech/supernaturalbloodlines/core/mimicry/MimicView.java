package net.ofatech.supernaturalbloodlines.core.mimicry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;

/**
 * What everyone near a player may know of the form they hold: which one, the box it gives and whether it passes as human. The server decides all
 * three; a client only draws and sizes from them.
 */
public record MimicView(Optional<MimicKey> form, Optional<Dims> dims, boolean human) {
    public static final MimicView NONE = new MimicView(Optional.empty(), Optional.empty(), false);

    public static final Codec<MimicView> CODEC = RecordCodecBuilder.create(i -> i.group(
            MimicKey.CODEC.lenientOptionalFieldOf("form").forGetter(MimicView::form),
            FormView.DIMS.lenientOptionalFieldOf("dims").forGetter(MimicView::dims),
            Codec.BOOL.lenientOptionalFieldOf("human", false).forGetter(MimicView::human)).apply(i, MimicView::new));

    public static final StreamCodec<ByteBuf, MimicView> STREAM = StreamCodec.composite(
            ByteBufCodecs.optional(MimicKey.STREAM), MimicView::form,
            ByteBufCodecs.optional(FormView.DIMS_STREAM), MimicView::dims,
            ByteBufCodecs.BOOL, MimicView::human, MimicView::new);

    public boolean active() {
        return form.isPresent();
    }
}
