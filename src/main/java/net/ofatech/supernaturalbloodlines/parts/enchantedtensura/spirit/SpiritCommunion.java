package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import io.github.manasmods.tensura.entity.template.GreaterSpiritEntity;
import io.github.manasmods.tensura.storage.TensuraStorages;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.spirit.CommunionRules;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.EnchantedTensuraConfig;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * Calling one Greater Spirit into a circle (R370-R373): the checks in the order a caster hears them, then the spirit itself, its arena and the
 * cooldown. The arena is written on the spirit (its saved data), so a restart keeps the fight; {@link SpiritArena} reads it.
 */
public final class SpiritCommunion {
    public static final String TAG = SupernaturalBloodlines.MODID + "_communion";
    public static final String KEY = "supernaturalbloodlines.communion.";
    private static final int WATER_RADIUS = 16;

    /** What is written on a called spirit. */
    public record Summon(UUID summoner, Spirit spirit, BlockPos centre, long deadline) {
        CompoundTag write() {
            CompoundTag t = new CompoundTag();
            t.putUUID("summoner", summoner);
            t.putString("spirit", spirit.id());
            t.putLong("centre", centre.asLong());
            t.putLong("deadline", deadline);
            return t;
        }
    }

    private SpiritCommunion() {
    }

    /** The tag a spirit carries, if it was called by the rite. */
    public static Optional<Summon> read(Entity e) {
        CompoundTag data = e.getPersistentData();
        if (!data.contains(TAG, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        CompoundTag t = data.getCompound(TAG);
        return Spirit.byId(t.getString("spirit")).map(s -> new Summon(t.getUUID("summoner"), s, BlockPos.of(t.getLong("centre")), t.getLong("deadline")));
    }

    /** The entity type that stands for a spirit: Tensura's own for the four it has, ours for Light and Darkness. */
    public static Optional<EntityType<?>> typeOf(Spirit s) {
        String id = switch (s) {
            case FIRE -> "tensura:ifrit";
            case WATER -> "tensura:undine";
            case WIND -> "tensura:sylphide";
            case EARTH -> "tensura:war_gnome";
            case LIGHT -> SupernaturalBloodlines.MODID + ":light_spirit";
            case DARK -> SupernaturalBloodlines.MODID + ":darkness_spirit";
        };
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id));
    }

    /** The player who called a spirit, if they are online (in the server's list or in this level). */
    static Optional<ServerPlayer> summonerOf(ServerLevel level, UUID id) {
        ServerPlayer listed = level.getServer().getPlayerList().getPlayer(id);
        return Optional.ofNullable(listed != null ? listed : level.getPlayerByUUID(id) instanceof ServerPlayer p ? p : null);
    }

    public static Component name(Spirit s) {
        return Component.translatable("supernaturalbloodlines.spirit." + s.id());
    }

    /** The first reason this caster cannot call this spirit at this centre now, or empty. */
    public static Optional<Component> refusal(ServerPlayer caster, ServerLevel level, BlockPos centre, Spirit spirit) {
        if (!EnchantedTensuraConfig.enabled()) {
            return Optional.of(Component.translatable(KEY + "closed"));
        }
        if (!CommunionRules.casterAllowed(BloodlineAccess.get(caster).species(), EnabledParts.isEnabled("species"))) {
            return Optional.of(Component.translatable(KEY + "not_witch"));
        }
        long ep = (long) TensuraStorages.getExistenceFrom(caster).getEP();
        if (ep < EnchantedTensuraConfig.epCost()) {
            return Optional.of(Component.translatable(KEY + "no_ep", NumberText.grouped(EnchantedTensuraConfig.epCost(), NumberText.localeOf(caster.clientInformation().language()))));
        }
        int left = CommunionRules.cooldownLeft(caster.getData(SpiritSaved.READY), spirit, level.getGameTime());
        if (left > 0) {
            return Optional.of(Component.translatable(KEY + "cooldown", name(spirit), NumberText.decimal(left / (double) CommunionRules.DAY_TICKS, 1, NumberText.localeOf(caster.clientInformation().language()))));
        }
        Optional<String> why = CommunionRules.refusal(spirit, facts(level, centre, spirit), EnchantedTensuraConfig.requiredConditions());
        if (why.isPresent()) {
            return Optional.of(Component.translatable(KEY + "refuse." + why.get()));
        }
        if (typeOf(spirit).isEmpty()) {
            return Optional.of(Component.translatable(KEY + "unavailable", name(spirit)));
        }
        return Optional.empty();
    }

    private static CommunionRules.Facts facts(ServerLevel level, BlockPos centre, Spirit spirit) {
        boolean water = spirit == Spirit.WATER && !level.isRaining() && waterNear(level, centre);
        return new CommunionRules.Facts(level.getDayTime(), level.isRaining(), level.isThundering(), centre.getY(), water,
                level.dimension() == Level.OVERWORLD, level.getMoonPhase());
    }

    private static boolean waterNear(ServerLevel level, BlockPos centre) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int r2 = WATER_RADIUS * WATER_RADIUS;
        for (int dx = -WATER_RADIUS; dx <= WATER_RADIUS; dx++) {
            for (int dy = -WATER_RADIUS; dy <= WATER_RADIUS; dy++) {
                for (int dz = -WATER_RADIUS; dz <= WATER_RADIUS; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= r2 && level.getFluidState(p.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz)).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Calls the spirit if the caster may; the reagents were already taken by the circle (a refusal here has them returned by the rite). Starts the
     * cooldown, writes the arena on the spirit and tells the caster and those near. Returns the refusal, or empty when the spirit stands in the circle.
     */
    public static Optional<Component> summon(ServerLevel level, BlockPos centre, ServerPlayer caster, Spirit spirit) {
        Optional<Component> refused = refusal(caster, level, centre, spirit);
        if (refused.isPresent()) {
            return refused;
        }
        Entity made = typeOf(spirit).orElseThrow().create(level);
        if (!(made instanceof Mob mob)) {
            return Optional.of(Component.translatable(KEY + "unavailable", name(spirit)));
        }
        mob.moveTo(centre.getX() + 0.5, centre.getY() + 1.0, centre.getZ() + 0.5, caster.getYRot() + 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), MobSpawnType.MOB_SUMMONED, null);
        if (mob instanceof GreaterSpiritEntity spiritEntity) {
            spiritEntity.setBoss(true);
        }
        mob.setPersistenceRequired();
        long now = level.getGameTime();
        int limit = EnchantedTensuraConfig.timeLimitTicks();
        mob.getPersistentData().put(TAG, new Summon(caster.getUUID(), spirit, centre, now + limit).write());
        if (!level.addFreshEntity(mob)) {
            return Optional.of(Component.translatable(KEY + "unavailable", name(spirit)));
        }
        Map<String, Long> next = CommunionRules.startCooldown(new HashMap<>(caster.getData(SpiritSaved.READY)), spirit, now, EnchantedTensuraConfig.cooldownDays());
        caster.setData(SpiritSaved.READY, next);
        Component line = Component.translatable(KEY + "summoned", name(spirit), limit / 1200);
        double near = EnchantedTensuraConfig.arenaRadius() + 48.0;
        for (ServerPlayer p : level.players()) {
            if (p == caster || p.distanceToSqr(mob) <= near * near) {
                p.sendSystemMessage(line);
            }
        }
        SpiritArena.track(mob);
        return Optional.empty();
    }
}
