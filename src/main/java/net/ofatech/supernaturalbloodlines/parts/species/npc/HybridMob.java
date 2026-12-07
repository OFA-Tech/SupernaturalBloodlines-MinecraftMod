package net.ofatech.supernaturalbloodlines.parts.species.npc;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.bloodline.HybridSkins;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;

/**
 * A Hybrid made of a werewolf that died carrying an Original hybrid's blood (R542): hostile to players, but never to the one who sired it or that one's pack.
 * Its sire is the {@code sire} attachment, written by {@code SireRecorder}. Links no other mod.
 */
public final class HybridMob extends Monster {
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(HybridMob.class, EntityDataSerializers.INT);
    private static final String SKIN_KEY = "sb_hybrid_skin";

    public HybridMob(EntityType<? extends HybridMob> type, Level level) {
        super(type, level);
        setPersistenceRequired(); // like the bosses: a mod that strips the persistence a mob gets from gear must not find it unset
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, HybridSkins.UNSET);
    }

    /** The variant of {@link HybridSkins}, or {@link HybridSkins#UNSET} before the first pick. Synced to clients. */
    public int skin() {
        return entityData.get(SKIN);
    }

    /** Picks a skin once; a later call keeps the first. A werewolf that rose keeps a werewolf human skin by preference (R550). */
    public void chooseSkin(boolean fromWerewolf) {
        if (!HybridSkins.valid(skin())) {
            entityData.set(SKIN, HybridSkins.pick(fromWerewolf, random.nextDouble(), random.nextInt()));
        }
    }

    @Override
    public void tick() {
        if (!level().isClientSide && !HybridSkins.valid(skin())) {
            chooseSkin(false);
        }
        super.tick();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(SKIN_KEY, skin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int saved = tag.contains(SKIN_KEY) ? tag.getInt(SKIN_KEY) : HybridSkins.UNSET;
        entityData.set(SKIN, HybridSkins.valid(saved) ? saved : HybridSkins.UNSET);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The one who sired it: its own player sire, or the pack of one; neutral either way. */
    public boolean friendly(LivingEntity other) {
        if (!hasData(SpeciesRegistries.SIRE) || !(other instanceof Player) || !(level() instanceof ServerLevel server)) {
            return false;
        }
        UUID sire = getData(SpeciesRegistries.SIRE);
        return sire.equals(other.getUUID()) || PackIndex.get(server).pack(sire).contains(other.getUUID());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !friendly(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target != null && friendly(target) ? null : target);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
