package net.ofatech.supernaturalbloodlines.parts.speciesrites.rite;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;
import net.ofatech.supernaturalbloodlines.core.rite.ForcedRiteRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.line.Imprisonment;
import net.ofatech.supernaturalbloodlines.parts.species.original.Downed;
import net.ofatech.supernaturalbloodlines.parts.species.skill.TargetChecks;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.RiteTargets;
import net.ofatech.supernaturalbloodlines.shared.rite.ForcedRiteProbe;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * Forced rites (R516): a rite that asks the one on the centre to sneak can instead be forced on someone who cannot resist, for more power. The server
 * side of {@link ForcedRiteRules}: who is helpless, whether PvP and claims allow it (asked as the blow they would be, as force-feeding is, R208), the
 * NPC Original a blood rite may take from, the cost factor the altar charges, and the one line the victim is told. A refusal about the target still
 * goes through {@code RiteTargets.refuseAbout}: the caster never learns anything from it (R362).
 */
public final class ForcedRites {
    public static final String FORCED_ON = "supernaturalbloodlines.rite.forced_on";

    private ForcedRites() {
    }

    /** Down, desiccated, in a closed Mountain Ash ring, or at or under {@code force_feed_health_limit} of their health. */
    public static boolean helpless(LivingEntity target) {
        return ForcedRiteRules.helpless(downed(target), desiccated(target), ForcedRiteProbe.inClosedRing(target),
                target.getHealth() / target.getMaxHealth(), (float) SpeciesConfig.forceFeedHealthLimit()); // in float, as force-feeding compares: 30% of 20 is at the limit
    }

    private static boolean downed(LivingEntity t) {
        return t instanceof ServerPlayer p && (Downed.isDowned(p) || TargetChecks.inVampirismDying(p));
    }

    private static boolean desiccated(LivingEntity t) {
        return t.hasData(SpeciesRegistries.NPC_OPEN) && t.getData(SpeciesRegistries.NPC_OPEN)
                || BuiltInRegistries.MOB_EFFECT.getHolder(Imprisonment.DESICCATED).map(t::hasEffect).orElse(false);
    }

    /**
     * Whether a rite {@code caster} works on {@code target} is forced: the switch is on, the target is someone else who does not sneak and cannot resist,
     * and PvP, friendly fire and claims would allow a blow from the caster. A target who sneaks is willing, not forced.
     */
    public static boolean forces(ServerPlayer caster, LivingEntity target) {
        if (caster == target || target.isShiftKeyDown() || TargetChecks.untouchable(target)) {
            return false;
        }
        if (!ForcedRiteRules.mayForce(SpeciesConfig.forcedRites(), false, false, helpless(target))) {
            return false;
        }
        // a downed or desiccated one is not probed: our own rules cancel every blow on them, so the probe would only ever say no
        boolean noProbe = downed(target) || desiccated(target);
        return TargetChecks.mayAttack(caster, target) && (noProbe || TargetChecks.damageWouldLand(target, caster.damageSources().playerAttack(caster), TargetChecks.PROBE));
    }

    /** The NPC Original on the centre block, if one stands there (a blood rite may take blood from one). */
    public static Optional<LivingEntity> npcOriginal(ServerLevel level, BlockPos pos) {
        Vec3 centre = Vec3.atBottomCenterOf(pos);
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).expandTowards(0, 1, 0),
                        e -> e.isAlive() && !(e instanceof ServerPlayer) && e.hasData(SpeciesRegistries.ORIGINAL_ROOT)
                                && NpcOriginal.byId(e.getData(SpeciesRegistries.ORIGINAL_ROOT)).isPresent()).stream()
                .min(Comparator.comparingDouble(e -> net.ofatech.supernaturalbloodlines.compat.sable.SableWorld.distSqr(e, centre)));
    }

    /**
     * The altar-cost factor of a rite about to start at {@code chalk}: {@code forced_rite_cost_multiplier} when the rite is one that can be forced and
     * the one it would work on is being forced, else 1. Read when the rite is paid for, before it starts, so it asks what the rite itself will ask.
     */
    public static double costFactor(Level level, BlockPos chalk, UUID caster, String ritePath) {
        if (caster == null || !(level instanceof ServerLevel sl) || !ForcedRiteRules.forcible(ritePath) || !SpeciesConfig.forcedRites()
                || !(sl.getPlayerByUUID(caster) instanceof ServerPlayer performer)) {
            return 1.0;
        }
        Optional<? extends LivingEntity> target = ForcedRiteRules.bloodRite(ritePath) ? npcOriginal(sl, chalk).or(() -> RiteTargets.centrePlayer(sl, chalk))
                : RiteTargets.centrePlayer(sl, chalk);
        return target.isPresent() && forces(performer, target.get()) ? SpeciesConfig.forcedRiteCostMultiplier() : 1.0;
    }

    /**
     * A blood rite with an NPC Original on the centre and no player there (R516): the blood of one who cannot resist, sealed as that Original's own (their
     * root id, their kind: Klaus an Original hybrid), as the bottles they drop are (R369). The Rite of Hybrid's Blood takes only Klaus's. Anything else, a
     * healthy one included, makes nothing: the rite says the one generic line and the ingredients come back.
     *
     * @return whether a bottle was made
     */
    public static boolean npcBlood(ServerLevel level, BlockPos pos, ServerPlayer caster, LivingEntity npc, boolean hybridBlood) {
        NpcOriginal which = NpcOriginal.byId(npc.getData(SpeciesRegistries.ORIGINAL_ROOT)).orElse(null);
        BloodKind kind = which == null ? null : BloodKind.ofNpc(which);
        if (which == null || !forces(caster, npc) || hybridBlood && kind != BloodKind.ORIGINAL_HYBRID) {
            return false;
        }
        ItemStack blood = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        BloodStamp.write(blood, new BloodSource(which.uuid(), npc.getName().getString(), true, kind));
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, blood));
        return true;
    }

    /** The victim is told which rite was worked on them, never who cast it. */
    public static void tellVictim(ServerPlayer victim, String ritePath) {
        Component line = Component.translatable(FORCED_ON, Component.translatable("rite.supernaturalbloodlines." + ritePath));
        RiteTell.notice(victim, line);
    }

    /** The rite path that gives each gene. */
    public static String riteOfGene(String gene) {
        return switch (gene) {
            case net.ofatech.supernaturalbloodlines.core.bloodline.Genes.WITCH -> "rite_of_kindred_magic";
            case net.ofatech.supernaturalbloodlines.core.bloodline.Genes.SIPHONER -> "rite_of_the_drained_vessel";
            case net.ofatech.supernaturalbloodlines.core.bloodline.Genes.WEREWOLF -> "rite_of_the_moonblood";
            default -> "rite_of_the_old_blood";
        };
    }
}
