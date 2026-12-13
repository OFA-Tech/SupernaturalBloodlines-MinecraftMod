package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.supernatural.BiteProtection;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HumanLikeBlood;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TurningFeed;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.CommonHooks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.hud.BiteAction;
import net.ofatech.supernaturalbloodlines.core.hud.BiteContext;
import net.ofatech.supernaturalbloodlines.core.hud.BiteRules;
import net.ofatech.supernaturalbloodlines.parts.hud.HudConfig;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HybridBiteSkills;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed;
import net.ofatech.supernaturalbloodlines.shared.supernatural.RipperFeedHook;

/**
 * The server side of the Bite action. {@link BiteRules} picks what the bite does from the player's form, then this class resolves the
 * target (same level, within {@code bite_reach}, in sight, alive, not the player) and does it. Every refusal is an action bar line with a
 * {@code supernaturalbloodlines.hud.bite.*} key. One bite per {@link #COOLDOWN_TICKS}.
 */
public final class BiteService {
    public static final String KEY = "supernaturalbloodlines.hud.bite.";
    public static final int COOLDOWN_TICKS = 20;
    public static final float HYBRID_BITE_DAMAGE = 2f;
    public static final int HYBRID_BITE_BLOOD = 2;
    /** The saturation a vampire creature's blood carries (Vampirism's creatures carry 1); the Augustine diet doubles it. */
    public static final float VAMPIRE_BLOOD_SATURATION = 1f;
    public static final float TURNING_BITE_DAMAGE = 1f;
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "turning_bite"));

    /** @param refusal the lang key that explains why nothing happened, null when the bite happened */
    public record Result(BiteAction action, String refusal) {
        public boolean ok() {
            return refusal == null;
        }
    }

    /** Something that follows a bite that worked (the Tensura Drain link): the player, what the bite did, and who was bitten. */
    @FunctionalInterface
    public interface AfterBite {
        void bitten(ServerPlayer p, BiteAction action, LivingEntity target);
    }

    private static final Map<UUID, Long> LAST_BITE = new ConcurrentHashMap<>();
    private static final java.util.List<AfterBite> AFTER = new java.util.concurrent.CopyOnWriteArrayList<>();

    private BiteService() {
    }

    public static void afterBite(AfterBite hook) {
        AFTER.add(hook);
    }

    /** A hybrid's held feed (owner 2026-12-09): while the key is held it sips again every {@link #SIP_TICKS}, as Vampirism's feeding does. */
    public static final int SIP_TICKS = 20;
    private static final Map<UUID, Integer> FEEDING = new ConcurrentHashMap<>();

    public static void register() {
        MobBloodPools.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            LAST_BITE.remove(e.getEntity().getUUID());
            FEEDING.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && FEEDING.containsKey(p.getUUID())) {
                tickFeed(p);
            }
        });
    }

    /** The hybrid is drinking now (the crosshair, the tests). */
    public static boolean feeding(Player p) {
        return FEEDING.containsKey(p.getUUID());
    }

    /** One step of a held feed: a sip each {@link #SIP_TICKS}; the feed ends when the victim leaves reach or sight, runs dry, or the thirst is full. */
    public static void tickFeed(ServerPlayer p) {
        Integer id = FEEDING.get(p.getUUID());
        Entity found = id == null ? null : p.level().getEntity(id);
        if (!(found instanceof LivingEntity target) || !target.isAlive() || !holds(actionFor(p), target)
                || p.distanceTo(target) > HudConfig.biteReach() || !p.hasLineOfSight(target)) {
            FEEDING.remove(p.getUUID());
            return;
        }
        // the victim is held as Vampirism holds one it feeds on
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 20, 7, false, false));
        if (p.serverLevel().getGameTime() - LAST_BITE.getOrDefault(p.getUUID(), 0L) < SIP_TICKS) {
            return;
        }
        BiteAction action = actionFor(p);
        String refusal = action == BiteAction.HYBRID_FEED ? hybridFeed(p, target) : storeDrink(p, target);
        if (refusal != null) {
            FEEDING.remove(p.getUUID());
            p.displayClientMessage(Component.translatable(refusal), true);
            return;
        }
        LAST_BITE.put(p.getUUID(), p.serverLevel().getGameTime());
        for (AfterBite hook : AFTER) {
            hook.bitten(p, action, target);
        }
    }

    /** A bite that goes on while the key is held: a hybrid's feed, and a Vampirism vampire drinking from a creature of our store (Vampirism's own feeding holds the rest). */
    private static boolean holds(BiteAction action, LivingEntity target) {
        return action == BiteAction.HYBRID_FEED || action == BiteAction.VAMPIRISM_DRINK && VampirismBite.ourStore(target);
    }

    public static boolean usable() {
        return ModList.get().isLoaded("vampirism");
    }

    /** Private: it links Vampirism, so only {@link #actionFor}, which checks that Vampirism is installed, may call it. */
    private static BiteContext context(Player p) {
        ResourceLocation faction = VampirismBite.factionId(p);
        boolean werewolf = VampirismBite.WEREWOLF.equals(faction);
        boolean wolfForm = werewolf && ModList.get().isLoaded("werewolves") && WerewolfBite.wolfForm(p);
        boolean vampire = VampirismBite.VAMPIRE.equals(faction);
        return new BiteContext(werewolf, wolfForm, vampire, HybridFeed.isHybrid(p), BloodlineAccess.get(p).inTurning(), p instanceof ServerPlayer sp ? TurningFeed.canFeed(sp) : BloodlineAccess.get(p).inTurning() && !werewolf);
    }

    /** What a press would do now. NONE without Vampirism: every row needs it. */
    public static BiteAction actionFor(Player p) {
        return usable() ? BiteRules.decide(context(p)) : BiteAction.NONE;
    }

    /** The player is a type that can bite: the same rule a press follows ({@link #actionFor}), so a human with nothing to bite with is not. */
    public static boolean canBite(Player p) {
        return actionFor(p) != BiteAction.NONE;
    }

    /** Ticks until the next bite, 0 when ready. */
    public static int cooldownLeft(ServerPlayer p) {
        Long last = LAST_BITE.get(p.getUUID());
        return last == null ? 0 : (int) Math.max(0, last + COOLDOWN_TICKS - p.serverLevel().getGameTime());
    }

    public static Result press(ServerPlayer p, int targetId) {
        Result r = doPress(p, targetId);
        if (!r.ok()) {
            p.displayClientMessage(Component.translatable(r.refusal()), true);
        } else {
            LAST_BITE.put(p.getUUID(), p.serverLevel().getGameTime());
        }
        return r;
    }

    /** The key was released: Vampirism's feeding ends. */
    public static void release(ServerPlayer p) {
        FEEDING.remove(p.getUUID());
        // ends whatever feeding this press started, even if the form (and so actionFor) has changed since: the feeding is Vampirism's own and must always end
        if (usable()) {
            VampirismBite.end(p);
        }
    }

    private static Result doPress(ServerPlayer p, int targetId) {
        if (p.isSpectator() || !p.isAlive() || p.isSleeping()) {
            return new Result(BiteAction.NONE, KEY + "cannot_bite");
        }
        if (BiteProtection.biterBlocked(p)) {
            return new Result(BiteAction.NONE, KEY + "cannot_bite");
        }
        BiteAction action = actionFor(p);
        if (action == BiteAction.NONE) {
            return new Result(action, KEY + (usable() ? "none" : "needs_vampirism"));
        }
        if (cooldownLeft(p) > 0) {
            return new Result(action, KEY + "cooldown");
        }
        Entity found = targetId < 0 ? null : p.level().getEntity(targetId);
        if (!(found instanceof LivingEntity target) || !target.isAlive() || target == p) {
            return new Result(action, KEY + "no_target");
        }
        // Vampirism's own biteEntity silently ignores a target beyond the player's interaction range, which would look like a bite that worked
        double reach = HudConfig.biteReach();
        if (action == BiteAction.VAMPIRISM_DRINK) {
            reach = Math.min(reach, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
        }
        if (p.distanceTo(target) > reach) {
            return new Result(action, KEY + "out_of_reach");
        }
        if (!p.hasLineOfSight(target)) {
            return new Result(action, KEY + "no_line_of_sight");
        }
        String refusal = switch (action) {
            case WEREWOLF_BITE -> ModList.get().isLoaded("werewolves")
                    ? (!WerewolfBite.wolfForm(p) && venomTarget(target) ? venomBite(p, target) : WerewolfBite.bite(p, target)) : KEY + "none";
            case VAMPIRISM_DRINK -> VampirismBite.ourStore(target) ? storeDrink(p, target) : VampirismBite.start(p, target);
            case HYBRID_FEED -> hybridFeed(p, target);
            case TURNING_BITE -> turningBite(p, target);
            default -> KEY + "none";
        };
        if (refusal == null) {
            if (holds(action, target)) {
                FEEDING.put(p.getUUID(), target.getId());
            }
            for (AfterBite hook : AFTER) {
                hook.bitten(p, action, target);
            }
        }
        return new Result(action, refusal);
    }

    /** A human in the turning bites a human-like creature: it bleeds 1 (of a bite damage source, so the player is the attacker), and the turning is fed. */
    private static String turningBite(ServerPlayer p, LivingEntity target) {
        if (!HumanLikeBlood.test(target)) {
            return KEY + "not_human";
        }
        if (!CommonHooks.onPlayerAttackTarget(p, target)) {
            return KEY + "cannot_bite_target";
        }
        if (!target.hurt(new DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), p), TURNING_BITE_DAMAGE)) {
            return KEY + "cannot_bite_target";
        }
        p.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8f, 0.6f);
        TurningFeed.feed(p);
        return null;
    }

    /**
     * Our own feeding for a hybrid type in human form: the victim bleeds 2 and loses {@link #HYBRID_BITE_BLOOD} of its Vampirism blood (a drained
     * victim gives nothing, so a hybrid cannot farm one creature), so Venom (R42) poisons a vampire by itself, then +5 thirst.
     */
    private static String hybridFeed(ServerPlayer p, LivingEntity target) {
        if (BloodlineAccess.get(p).thirst() >= HybridFeed.MAX_THIRST) {
            return KEY + "thirst_full";
        }
        if (VampirismBite.blood(target) <= 0) {
            return KEY + "no_blood";
        }
        if (MobBloodPools.werewolf(target)) {
            return vervainBlood(p);
        }
        if (MobBloodPools.hunter(target)) {
            return hunterBlood(p, target);
        }
        // claim and PvP mods answer to the attack event; a victim they protect is not bitten
        if (!CommonHooks.onPlayerAttackTarget(p, target)) {
            return KEY + "cannot_bite_target";
        }
        boolean poisonous = VampirismBite.poisonous(target);
        // a creature Vampirism keeps blood for loses it as Vampirism's own feeding takes it (no hit, so no knockback); anything else bleeds without being pushed
        int taken = VampirismBite.sip(p, target);
        if (taken < 0) {
            if (!VampirismBite.hurtInPlace(target, p.damageSources().playerAttack(p), HYBRID_BITE_DAMAGE)) {
                return KEY + "cannot_bite_target";
            }
            taken = VampirismBite.drain(target, HYBRID_BITE_BLOOD);
        }
        if (poisonous) {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 300, 1));
        }
        RipperFeedHook.bite(p, target);
        HybridFeed.feed(p, target, HybridBiteSkills.blood(p, target, taken)); // R613: Keen Fangs and Predator's Thirst, as on Vampirism's own feed
        sipLook(p, target);
        net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.used(p); // each sip of the hold keeps the eyes lit
        return null;
    }

    /** Owner 2026-12-09/10: Vampirism's sip: the victim held (Slowness VIII), the drinker slowed (Slowness V), blood flying into the drinker, the feeding sound. */
    private static void sipLook(ServerPlayer p, LivingEntity target) {
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 20, 7, false, false));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 25, 4, false, false));
        var feeding = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.parse("vampirism:entity.vampire_feeding"));
        if (feeding != null) {
            p.level().playSound(null, p.blockPosition(), feeding, SoundSource.PLAYERS, 1f, 1f);
        }
        VampirismBite.flyingBlood(p, target);
    }

    /**
     * Owner 2026-12-10: a werewolf creature's blood is laced with vervain. Whoever drinks it is burned and weakened, as by a vervain-protected victim, and gets
     * nothing; the feed ends.
     */
    private static String vervainBlood(ServerPlayer p) {
        p.hurt(p.damageSources().magic(), 4f);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 0));
        return KEY + "vervain_blood";
    }

    /**
     * Owner 2026-12-10: a hunter's blood carries what they fight vampires with, more as they rank up ({@link VampirismBite#hunterRank}): vervain (1), then
     * garlic (2), then werewolf venom (3, an advanced hunter). The drinker gets nothing and the feed ends; vervain burns and weakens, garlic sickens a vampire
     * as Vampirism's garlic does, and the venom takes anyone it can (a hybrid kind is immune to it).
     */
    private static String hunterBlood(ServerPlayer p, LivingEntity hunter) {
        int rank = VampirismBite.hunterRank(hunter);
        if (!CommonHooks.onPlayerAttackTarget(p, hunter)) {
            return KEY + "cannot_bite_target";
        }
        VampirismBite.drain(hunter, HYBRID_BITE_BLOOD);
        vervainBlood(p);
        if (rank >= 2) {
            net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("vampirism:garlic"))
                    .ifPresent(garlic -> p.addEffect(new net.minecraft.world.effect.MobEffectInstance(garlic, 200, 1)));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 200, 0));
        }
        if (rank >= 3 && !HybridFeed.isHybrid(p)) {
            net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hybrid_venom"))
                    .filter(venom -> !p.hasEffect(venom))
                    .ifPresent(venom -> p.addEffect(new net.minecraft.world.effect.MobEffectInstance(venom, 12000)));
        }
        return KEY + "hunter_blood_" + rank;
    }

    /** A vampire player, or a vampire-like creature (Vampirism's vampire faction, our NPC Originals): what werewolf venom reaches. */
    static boolean venomTarget(LivingEntity target) {
        return VampirismBite.VAMPIRE.equals(VampirismBite.factionOf(target)) || target.getType().is(net.ofatech.supernaturalbloodlines.shared.tags.OurTags.VENOM_VULNERABLE);
    }

    /**
     * Owner 2026-12-10: a werewolf in human form (a moon ring's wearer too) bites a vampire: no blood is drunk, but the bite is a hit that carries the venom
     * (R42v gives it to any werewolf-faction hit), without knockback.
     */
    private static String venomBite(ServerPlayer p, LivingEntity target) {
        if (!CommonHooks.onPlayerAttackTarget(p, target) || !VampirismBite.hurtInPlace(target, p.damageSources().playerAttack(p), HYBRID_BITE_DAMAGE)) {
            return KEY + "cannot_bite_target";
        }
        p.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.8f, 0.6f);
        return null;
    }

    /**
     * A Vampirism vampire drinks from a creature of our store (owner 2026-12-10). A werewolf's blood is vervain ({@link #vervainBlood}). Any vampire may drink
     * a vampire's, through Vampirism's own drink, so the rules of a vampire biting a vampire hold: it feeds only with Predator's Thirst (Mikael's skill) or
     * as an Augustine, whose diet it is (triple blood, better saturation); otherwise R20f gives nothing and costs the biter blood.
     */
    private static String storeDrink(ServerPlayer p, LivingEntity target) {
        if (VampirismBite.blood(target) <= 0) {
            return KEY + "no_blood";
        }
        if (MobBloodPools.werewolf(target)) {
            return vervainBlood(p);
        }
        if (MobBloodPools.hunter(target)) {
            return hunterBlood(p, target);
        }
        if (!MobBloodPools.vampire(target)) {
            return KEY + "cannot_bite_target";
        }
        if (!VampirismBite.wantsBlood(p)) {
            return KEY + "thirst_full";
        }
        if (!CommonHooks.onPlayerAttackTarget(p, target)) {
            return KEY + "cannot_bite_target";
        }
        int taken = VampirismBite.drain(target, HYBRID_BITE_BLOOD);
        VampirismBite.drinkInto(p, target, taken, VAMPIRE_BLOOD_SATURATION);
        sipLook(p, target);
        net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.used(p); // each sip of the hold keeps the eyes lit
        return null;
    }
}
