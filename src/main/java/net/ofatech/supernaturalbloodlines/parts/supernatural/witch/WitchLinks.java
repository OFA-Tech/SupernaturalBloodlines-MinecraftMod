package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLink;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import org.jetbrains.annotations.Nullable;

/**
 * R878: the magic links between witches. Two witches (any witch kind) pool their mana for a minute: the target agrees by sneaking, and nothing else is asked of them. Kept in memory:
 * a restart ends every link. A refusal is one line whatever the cause ({@link #REFUSED}), so asking never tells what the target is; only the two who link are told each other's name.
 */
public final class WitchLinks {
    public static final ResourceLocation ACTION_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "link_magic");
    /** The cooldown key (the caster's recovery of the action). */
    public static final String KEY = "link_magic";
    /** The one refusal for every way a link fails because of its target. */
    public static final String REFUSED = WitchCasting.REFUSED + "link";
    private static final String ENDED = "supernaturalbloodlines.witch.link.ended.";

    private record Link(ServerPlayer caster, ServerPlayer partner, long until) {
    }

    private static final Map<UUID, Link> LINKS = new ConcurrentHashMap<>();
    private static volatile Integer duration;
    private static boolean installed;

    private WitchLinks() {
    }

    public static void register() {
        if (installed) {
            return;
        }
        installed = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 == 0) {
                tick(e.getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                end(p, "death");
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                end(p, "logout");
            }
        });
    }

    public static boolean linked(Player p) {
        return LINKS.containsKey(p.getUUID());
    }

    /** The witch {@code p} is linked with, or null. */
    @Nullable
    public static ServerPlayer partner(Player p) {
        Link l = LINKS.get(p.getUUID());
        return l == null ? null : l.caster().getUUID().equals(p.getUUID()) ? l.partner() : l.caster();
    }

    /** The factor on {@code p}'s spell power: 1.10 while linked. */
    public static double powerFactor(Player p) {
        return WitchLink.power(linked(p));
    }

    private static Component refuse(String reason) {
        return Component.translatable(WitchCasting.REFUSED + reason);
    }

    /**
     * The Link magic action: ends the link {@code p} is in (a cancel, whoever started it), else starts one on {@code target}. A refusal costs nothing and starts no cooldown.
     *
     * @return the refusal to show, null when it worked
     */
    @Nullable
    public static Component start(ServerPlayer p, @Nullable LivingEntity target) {
        if (!WitchMagicService.enabled()) {
            return refuse("off");
        }
        if (!WitchMagicService.witchType(p)) {
            return refuse("not_learned");
        }
        if (linked(p)) {
            end(p, "cancelled");
            return null;
        }
        if (!WitchCooldowns.ready(p, KEY)) {
            return refuse("cooldown");
        }
        if (!(target instanceof ServerPlayer t) || !t.isAlive() || linked(t) || t.level() != p.level()
                || !WitchLink.canStart(p.distanceTo(t), t.isShiftKeyDown(), WitchMagicService.witchType(t), t == p)) {
            return Component.translatable(REFUSED);
        }
        int ticks = duration != null ? duration : WitchLink.DURATION_TICKS;
        Link link = new Link(p, t, p.level().getGameTime() + ticks);
        LINKS.put(p.getUUID(), link);
        LINKS.put(t.getUUID(), link);
        WitchCooldowns.start(p, KEY, WitchLink.COOLDOWN_TICKS);
        ExtraActions.cooldownStarted(p, ACTION_ID, WitchLink.COOLDOWN_TICKS);
        p.displayClientMessage(Component.translatable("supernaturalbloodlines.witch.link.started", t.getDisplayName()), false);
        t.displayClientMessage(Component.translatable("supernaturalbloodlines.witch.link.started", p.getDisplayName()), false);
        p.serverLevel().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.0, p.getZ(), 20, 0.4, 0.6, 0.4, 0.5);
        t.serverLevel().sendParticles(ParticleTypes.ENCHANT, t.getX(), t.getY() + 1.0, t.getZ(), 20, 0.4, 0.6, 0.4, 0.5);
        return null;
    }

    /** Ends the link {@code p} is in, if any, and tells both. */
    public static void end(ServerPlayer p, String reason) {
        Link l = LINKS.get(p.getUUID());
        if (l == null) {
            return;
        }
        LINKS.remove(l.caster().getUUID());
        LINKS.remove(l.partner().getUUID());
        Component line = Component.translatable(ENDED + reason);
        l.caster().displayClientMessage(line, false);
        l.partner().displayClientMessage(line, false);
    }

    private static boolean alive(ServerPlayer p) {
        return p.isAlive() && !p.isRemoved();
    }

    /** One second: a link ends when one of the two is gone, they are 16 blocks apart (or in different dimensions), or the minute is over. */
    static void tick(MinecraftServer server) {
        List<Link> seen = new ArrayList<>();
        for (Link l : LINKS.values()) {
            if (seen.stream().noneMatch(s -> s == l)) {
                seen.add(l);
            }
        }
        for (Link l : seen) {
            ServerPlayer a = l.caster();
            ServerPlayer b = l.partner();
            boolean alive = alive(a) && alive(b);
            double distance = alive && a.level() == b.level() ? a.distanceTo(b) : Double.NaN;
            long left = l.until() - a.level().getGameTime();
            if (!WitchMagicService.enabled() || !WitchMagicService.witchType(a) || !WitchMagicService.witchType(b)) {
                end(a, "cancelled");
            } else if (!WitchLink.holds(distance, left, alive(a), alive(b))) {
                end(a, !alive ? "death" : left <= 0 ? "time" : "range");
            }
        }
    }

    /** For tests: one second of every link, now. */
    public static void tickForTest(MinecraftServer server) {
        tick(server);
    }

    /** For tests: how long a new link lasts, in ticks; null for the real minute. */
    public static void overrideDuration(@Nullable Integer ticks) {
        duration = ticks;
    }

    /** For tests: forget every link (without telling anyone). */
    public static void reset() {
        LINKS.clear();
    }
}
