package net.ofatech.supernaturalbloodlines.parts.hud.tensura;

import io.github.manasmods.manascore.race.api.RaceEvents;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ability.AbilitySlot;
import io.github.manasmods.tensura.storage.ability.IAbility;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import net.ofatech.supernaturalbloodlines.core.hud.RacePinMigration;
import net.ofatech.supernaturalbloodlines.core.wheel.SlotPlan;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.WheelService;
import net.ofatech.supernaturalbloodlines.shared.tensura.SkillOwners;

/**
 * Registers {@link RaceAbilitySkill} and keeps it on exactly the players whose race has an ability: looked at a tick after a race change, at login and at respawn. At
 * login an old Loadout pin of the race ability is moved into Tensura's active preset ({@link RacePinMigration}). Linked to Tensura: registered only when it is loaded.
 */
public final class RaceAbilitySkills {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_ability");
    private static final String SOURCE = "race_ability";
    private static final DeferredRegister<ManasSkill> SKILLS = DeferredRegister.create(SkillAPI.getSkillRegistryKey(), SupernaturalBloodlines.MODID);
    public static final DeferredHolder<ManasSkill, RaceAbilitySkill> RACE_ABILITY = SKILLS.register(ID.getPath(), RaceAbilitySkill::new);
    private static final Set<UUID> QUEUE = ConcurrentHashMap.newKeySet();

    private RaceAbilitySkills() {
    }

    public static void register(IEventBus modBus) {
        SKILLS.register(modBus);
        SkillOwners.register(SOURCE, (p, skill) -> ID.equals(skill) && WheelService.raceAbilityAvailable(p));
        RaceEvents.SET_RACE.register((oldRace, entity, newRace, evolution, teleport, message) -> {
            if (entity instanceof ServerPlayer p && !p.level().isClientSide) {
                QUEUE.add(p.getUUID());
            }
            return dev.architectury.event.EventResult.pass();
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (!QUEUE.isEmpty()) {
                for (UUID id : new ArrayList<>(QUEUE)) {
                    QUEUE.remove(id);
                    ServerPlayer p = e.getServer().getPlayerList().getPlayer(id);
                    if (p != null) {
                        sync(p);
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
                migratePin(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sync(p);
            }
        });
    }

    /** Gives the skill to a player whose race has an ability, takes back the one we gave from a player whose race has none. */
    public static void sync(ServerPlayer p) {
        boolean has = SkillAPI.getSkillsFrom(p).getSkill(ID).isPresent();
        boolean wants = WheelService.raceAbilityAvailable(p);
        if (wants && !has) {
            RaceAbilitySkill skill = RACE_ABILITY.get();
            SkillOwners.grant(p, skill);
        } else if (!wants && has && SkillOwners.isGranted(p, ID)) {
            SkillOwners.release(p, ID, SOURCE);
        }
    }

    /** Moves an old Loadout pin of the race ability into the same HUD slot of Tensura's active preset when that slot is empty, and clears the pin. */
    public static void migratePin(ServerPlayer p) {
        var loadout = LoadoutService.get(p);
        IAbility ab = TensuraStorages.getAbilityFrom(p);
        List<Boolean> pinned = new ArrayList<>();
        List<Boolean> empty = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            pinned.add(loadout.get(i).filter(LoadoutRules.RACE_ABILITY::equals).isPresent());
            SlotPlan.TensuraSlot t = SlotPlan.tensura(i, ab.getActivePreset(), ab.getPresets().size());
            AbilitySlot slot = ab.getAbilitySlot(t.preset(), t.slot());
            empty.add(slot == null || slot.isEmpty());
        }
        RacePinMigration.Plan plan = RacePinMigration.plan(pinned, empty);
        if (plan.clearLoadout().isEmpty()) {
            return;
        }
        boolean held = SkillAPI.getSkillsFrom(p).getSkill(ID).isPresent();
        for (int i : plan.moveTo()) {
            if (held) {
                SlotPlan.TensuraSlot t = SlotPlan.tensura(i, ab.getActivePreset(), ab.getPresets().size());
                ab.setAbilitySlot(t.preset(), t.slot(), RACE_ABILITY.get(), 0);
                ab.markDirty();
            }
        }
        for (int i : plan.clearLoadout()) {
            LoadoutService.set(p, i, null);
        }
        if (plan.moveTo().isEmpty() || !held) {
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.hud.race_pin.moved_out"), false);
        }
    }
}
