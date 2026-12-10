package net.ofatech.supernaturalbloodlines.parts.species.pack;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMobs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfVillager;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;

/**
 * Owner 2026-12-10: an Alpha's bite turns a villager, as it turns a human (R92): a werewolf player who is an Alpha (any werewolf when only_alphas_turn is
 * off) bites a villager with Werewolves' bite (wolf or half form, a hybrid or tribrid too), and after {@link #TURN_TICKS} it becomes a {@link WerewolfVillager}
 * that keeps its trades, unless the bite is rejected ({@code alpha_bite_death_chance}) and it dies of it. The pending turn is saved on the villager. Touched
 * only behind {@code ModList.isLoaded("werewolves")}.
 */
public final class WerewolfVillagerTurning {
    public static final int TURN_TICKS = 2400;
    static final String DUE = "sb_wolf_bite_due";
    private static final ResourceKey<DamageType> BITE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("werewolves:bite"));
    private static final TagKey<DamageType> BITE_TAG = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("werewolves:bite"));

    private WerewolfVillagerTurning() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WerewolfVillagerTurning::onBitten);
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (turnable(e.getEntity()) && !e.getEntity().level().isClientSide() && e.getEntity().getPersistentData().contains(DUE)) {
                tick((net.minecraft.world.entity.LivingEntity) e.getEntity());
            }
        });
    }

    private static void onBitten(LivingDamageEvent.Post e) {
        DamageSource s = e.getSource();
        if (turnable(e.getEntity()) && e.getEntity().isAlive() && (s.is(BITE) || s.is(BITE_TAG)) && s.getEntity() instanceof ServerPlayer biter && canTurn(biter)) {
            bitten(e.getEntity());
        }
    }

    /** A villager or a wandering trader that is not turned already. */
    static boolean turnable(net.minecraft.world.entity.Entity e) {
        return e instanceof Villager && !(e instanceof WerewolfVillager)
                || e instanceof net.minecraft.world.entity.npc.WanderingTrader && !(e instanceof net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfWanderingTrader);
    }

    /** The biter's bite can turn: an Alpha, or any werewolf when only Alphas turning is off. */
    static boolean canTurn(ServerPlayer biter) {
        return VampirismSupernatural.isWerewolf(biter) && (!SpeciesConfig.onlyAlphasTurn() || PackAccess.isAlpha(PackAccess.wolf(biter).rank()));
    }

    /** The bite takes: the villager sickens and turns at the end of the wait. A second bite does not restart it. */
    public static void bitten(net.minecraft.world.entity.LivingEntity v) {
        CompoundTag data = v.getPersistentData();
        if (data.contains(DUE)) {
            return;
        }
        data.putLong(DUE, v.level().getGameTime() + TURN_TICKS);
        v.addEffect(new MobEffectInstance(MobEffects.CONFUSION, TURN_TICKS, 0));
        v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, TURN_TICKS, 0));
    }

    public static boolean turning(net.minecraft.world.entity.LivingEntity v) {
        return v.getPersistentData().contains(DUE);
    }

    static void tick(net.minecraft.world.entity.LivingEntity v) {
        if (v.level().getGameTime() < v.getPersistentData().getLong(DUE)) {
            return;
        }
        v.getPersistentData().remove(DUE);
        if (v.getRandom().nextDouble() < SpeciesConfig.alphaBiteDeathChance()) {
            v.hurt(v.damageSources().source(AlphaBite.REJECTED_BITE), Float.MAX_VALUE);
            return;
        }
        if (v instanceof Villager villager) {
            turn(villager);
        } else if (v instanceof net.minecraft.world.entity.npc.WanderingTrader trader) {
            turn(trader);
        }
    }

    /** A wandering trader becomes a werewolf one, keeping its trades and how long it stays. Public for the GameTests. */
    public static net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfWanderingTrader turn(net.minecraft.world.entity.npc.WanderingTrader t) {
        var w = t.convertTo(HybridMobs.WEREWOLF_WANDERING_TRADER.get(), true);
        if (w == null) {
            return null;
        }
        w.overrideOffers(t.getOffers().copy());
        w.setDespawnDelay(t.getDespawnDelay());
        if (t.level() instanceof ServerLevel level) {
            level.playSound(null, w.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 1f, 1f);
        }
        return w;
    }

    /** The villager becomes a werewolf villager, keeping its profession, level, trades, experience and gossip. Public for the GameTests. */
    public static WerewolfVillager turn(Villager v) {
        WerewolfVillager w = v.convertTo(HybridMobs.WEREWOLF_VILLAGER.get(), true);
        if (w == null) {
            return null;
        }
        w.setVillagerData(v.getVillagerData());
        w.setGossips(v.getGossips().store(net.minecraft.nbt.NbtOps.INSTANCE));
        w.setOffers(v.getOffers().copy());
        w.setVillagerXp(v.getVillagerXp());
        if (v.level() instanceof ServerLevel level) {
            level.playSound(null, w.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 1f, 1f);
        }
        return w;
    }
}
