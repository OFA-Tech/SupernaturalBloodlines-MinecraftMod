package net.ofatech.supernaturalbloodlines.shared.spell;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.death.DamageProbe;
import net.ofatech.supernaturalbloodlines.core.witch.TargetRules;

/**
 * R785: who a witch's spell may touch. {@link #fair} is the shared rules plus the question a claim, a duel or a PvP mod would answer to a blow;
 * {@link #resists} is the hook for creatures that shrug off offensive magic (the Eight Lives hunters of {@code feature/hunter-phoenix}).
 * <p>
 * <b>Eight Lives hook:</b> an entity resists when its type is in the entity type tag {@code supernaturalbloodlines:spell_resistant} (a data file that ships empty:
 * add NPC hunters to it) or when any predicate given to {@link #addResistance} says so (use it for a player, e.g. {@code p -> EightLives.has(p)}). Offensive
 * spells skip a resisting target; Healing, Scutum, Bulla and Deep Mist are not offensive and ignore it. Nothing here knows who resists.
 */
public final class SpellTargets {
    public static final TagKey<EntityType<?>> RESISTANT = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "spell_resistant"));
    /** The tiny amount a claim or PvP mod is asked about; nothing of it is ever dealt. */
    public static final float PROBE = 0.01F;

    private static final List<Predicate<LivingEntity>> RESISTANCE = new CopyOnWriteArrayList<>();

    private SpellTargets() {
    }

    public static void addResistance(Predicate<LivingEntity> resists) {
        RESISTANCE.add(resists);
    }

    public static void removeResistance(Predicate<LivingEntity> resists) {
        RESISTANCE.remove(resists);
    }

    /** True when this creature shrugs off offensive magic. */
    public static boolean resists(LivingEntity target) {
        if (target.getType().is(RESISTANT)) {
            return true;
        }
        for (Predicate<LivingEntity> r : RESISTANCE) {
            if (r.test(target)) {
                return true;
            }
        }
        return false;
    }

    /** The rules of {@link TargetRules} from the game's facts, then what a claim or duel would say to a blow. */
    public static boolean fair(ServerPlayer user, LivingEntity target) {
        if (target == user) {
            return false;
        }
        boolean ownPet = target instanceof OwnableEntity pet && user.getUUID().equals(pet.getOwnerUUID());
        boolean untouchable = target.isSpectator() || target instanceof Player p && p.isCreative();
        boolean isPlayer = target instanceof Player;
        boolean pvp = user.server != null && user.server.isPvpAllowed() && (!(target instanceof ServerPlayer other) || user.canHarmPlayer(other));
        if (!TargetRules.fair(target.isAlive(), target.level() == user.level(), ownPet, untouchable, isPlayer, pvp)) {
            return false;
        }
        return wouldLand(user, target);
    }

    /** Asks the incoming-damage event, as a probe that nothing counts and nothing is dealt by, whether a magic blow on {@code target} would stand. */
    public static boolean wouldLand(ServerPlayer user, LivingEntity target) {
        DamageSource source = user.damageSources().indirectMagic(user, user);
        if (target.isInvulnerableTo(source)) {
            return false;
        }
        return !DamageProbe.run(() -> NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(target, new DamageContainer(source, PROBE))).isCanceled());
    }
}
