package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.boss.ElixirRules;
import net.ofatech.supernaturalbloodlines.core.death.FinalDeath;
import net.ofatech.supernaturalbloodlines.core.hunter.EightLives;
import net.ofatech.supernaturalbloodlines.core.hunter.MagicResist;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineDeath;

/**
 * Eight Lives (R823 to R825). A holder's death that is not final is cancelled at HIGH, before the Resurrection Ring and the Elixir (R829): they burn,
 * come back at the spot with full health, and a life is spent; each life used stacks an attack, speed and health bonus. The last death is real: it ends
 * the state and every vampire-blooded creature they marked takes the heavy blow. Offensive magic is cut by 75% ({@link MagicResist}).
 */
public final class EightLivesRuntime {
    public static final ResourceLocation ATTACK_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "eight_lives_attack");
    public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "eight_lives_speed");
    public static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "eight_lives_health");
    public static final String BURNED = "supernaturalbloodlines.eight_lives.burned";
    public static final String LAST = "supernaturalbloodlines.eight_lives.last";
    public static final String ENDED = "supernaturalbloodlines.eight_lives.ended";
    static final int GRACE_TICKS = 60;

    private EightLivesRuntime() {
    }

    public static void register() {
        MagicResist.register(e -> e instanceof Player p && holds(p));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, LivingDeathEvent.class, EightLivesRuntime::onDeath);
        // LOWEST and not cancelled: the death stood after the Ring and the Elixir had their say
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, EightLivesRuntime::onFinalDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingIncomingDamageEvent.class, EightLivesRuntime::onMagic);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncIfPlayer(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncIfPlayer(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncIfPlayer(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 200 == 0) {
                queued(e.getServer());
            }
        });
    }

    public static boolean holds(LivingEntity e) {
        return SpeciesConfig.eightLives() && EightLives.holds(PhoenixRegistries.lives(e));
    }

    /** Gives a player Eight Lives (the rite, a command, a test); false when they already hold them. */
    public static boolean grant(ServerPlayer p) {
        if (EightLives.holds(PhoenixRegistries.lives(p))) {
            return false;
        }
        p.setData(PhoenixRegistries.EIGHT_LIVES, EightLives.START);
        sync(p);
        return true;
    }

    private static void syncIfPlayer(Player p) {
        if (p instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    /** Idempotent: makes the three bonuses match the lives used. */
    public static void sync(ServerPlayer p) {
        int used = holds(p) ? EightLives.used(PhoenixRegistries.lives(p)) : 0;
        apply(p, Attributes.ATTACK_DAMAGE, ATTACK_ID, EightLives.attackBonus(used), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(p, Attributes.MOVEMENT_SPEED, SPEED_ID, EightLives.speedBonus(used), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(p, Attributes.MAX_HEALTH, HEALTH_ID, EightLives.healthBonus(used), AttributeModifier.Operation.ADD_VALUE);
    }

    private static void apply(ServerPlayer p, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance a = p.getAttribute(attribute);
        if (a == null) {
            return;
        }
        AttributeModifier current = a.getModifier(id);
        if (amount == 0) {
            if (current != null) {
                a.removeModifier(id);
            }
        } else if (current == null || current.amount() != amount || current.operation() != operation) {
            a.removeModifier(id);
            a.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /** What kind of death this is, for what a life may save: the Elixir's own classification. */
    static ElixirRules.Kind kindOf(DamageSource source) {
        return ElixirRules.classify(source.is(LineDeath.DAMAGE_TYPE), source.is(DamageTypes.GENERIC_KILL), false, false, source.is(DamageTypes.FELL_OUT_OF_WORLD));
    }

    private static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide || !holds(p)) {
            return;
        }
        int left = PhoenixRegistries.lives(p);
        if (FinalDeath.is(p) || !EightLives.saves(kindOf(e.getSource())) || !EightLives.revives(left)) {
            return; // a chosen death, /kill, the void, a line death, or the last life: it stands
        }
        e.setCanceled(true);
        p.setData(PhoenixRegistries.EIGHT_LIVES, EightLives.after(left));
        sync(p);
        burn(p);
        p.setHealth(p.getMaxHealth());
        p.displayClientMessage(Component.translatable(EightLives.isFinal(EightLives.after(left)) ? LAST : BURNED, EightLives.after(left)), true);
    }

    private static void burn(ServerPlayer p) {
        p.removeAllEffects();
        p.clearFire();
        p.invulnerableTime = GRACE_TICKS;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, GRACE_TICKS, 4, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, GRACE_TICKS, 0, false, false));
        if (p.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.8, 0.4, 0.06);
            level.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 12, 0.4, 0.5, 0.4, 0.0);
            level.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
    }

    /** The death that stood: the lives end and everyone the holder marked is hurt. */
    private static void onFinalDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().isClientSide || !holds(p)) {
            return;
        }
        p.setData(PhoenixRegistries.EIGHT_LIVES, 0);
        sync(p);
        finalBlow(p.server, p.getUUID());
    }

    /** Every creature the holder marked takes the heavy blow now, or when it is next here; all their marks end. */
    public static void finalBlow(MinecraftServer server, UUID holder) {
        PhoenixData data = PhoenixData.get(server);
        long now = PhoenixSword.now(server);
        for (UUID id : data.unmarkAll(holder)) {
            LivingEntity target = PhoenixSword.find(server, id);
            if (target == null) {
                data.queueHeavy(id, now + PhoenixRules.PENDING_TICKS);
            } else {
                heavy(target);
                target.removeEffect(PhoenixRegistries.PHOENIX_SCAR);
            }
        }
    }

    /** 70% of the maximum health, never the last point. */
    static void heavy(LivingEntity target) {
        float amount = PhoenixRules.finalDamage(target.getHealth(), target.getMaxHealth());
        if (amount > 0) {
            // exact and never lethal: armour and resistance do not touch it (the amount leaves at least one point)
            target.setHealth(target.getHealth() - amount);
            target.level().broadcastEntityEvent(target, (byte) 2);
        }
    }

    /** The queued blows whose targets are loaded now. */
    static void queued(MinecraftServer server) {
        PhoenixData data = PhoenixData.get(server);
        long now = PhoenixSword.now(server);
        data.expirePending(now);
        for (UUID id : List.copyOf(data.pendingIds())) {
            LivingEntity target = PhoenixSword.find(server, id);
            if (target != null && data.takePending(id, now)) {
                heavy(target);
                target.removeEffect(PhoenixRegistries.PHOENIX_SCAR);
            }
        }
    }

    private static void onMagic(LivingIncomingDamageEvent e) {
        if (e.getSource().is(PhoenixRegistries.OFFENSIVE_MAGIC) && MagicResist.resists(e.getEntity())) {
            e.setAmount(MagicResist.cut(e.getAmount()));
        }
    }
}
