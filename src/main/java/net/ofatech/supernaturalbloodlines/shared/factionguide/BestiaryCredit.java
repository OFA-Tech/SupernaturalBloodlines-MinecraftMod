package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.KillCredit;
import org.jetbrains.annotations.Nullable;

/** Who gets {@code slain:} (spec 7.3, 7.4): the killer of an ordinary Bestiary creature, and the people around a boss's defeat. */
public final class BestiaryCredit {
    /** Players this near where a boss fell share its defeat. */
    public static final int NEAR = 32;

    private BestiaryCredit() {
    }

    public static void register() {
        // the last word on a death: one a totem cancelled earlier is no kill
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, BestiaryCredit::onDeath);
    }

    /** A {@code /kill}, the void or a bare {@code /damage} (generic, from nobody) is no fight: it credits nobody. */
    public static boolean counts(DamageSource s) {
        return !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD) && !(s.is(DamageTypes.GENERIC) && s.getEntity() == null);
    }

    private static void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(dead.level() instanceof ServerLevel) || !counts(e.getSource())) {
            return;
        }
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString();
        // another mod's creature is one hash lookup; ours the curated rule (no boss, no peaceful)
        if (!BestiaryCatalog.autoIds().contains(type) && !Bestiary.creditsKill(type, ModList.get()::isLoaded, EnabledParts::isEnabled)) {
            return;
        }
        ServerPlayer killer = KillCredit.playerOf(e.getSource(), dead);
        if (killer != null) {
            BestiarySaved.credit(killer, List.of(Bestiary.slain(type), FactionGuide.met(type)));
        }
    }

    /** A boss's defeat: {@code slain:} and {@code met:} for every online player of {@code tally}, the killer, and every player within {@link #NEAR} of {@code at}. */
    public static void defeated(ServerLevel level, String entityId, BlockPos at, Collection<UUID> tally, @Nullable ServerPlayer killer) {
        Set<ServerPlayer> to = new LinkedHashSet<>();
        for (UUID id : tally) {
            ServerPlayer p = KillCredit.online(level.getServer(), id);
            if (p != null) {
                to.add(p);
            }
        }
        if (killer != null) {
            to.add(killer);
        }
        for (ServerPlayer p : KillCredit.playersIn(level)) {
            if (p.blockPosition().distSqr(at) <= NEAR * NEAR) {
                to.add(p);
            }
        }
        List<String> batch = List.of(Bestiary.slain(entityId), FactionGuide.met(entityId));
        to.stream().filter(p -> !p.isSpectator()).forEach(p -> BestiarySaved.credit(p, batch));
    }
}
