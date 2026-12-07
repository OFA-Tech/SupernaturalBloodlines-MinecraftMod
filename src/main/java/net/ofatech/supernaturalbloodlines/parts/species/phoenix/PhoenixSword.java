package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.hunter.HunterEvents;

/**
 * The Phoenix Sword (R820 to R822). A blow with it that leaves a vampire-blooded creature alive marks it with the X; a blow that would kill it traps the
 * soul: an NPC drops a Phoenix Soul, a player respawns haunted. An Original is marked but never trapped. The marks are in {@link PhoenixData}.
 */
public final class PhoenixSword {
    public static final String MARKED = "supernaturalbloodlines.phoenix.marked";
    public static final String SOUL_TRAPPED = "supernaturalbloodlines.phoenix.trapped";
    public static final String HAUNTED_TELL = "supernaturalbloodlines.phoenix.haunted";

    private PhoenixSword() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDamageEvent.Post.class, PhoenixSword::onDamaged);
        // LOW and not cancelled: only a real death counts; Vampirism's dying state cancels the first lethal blow and the real one comes later
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, LivingDeathEvent.class, PhoenixSword::onDeath);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> hauntIfOwed(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> hauntIfOwed(e.getEntity()));
    }

    static boolean holdsSword(LivingEntity e) {
        return e.getMainHandItem().is(PhoenixRegistries.PHOENIX_SWORD.get());
    }

    /** A melee blow by a player whose main hand is the sword. */
    private static Player stabber(DamageSource source) {
        return source.getDirectEntity() instanceof Player p && source.getEntity() == p && holdsSword(p) ? p : null;
    }

    static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    public static boolean isOriginal(LivingEntity e) {
        if (e instanceof Player p) {
            Species s = BloodlineAccess.get(p).species();
            return s == Species.ORIGINAL || s == Species.ORIGINAL_HYBRID;
        }
        return e.hasData(SpeciesRegistries.ORIGINAL_ROOT) && !e.getData(SpeciesRegistries.ORIGINAL_ROOT).isEmpty();
    }

    private static void onDamaged(LivingDamageEvent.Post e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || !SpeciesConfig.phoenixSword()) {
            return;
        }
        Player attacker = stabber(e.getSource());
        if (attacker == null || attacker == victim || !Supernatural.isVampiric(victim)) {
            return;
        }
        MinecraftServer server = victim.getServer();
        PhoenixData data = PhoenixData.get(server);
        if (PhoenixRules.lethal(victim.getHealth())) {
            if (PhoenixRules.trappable(true, isOriginal(victim))) {
                data.trap(victim.getUUID(), now(server));
                if (attacker instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable(SOUL_TRAPPED, victim.getDisplayName()), true);
                }
            }
            return;
        }
        data.mark(victim.getUUID(), attacker.getUUID());
        applyScar(victim, data, now(server));
        if (attacker instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable(MARKED, victim.getDisplayName()), true);
        }
    }

    private static void onDeath(LivingDeathEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        PhoenixData data = PhoenixData.get(victim.getServer());
        long now = now(victim.getServer());
        data.unmark(victim.getUUID());
        victim.removeEffect(PhoenixRegistries.PHOENIX_SCAR);
        if (!data.takeTrap(victim.getUUID(), now) || !SpeciesConfig.phoenixSword()) {
            return;
        }
        if (victim instanceof Player) {
            data.haunt(victim.getUUID(), now + PhoenixRules.HAUNT_TICKS);
        } else if (victim.level() instanceof ServerLevel) {
            victim.spawnAtLocation(new ItemStack(PhoenixRegistries.PHOENIX_SOUL.get()));
        }
    }

    /** The haunted effect for what is left of the haunting; at respawn after the death and at login. */
    public static void hauntIfOwed(Player p) {
        if (!(p instanceof ServerPlayer sp) || p.level().isClientSide) {
            return;
        }
        PhoenixData data = PhoenixData.get(sp.server);
        long left = PhoenixRules.ticksLeft(data.hauntedUntil(sp.getUUID()), now(sp.server));
        if (left <= 0) {
            data.clearHaunt(sp.getUUID());
            return;
        }
        if (!SpeciesConfig.phoenixSword()) {
            return;
        }
        MobEffectInstance have = sp.getEffect(PhoenixRegistries.HAUNTED);
        if (have == null || have.getDuration() < left - 20) {
            sp.addEffect(new MobEffectInstance(PhoenixRegistries.HAUNTED, (int) left, HauntedEffect.AMPLIFIER, false, true, true));
            sp.displayClientMessage(Component.translatable(HAUNTED_TELL), true);
        }
    }

    /** Puts the scar effect on a marked creature, shown or (under herb paste) hidden; takes it off when the mark is gone or the switch is off. */
    public static void applyScar(LivingEntity target, PhoenixData data, long now) {
        PhoenixData.Mark mark = data.markOf(target.getUUID());
        if (mark == null || !SpeciesConfig.phoenixSword()) {
            target.removeEffect(PhoenixRegistries.PHOENIX_SCAR);
            return;
        }
        boolean hidden = PhoenixRules.hidden(mark.hiddenUntil(), now);
        MobEffectInstance have = target.getEffect(PhoenixRegistries.PHOENIX_SCAR);
        if (have == null || have.isVisible() == hidden) {
            target.removeEffect(PhoenixRegistries.PHOENIX_SCAR);
            target.addEffect(new MobEffectInstance(PhoenixRegistries.PHOENIX_SCAR, MobEffectInstance.INFINITE_DURATION, 0, false, !hidden, !hidden));
        }
    }

    /** After the paste: the carrier's own effect follows at once. */
    static void refreshScar(ServerPlayer p) {
        applyScar(p, PhoenixData.get(p.server), now(p.server));
    }

    /** A creature by id: an online player first (tests keep mock players out of the level), then any loaded level. */
    public static LivingEntity find(MinecraftServer server, UUID id) {
        for (ServerPlayer p : HunterEvents.online(server)) {
            if (p.getUUID().equals(id)) {
                return p;
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(id);
            if (e instanceof LivingEntity living && living.isAlive()) {
                return living;
            }
        }
        return null;
    }
}
