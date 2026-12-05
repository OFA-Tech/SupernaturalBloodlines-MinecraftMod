package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.spirit.ArenaRules;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.EnchantedTensuraConfig;
import net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved;

/**
 * The fight (R373, R374): a called spirit is held in a disc around the circle's centre, fades when its time is up and, killed, drops its contract for the
 * one who called it. The spirits are found as they join a level, so a fight in a loaded chunk goes on after a restart.
 */
public final class SpiritArena {
    private static final int CHECK_TICKS = 10;
    private static final Map<UUID, Mob> TRACKED = new ConcurrentHashMap<>();

    private SpiritArena() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!e.getLevel().isClientSide() && e.getEntity() instanceof Mob mob && SpiritCommunion.read(mob).isPresent()) {
                track(mob);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e) -> TRACKED.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % CHECK_TICKS == 0) {
                step();
            }
        });
        NeoForge.EVENT_BUS.addListener(SpiritArena::onDrops);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> TRACKED.clear());
    }

    static void track(Mob mob) {
        TRACKED.put(mob.getUUID(), mob);
    }

    public static int tracked() {
        return TRACKED.size();
    }

    /** One check of every called spirit: it fades when its time is up, and one beyond the edge is put back. */
    public static void step() {
        for (Mob mob : new ArrayList<>(TRACKED.values())) {
            Optional<SpiritCommunion.Summon> summon = SpiritCommunion.read(mob);
            if (mob.isRemoved() || !mob.isAlive() || summon.isEmpty() || !(mob.level() instanceof ServerLevel level)) {
                TRACKED.remove(mob.getUUID());
                continue;
            }
            SpiritCommunion.Summon s = summon.get();
            if (ArenaRules.expired(level.getGameTime(), s.deadline())) {
                TRACKED.remove(mob.getUUID());
                mob.discard();
                if (level.getServer().getPlayerList().getPlayer(s.summoner()) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable(SpiritCommunion.KEY + "faded", SpiritCommunion.name(s.spirit()), EnchantedTensuraConfig.cooldownDays()));
                }
                continue;
            }
            double radius = EnchantedTensuraConfig.arenaRadius();
            double cx = s.centre().getX() + 0.5;
            double cz = s.centre().getZ() + 0.5;
            if (ArenaRules.outside(cx, cz, mob.getX(), mob.getZ(), radius)) {
                double[] back = ArenaRules.clamp(cx, cz, mob.getX(), mob.getZ(), radius);
                mob.teleportTo(back[0], mob.getY(), back[1]);
                mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
                mob.getNavigation().stop();
            }
        }
    }

    /** A called spirit that dies leaves its contract, for the one who called it only. */
    static void onDrops(LivingDropsEvent e) {
        Entity dying = e.getEntity();
        if (dying.level().isClientSide()) {
            return;
        }
        Optional<SpiritCommunion.Summon> summon = SpiritCommunion.read(dying);
        if (summon.isEmpty()) {
            return;
        }
        SpiritCommunion.Summon s = summon.get();
        TRACKED.remove(dying.getUUID());
        ItemEntity drop = new ItemEntity(dying.level(), dying.getX(), dying.getY() + 0.5, dying.getZ(), new ItemStack(SpiritSaved.contract(s.spirit()).get()));
        drop.setTarget(s.summoner());
        drop.setUnlimitedLifetime();
        e.getDrops().add(drop);
        if (dying.level() instanceof ServerLevel level && level.getServer().getPlayerList().getPlayer(s.summoner()) instanceof ServerPlayer p) {
            p.sendSystemMessage(Component.translatable(SpiritCommunion.KEY + "won", SpiritCommunion.name(s.spirit())));
        }
    }
}
