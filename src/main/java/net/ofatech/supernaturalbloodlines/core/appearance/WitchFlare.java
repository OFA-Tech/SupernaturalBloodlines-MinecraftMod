package net.ofatech.supernaturalbloodlines.core.appearance;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes;

/**
 * A pure witch's flare (owner 2026-12-14): her own choice of a violet glowing iris on her own sclera (the default) or all-white eyes, iris and sclera. Drawn as a pure
 * vampire's glow ({@link VampireEyes.Layer#VAMPIRE_GLOW}), a step below the werewolf rank glow. Also the look of her Supernatural eye tile. Pure.
 */
public enum WitchFlare {
    VIOLET(0x8A2BE2, VampireEyes.NO_RANK, EyeStyle.IRIS),
    WHITE(0xFFFFFF, VampireEyes.glowColour(0xFFFFFFFF) & 0xFFFFFF, EyeStyle.FULL);

    public static final WitchFlare DEFAULT = VIOLET;
    public static final Codec<WitchFlare> CODEC = Codec.INT.xmap(WitchFlare::of, WitchFlare::ordinal);
    public static final StreamCodec<ByteBuf, WitchFlare> STREAM = ByteBufCodecs.VAR_INT.map(WitchFlare::of, WitchFlare::ordinal);

    private final int iris;
    private final int sclera;
    private final EyeStyle style;

    WitchFlare(int iris, int sclera, EyeStyle style) {
        this.iris = iris;
        this.sclera = sclera;
        this.style = style;
    }

    /** An unknown number (an older or newer save) reads as the default. */
    public static WitchFlare of(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : DEFAULT;
    }

    /** The iris colour (RGB) before the glow brightens it. */
    public int iris() {
        return iris;
    }

    /** The sclera colour (RGB), or {@link VampireEyes#NO_RANK} for the witch's own; white matches the glowing white iris. */
    public int sclera() {
        return sclera;
    }

    /** The stored eye number to paint with ({@link EyeStyle#store}). */
    public int style() {
        return style.store(false);
    }
}
