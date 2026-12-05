package net.ofatech.supernaturalbloodlines.core.mimicry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * One form a player can take: an entity type plus a variant, written {@code type} or {@code type#variant}. The variant is a short sorted list of
 * {@code name=value} tokens ({@code baby=1}, {@code profession=minecraft:smith}); a villager smith and a plain villager are two forms.
 */
public record MimicKey(ResourceLocation type, String variant) {
    public static final int MAX_TEXT = 128;
    private static final Pattern VARIANT = Pattern.compile("[a-z0-9_:=,./-]{1,64}");

    public static final Codec<MimicKey> CODEC = Codec.STRING.comapFlatMap(
            s -> parse(s).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "not a form: " + s)), MimicKey::text);

    public static final StreamCodec<ByteBuf, MimicKey> STREAM = ByteBufCodecs.stringUtf8(MAX_TEXT).map(
            s -> parse(s).orElseThrow(() -> new IllegalArgumentException("not a form: " + s)), MimicKey::text);

    public static Optional<MimicKey> parse(String text) {
        if (text == null || text.isEmpty() || text.length() > MAX_TEXT) {
            return Optional.empty();
        }
        int hash = text.indexOf('#');
        String typePart = hash < 0 ? text : text.substring(0, hash);
        String variant = hash < 0 ? "" : text.substring(hash + 1);
        if (typePart.isEmpty() || (hash >= 0 && !VARIANT.matcher(variant).matches())) {
            return Optional.empty();
        }
        ResourceLocation type = ResourceLocation.tryParse(typePart);
        return type == null ? Optional.empty() : Optional.of(new MimicKey(type, variant));
    }

    public String text() {
        return variant.isEmpty() ? type.toString() : type + "#" + variant;
    }
}
