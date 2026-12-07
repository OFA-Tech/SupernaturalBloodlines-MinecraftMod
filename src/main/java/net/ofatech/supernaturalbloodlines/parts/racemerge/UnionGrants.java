package net.ofatech.supernaturalbloodlines.parts.racemerge;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.racemerge.MergeTable;
import net.ofatech.supernaturalbloodlines.core.racemerge.UnionRules;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * A kept stage gains the skills and resistances of the stages merged into it (R574). The player's stage is looked at a tick after a race change, at login and when the
 * switch changes: what the union lists and the player lacks is learned, marked as granted by the mod ({@link SkillOwners}, which another source such as the species layer
 * shares). A skill the player held already is never marked, so never taken. What the merge granted is taken back only when the player's race is set without evolving
 * (a skill learned stays through an evolution, as Tensura's own intrinsic skills do) and when the switch turns off.
 */
public final class UnionGrants {
    private static final String SOURCE = "race_merge";

    /** Players whose stage is looked at on the next tick, and whether what the merge granted may be taken back. */
    private static final Map<UUID, Boolean> QUEUE = new HashMap<>();
    private static final Set<String> WARNED = new LinkedHashSet<>();

    private UnionGrants() {
    }

    public static void register(IEventBus modBus) {
        SkillOwners.register(SOURCE, UnionGrants::wants);
        RaceEvents.SET_RACE.register((oldRace, entity, newRace, evolution, teleport, message) -> {
            if (entity instanceof ServerPlayer p && !p.level().isClientSide && newRace != null) {
                QUEUE.merge(p.getUUID(), !evolution, Boolean::logicalOr);
            }
            return dev.architectury.event.EventResult.pass();
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                onLogin(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!QUEUE.isEmpty()) {
                new ArrayList<>(QUEUE.keySet()).forEach(id -> run(e.getServer().getPlayerList().getPlayer(id), id));
            }
        });
        // the switch changed: every player is looked at again, so the grants are taken back or given without a relog
        modBus.addListener((ModConfigEvent.Reloading e) -> {
            if (e.getConfig().getSpec() == RaceMergeConfig.SPEC) {
                RaceMergeData.reset();
                var server = ServerLifecycleHooks.getCurrentServer();
                if (server != null) {
                    server.execute(() -> server.getPlayerList().getPlayers().forEach(p -> QUEUE.put(p.getUUID(), true)));
                }
            }
        });
    }

    /** At login: what the player's stage should have, and what the merge gave that it should not. */
    public static void onLogin(ServerPlayer p) {
        sync(p, true);
    }

    /** Looks at this player now, as the tick would (a test player is not in the player list). */
    public static void flush(ServerPlayer p) {
        Boolean queued = QUEUE.remove(p.getUUID());
        sync(p, queued == null || queued);
    }

    private static void run(ServerPlayer p, UUID id) {
        Boolean revoke = QUEUE.remove(id);
        if (revoke != null && p != null) {
            sync(p, revoke);
        }
    }

    private static String raceOf(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("");
    }

    private static boolean wants(ServerPlayer p, ResourceLocation skill) {
        return RaceMergeData.table().union(raceOf(p)).allSkills().contains(skill.toString());
    }

    static void sync(ServerPlayer p, boolean revoke) {
        MergeTable.Union union = RaceMergeData.table().union(raceOf(p));
        var skills = SkillAPI.getSkillsFrom(p);
        for (String id : UnionRules.toGrant(union, s -> {
            ResourceLocation rl = ResourceLocation.tryParse(s);
            return rl != null && skills.getSkill(rl).isPresent();
        })) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            ManasSkill skill = rl == null ? null : SkillAPI.getSkillRegistry().get(rl);
            if (skill == null) {
                if (WARNED.add(id)) {
                    SupernaturalBloodlines.LOGGER.warn("race_merge: the union names {}, which is not a registered skill: skipped", id);
                }
                continue;
            }
            SkillOwners.grant(p, skill);
        }
        if (revoke) {
            Set<String> wanted = Set.copyOf(union.allSkills());
            Set<String> everyUnionSkill = new LinkedHashSet<>();
            RaceMergeData.reference().unionStages().forEach(stage -> everyUnionSkill.addAll(RaceMergeData.reference().union(stage).allSkills()));
            for (String id : UnionRules.toRelease(wanted, new ArrayList<>(everyUnionSkill), s -> {
                ResourceLocation rl = ResourceLocation.tryParse(s);
                return rl != null && SkillOwners.isGranted(p, rl);
            })) {
                SkillOwners.release(p, ResourceLocation.parse(id), SOURCE);
            }
        }
    }
}
