package net.ofatech.supernaturalbloodlines.parts.species.original;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/**
 * What downed a player, as saved with the downed state: the damage type's id and the attacker's UUID, so giving up after a relog or a restart still
 * kills with the blow that downed them. An attacker who is gone (or never was) leaves the type alone.
 */
public record DownedCause(String type, Optional<UUID> attacker) {
    public static final DownedCause NONE = new DownedCause("", Optional.empty());
    public static final Codec<DownedCause> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("type").forGetter(DownedCause::type),
            UUIDUtil.CODEC.optionalFieldOf("attacker").forGetter(DownedCause::attacker)).apply(i, DownedCause::new));

    public static DownedCause of(DamageSource source) {
        String type = source.typeHolder().unwrapKey().map(k -> k.location().toString()).orElse("");
        return new DownedCause(type, Optional.ofNullable(source.getEntity()).map(Entity::getUUID));
    }

    /** The blow again: the saved type (a plain kill when it is unknown) and the attacker if still in the world. */
    public DamageSource rebuild(ServerPlayer p) {
        ResourceLocation id = type.isEmpty() ? null : ResourceLocation.tryParse(type);
        Holder<DamageType> holder = id == null ? null : p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(id).orElse(null);
        if (holder == null) {
            return p.damageSources().genericKill();
        }
        Entity who = attacker.map(u -> p.serverLevel().getEntity(u)).orElse(null);
        return new DamageSource(holder, who);
    }
}
