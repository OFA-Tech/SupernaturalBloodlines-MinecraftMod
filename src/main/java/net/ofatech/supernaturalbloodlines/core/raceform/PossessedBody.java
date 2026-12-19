package net.ofatech.supernaturalbloodlines.core.raceform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * The mob a player took by a possession (Tensura's Possession, Re:Zero's Spirit Possession): its entity type, its saved data (what it looked like: variant, size,
 * colour, equipment) and its standing box. Those mods kill the mob and keep none of it, so we keep it; a client draws the player as a copy built from it.
 */
public record PossessedBody(Optional<ResourceLocation> type, CompoundTag data, Optional<Dims> dims) {
    public static final PossessedBody NONE = new PossessedBody(Optional.empty(), new CompoundTag(), Optional.empty());

    /** Sent to every tracker on each change; a mob whose data is bigger (a full chest on a mount) is drawn from its type alone. */
    public static final int MAX_DATA_BYTES = 16 * 1024;

    /** Where and how the mob died, who it was, what rode or held it: none of it is a look, and a copy loaded with it lies dead, burns or shares the uuid. */
    private static final Set<String> NOT_LOOKS = Set.of("UUID", "Pos", "Motion", "Rotation", "Health", "DeathTime", "HurtTime", "HurtByTimestamp", "Passengers",
            "Leash", "Brain", "Fire", "Air", "FallDistance", "OnGround", "PortalCooldown", "AbsorptionAmount", "FallFlying", "SleepingX", "SleepingY", "SleepingZ",
            "Invulnerable", "NoAI", "PersistenceRequired", "DeathLootTable", "DeathLootTableSeed", "neoforge:attachments", "NeoForgeData");

    public static final Codec<PossessedBody> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.lenientOptionalFieldOf("type").forGetter(PossessedBody::type),
            CompoundTag.CODEC.lenientOptionalFieldOf("data", new CompoundTag()).forGetter(PossessedBody::data),
            FormView.DIMS.lenientOptionalFieldOf("dims").forGetter(PossessedBody::dims)).apply(i, PossessedBody::new));

    public static final StreamCodec<ByteBuf, PossessedBody> STREAM = StreamCodec.composite(
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), PossessedBody::type,
            ByteBufCodecs.COMPOUND_TAG, PossessedBody::data,
            ByteBufCodecs.optional(FormView.DIMS_STREAM), PossessedBody::dims, PossessedBody::new);

    public boolean active() {
        return type.isPresent();
    }

    /** One entry bigger than this is another mod's storage on every mob (Tensura's, ManasCore's), not a look; the equipment is exempt. */
    static final int MAX_ENTRY_BYTES = 4 * 1024;
    private static final Set<String> EQUIPMENT = Set.of("ArmorItems", "HandItems", "body_armor_item");

    /** A copy of a mob's saved data with only what it looks like; empty when the rest is over {@link #MAX_DATA_BYTES}. */
    public static CompoundTag clean(CompoundTag saved) {
        CompoundTag out = saved.copy();
        NOT_LOOKS.forEach(out::remove);
        out.getAllKeys().removeIf(k -> !EQUIPMENT.contains(k) && out.get(k).sizeInBytes() > MAX_ENTRY_BYTES);
        return out.sizeInBytes() > MAX_DATA_BYTES ? new CompoundTag() : out;
    }
}
