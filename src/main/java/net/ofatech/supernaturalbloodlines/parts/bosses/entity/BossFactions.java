package net.ofatech.supernaturalbloodlines.parts.bosses.entity;

import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.boss.FactionRules;
import net.ofatech.supernaturalbloodlines.core.boss.FactionRules.Side;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossesConfig;
import org.jetbrains.annotations.Nullable;

/**
 * What side a boss, a pack wolf or a vampire mob is on, and the three things that follow (R530, R531): our bosses are held by mountain ash
 * (Elijah, Mikael, Klaus, Rebekah, Kol, Finn, Deucalion, Peter; the Beast has its own switch; the Host and the Spirit pass),  a boss is never taken below half its health by another side's creature.
 * Players are not here: every boss already has its own way with them.
 */
public final class BossFactions {
    private BossFactions() {
    }

    /** The side of a boss, or of a mob a faction mod made (vampires are {@link Side#VAMPIRE}, any other vampire or werewolf type is {@link Side#WEREWOLF}); null for everyone else. */
    @Nullable
    public static Side side(Entity e) {
        if (e instanceof Player) {
            return null;
        }
        if (e instanceof GevaudanHostEntity) {
            return null; // cannot be hurt, and not yet a beast: nobody picks him as a foe
        }
        if (e instanceof BossNpc boss) {
            return FactionRules.of(boss.boss());
        }
        if (Supernatural.isVampiric(e)) {
            return Side.VAMPIRE;
        }
        return Supernatural.isPrey(e) ? Side.WEREWOLF : null;
    }

    /** Whether {@code other} is somebody {@code self} goes for: a foe of its side, alive, and not a lying Original. */
    static boolean foe(Mob self, LivingEntity other) {
        if (other == self || !other.isAlive() || other.isInvulnerable() || other instanceof NpcOriginalBoss lying && lying.isDesiccated()) {
            return false;
        }
        return FactionRules.foes(side(self), side(other));
    }

    /** Whoever is on the other side of the boss, within sight; runs only while {@code boss_faction_fights} is on and {@code gate} says the boss is fighting. */
    public static final class FoeGoal extends NearestAttackableTargetGoal<LivingEntity> {
        private final BooleanSupplier gate;

        public FoeGoal(Mob mob, BooleanSupplier gate) {
            super(mob, LivingEntity.class, 10, true, false, other -> foe(mob, other));
            this.gate = gate;
        }

        public FoeGoal(Mob mob) {
            this(mob, () -> true);
        }

        @Override
        public boolean canUse() {
            return BossesConfig.factionFights() && gate.getAsBoolean() && super.canUse();
        }
    }

    public static void register() {
        // mountain ash holds our bosses (the Host passes; the Beast has its own registration and switch)
        Supernatural.registerAshBound(e -> e instanceof BossNpc && !(e instanceof BeastEntity) && !(e instanceof GevaudanHostEntity));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, false, LivingIncomingDamageEvent.class, BossFactions::capBossBlow);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof net.minecraft.world.entity.PathfinderMob hunter && hunter.getType().is(HUNTERS)) {
                hunter.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(hunter, LivingEntity.class, 10, true, false, BossFactions::huntedWolf));
            }
        });
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> HUNTERS = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE, net.minecraft.resources.ResourceLocation.parse("vampirism:hunter"));

    /** Owner 2026-12-10: Vampirism's hunters hunt a werewolf boss once it has turned into the wolf (in its man's form it passes). */
    public static boolean huntedWolf(LivingEntity e) {
        return e instanceof ShiftBody s && !(e instanceof KlausEntity) && s.form() == net.ofatech.supernaturalbloodlines.core.boss.BossForm.BEAST;
    }

    /** Before the Originals' own rule, so a blow from a wolf cannot be the one that desiccates (and pays a reward to nobody). */
    private static void capBossBlow(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof BossNpc boss && !boss.level().isClientSide && e.getSource().getEntity() instanceof LivingEntity attacker
                && !(attacker instanceof Player) && attacker != boss && BossesConfig.factionFights() && FactionRules.foes(side(boss), side(attacker))) {
            float capped = FactionRules.capBlow(e.getAmount(), boss.getHealth(), boss.getMaxHealth());
            if (capped <= 0.0F) {
                e.setCanceled(true);
            } else {
                e.setAmount(capped);
            }
        }
    }
}
