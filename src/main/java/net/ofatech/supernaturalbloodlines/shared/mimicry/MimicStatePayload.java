package net.ofatech.supernaturalbloodlines.shared.mimicry;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;

/**
 * What the server tells a player about their own Mimicry, for the Appearance panel. Sent to the owner only, at login and whenever it changes.
 *
 * @param available the part is on and the player owns Predator or Gluttony (false: the panel has no Mimicry section)
 * @param current the form held now, as {@link MimicKey#text()}
 * @param shield what is left of the mist, rounded up
 * @param cooldownLeft ticks before another form can be taken, as of sending
 * @param reason the server's answer to "take a form now": a name of {@code MimicRules.Assume}
 * @param open the player pressed the key with nothing to toggle: show the Mimicry section now
 * @param forms the player's forms, sorted
 */
public record MimicStatePayload(boolean available, Optional<String> current, int shield, int cooldownLeft, String reason, boolean open, List<String> forms)
        implements CustomPacketPayload {
    public static final Type<MimicStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mimic_state"));
    public static final MimicStatePayload NONE = new MimicStatePayload(false, Optional.empty(), 0, 0, "OFF", false, List.of());
    public static final int MAX_FORMS = 4096;

    private static final StreamCodec<ByteBuf, String> FORM = ByteBufCodecs.stringUtf8(MimicKey.MAX_TEXT);

    private static final StreamCodec<ByteBuf, Optional<String>> CURRENT = ByteBufCodecs.optional(FORM);
    private static final StreamCodec<ByteBuf, List<String>> FORMS = FORM.apply(ByteBufCodecs.list(MAX_FORMS));

    public static final StreamCodec<ByteBuf, MimicStatePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        ByteBufCodecs.BOOL.encode(buf, p.available);
        CURRENT.encode(buf, p.current);
        ByteBufCodecs.VAR_INT.encode(buf, p.shield);
        ByteBufCodecs.VAR_INT.encode(buf, p.cooldownLeft);
        ByteBufCodecs.stringUtf8(32).encode(buf, p.reason);
        ByteBufCodecs.BOOL.encode(buf, p.open);
        FORMS.encode(buf, p.forms);
    }, buf -> new MimicStatePayload(ByteBufCodecs.BOOL.decode(buf), CURRENT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
            ByteBufCodecs.stringUtf8(32).decode(buf), ByteBufCodecs.BOOL.decode(buf), FORMS.decode(buf)));

    /** The same state with the countdown zeroed and the open request dropped, to tell whether anything but time has changed. */
    public MimicStatePayload steady() {
        return new MimicStatePayload(available, current, shield, 0, reason, false, forms);
    }

    @Override
    public Type<MimicStatePayload> type() {
        return TYPE;
    }
}
