package net.ofatech.supernaturalbloodlines.parts.bosses.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.boss.BossId;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.boss.BossRules;
import net.ofatech.supernaturalbloodlines.core.boss.MikaelRules;
import net.ofatech.supernaturalbloodlines.parts.bosses.director.BossIndex;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossItems;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossRegistries;
import net.ofatech.supernaturalbloodlines.parts.bosses.entity.ai.NightHuntGoal;
import org.jetbrains.annotations.Nullable;

/** Mikael: black clothes, white oak in his hand, comes for a vampire of high rung at night and feeds on the vampires he hits. */
public final class MikaelEntity extends NpcOriginalBoss {
    @Nullable
    private UUID prey;
    private int strandedTicks;

    public MikaelEntity(EntityType<? extends MikaelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0);
    }

    @Override
    public BossId boss() {
        return BossId.MIKAEL;
    }

    @Override
    protected ItemStack reward() {
        return new ItemStack(BossItems.MIKAELS_STAKE.get());
    }

    public void hunt(@Nullable UUID player) {
        this.prey = player;
    }

    @Nullable
    public UUID prey() {
        return prey;
    }

    /** Prey gone (logged off, another dimension, dead) or a day with nobody to fight, for long enough: he withdraws and may come again. */
    @Override
    protected void serverPeriod() {
        super.serverPeriod();
        if (prey == null || isDesiccated() || level().getServer() == null) {
            strandedTicks = 0;
            return;
        }
        ServerPlayer p = SireCall.player(level().getServer(), prey);
        boolean here = p != null && p.level() == level() && p.isAlive();
        strandedTicks = MikaelRules.stranded(here, MikaelRules.isNight(level().getDayTime()), getTarget() != null) ? strandedTicks + 10 : 0;
        if (MikaelRules.withdraws(strandedTicks)) {
            withdraw();
        }
    }

    /** He goes: the index says lost (so the director may send him again), the entity is gone. */
    public void withdraw() {
        if (level().getServer() != null) {
            BossIndex.get(level().getServer()).apply(boss(), BossRules.Event.LOST);
        }
        discard();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NightHuntGoal(this, () -> prey));
        targetSelector.addGoal(4, new BossFactions.FoeGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData parentData = super.finalizeSpawn(level, difficulty, reason, data);
        populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return parentData;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BossItems.MIKAELS_STAKE.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float before = target instanceof LivingEntity l ? l.getHealth() : 0F;
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity victim) {
            heal(MikaelRules.feedHeal(Math.max(0F, before - victim.getHealth()), Supernatural.isVampiric(victim)));
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (prey != null) {
            tag.putUUID("prey", prey);
        }
        tag.putInt("stranded", strandedTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        prey = tag.hasUUID("prey") ? tag.getUUID("prey") : null;
        strandedTicks = tag.getInt("stranded");
    }

    public static MikaelEntity create(Level level) {
        return BossRegistries.MIKAEL.get().create(level);
    }
}
