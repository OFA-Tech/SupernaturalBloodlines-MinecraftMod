package net.ofatech.supernaturalbloodlines.core.blood;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/** The blood a force-fed creature carries (R540): whose, what kind, and the game time it runs out. */
public record NpcBlood(UUID source, String name, BloodKind kind, long until) {
    public static final Codec<NpcBlood> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("source").forGetter(NpcBlood::source),
            Codec.STRING.fieldOf("name").forGetter(NpcBlood::name),
            Codec.STRING.xmap(BloodKind::valueOf, BloodKind::name).fieldOf("kind").forGetter(NpcBlood::kind),
            Codec.LONG.fieldOf("until").forGetter(NpcBlood::until)).apply(i, NpcBlood::new));
}
