package net.ofatech.supernaturalbloodlines.parts.bosses.entity;

import java.util.Collection;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.bosses.deal.Deals;
import net.ofatech.supernaturalbloodlines.shared.factionguide.BestiaryCredit;

/**
 * The Bestiary's defeat for a boss killed by a blow (spec 7.4), one rule for all of them: nothing for a command or the void ({@link BestiaryCredit#counts}),
 * and the killer is the player behind the blow, a minion's lord too. The Beast passes {@code counts} through {@code BeastDirector} instead, as its collapse
 * can also come from the watch, with no blow.
 */
public final class BossCredit {
    private BossCredit() {
    }

    public static void defeated(ServerLevel level, LivingEntity boss, DamageSource source, Collection<UUID> tally) {
        if (BestiaryCredit.counts(source)) {
            BestiaryCredit.defeated(level, BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()).toString(), boss.blockPosition(), tally,
                    Deals.playerBehind(level.getServer(), source.getEntity()));
        }
    }
}
