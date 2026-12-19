package net.ofatech.supernaturalbloodlines.parts.raceforms.routes;

import dev.architectury.event.EventResult;
import io.github.manasmods.tensura.entity.human.CloneEntity;
import io.github.manasmods.tensura.event.TensuraEntityEvents;
import io.github.manasmods.tensura.registry.entity.HumanEntityTypes;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.raceform.Dims;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Keeps the mob a possession took ({@link PossessedBody}), since Tensura and Re:Zero kill it and keep nothing (docs/compat/possession-audit.md). Tensura's Possession
 * fires its event before the take and can still be refused after it, so the body is only kept once the target is dead. The body ends when the player is a spirit
 * again, takes a Bone Golem (its own route) or their own clone, or dies.
 */
public final class PossessionBodies {
    private record Pending(LivingEntity target, PossessedBody body) {
    }

    // server thread only
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private PossessionBodies() {
    }

    public static void register() {
        TensuraEntityEvents.POSSESSION_EVENT.register((target, entity) -> {
            if (entity instanceof ServerPlayer p) {
                PENDING.put(p.getUUID(), new Pending(target, of(target)));
            }
            return EventResult.pass();
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                settle(p);
            }
        });
    }

    /** Re:Zero's Spirit Possession, called just before it discards the mob it took. */
    public static void taken(ServerPlayer p, LivingEntity target) {
        set(p, of(target));
    }

    /** Keeps a pending take whose target is gone and ends a body the player has left. */
    public static void settle(ServerPlayer p) {
        Pending pending = PENDING.remove(p.getUUID());
        // Tensura hurts the target to death (it is removed after its death animation), or discards it when the hurt is refused
        if (pending != null && !pending.target.isAlive()) {
            set(p, pending.body);
        }
        if (p.getData(RaceFormSaved.POSSESSED).active() && (PossessionRoute.spirit(p) || PossessionRoute.inGolemBody(p))) {
            set(p, PossessedBody.NONE);
        }
    }

    static PossessedBody of(LivingEntity target) {
        // the player's own clone is their own body; a Bone Golem keeps the golem route (human form)
        if (target instanceof CloneEntity || target.getType() == HumanEntityTypes.BONE_GOLEM.get()) {
            return PossessedBody.NONE;
        }
        CompoundTag data;
        try {
            data = PossessedBody.clean(target.saveWithoutId(new CompoundTag()));
        } catch (RuntimeException e) {
            data = new CompoundTag();
        }
        EntityDimensions box = target.getDimensions(Pose.STANDING);
        return new PossessedBody(Optional.of(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType())), data,
                Optional.of(new Dims(box.width(), box.height(), box.eyeHeight())));
    }

    private static void set(ServerPlayer p, PossessedBody body) {
        if (!body.equals(p.getData(RaceFormSaved.POSSESSED))) {
            p.setData(RaceFormSaved.POSSESSED, body);
            p.refreshDimensions();
        }
    }
}
