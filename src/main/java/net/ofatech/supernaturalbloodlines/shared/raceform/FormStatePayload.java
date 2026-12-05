package net.ofatech.supernaturalbloodlines.shared.raceform;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;

/**
 * What the server tells a player about their own forms, for the Appearance page. Sent to the owner only, at login and whenever it changes.
 *
 * @param hasForms the player's race has a family with a human form to reach (false: the page has no Race form section)
 * @param family the family id, for the preview and the text
 * @param humanAvailable the human form is open now
 * @param route how the family reaches it: {@code rite:<id>}, {@code skill:<id>}, {@code possession}, {@code evolution:<races>} or {@code none}
 * @param slow the slower rite of a family reached by evolution, or empty
 * @param cooldownLeft ticks before the next switch, as of sending
 * @param reason the server's answer to "switch to the other form now": a name of {@code FormRules.Switch}, or {@code BAD_FORM} for a refused request
 */
public record FormStatePayload(boolean hasForms, String family, Form current, boolean humanAvailable, String route, String slow, int cooldownLeft, String reason)
        implements CustomPacketPayload {
    public static final Type<FormStatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "form_state"));
    public static final FormStatePayload NONE = new FormStatePayload(false, "", Form.TRUE, false, "none", "", 0, "NO_FORM");

    private static final StreamCodec<ByteBuf, Form> FORM = ByteBufCodecs.VAR_INT.map(n -> n == 1 ? Form.HUMAN : Form.TRUE, f -> f == Form.HUMAN ? 1 : 0);

    public static final StreamCodec<ByteBuf, FormStatePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        ByteBufCodecs.BOOL.encode(buf, p.hasForms);
        ByteBufCodecs.stringUtf8(64).encode(buf, p.family);
        FORM.encode(buf, p.current);
        ByteBufCodecs.BOOL.encode(buf, p.humanAvailable);
        ByteBufCodecs.stringUtf8(256).encode(buf, p.route);
        ByteBufCodecs.stringUtf8(64).encode(buf, p.slow);
        ByteBufCodecs.VAR_INT.encode(buf, p.cooldownLeft);
        ByteBufCodecs.stringUtf8(32).encode(buf, p.reason);
    }, buf -> new FormStatePayload(ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.stringUtf8(64).decode(buf), FORM.decode(buf), ByteBufCodecs.BOOL.decode(buf),
            ByteBufCodecs.stringUtf8(256).decode(buf), ByteBufCodecs.stringUtf8(64).decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.stringUtf8(32).decode(buf)));

    /** The same state with the countdown zeroed, to tell whether anything but time has changed. */
    public FormStatePayload withoutCountdown() {
        return new FormStatePayload(hasForms, family, current, humanAvailable, route, slow, 0, reason);
    }

    @Override
    public Type<FormStatePayload> type() {
        return TYPE;
    }
}
