package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The entity type of the Hybrid mob (R542). Always registered: it links no other mod, and nothing spawns one on its own. */
public final class HybridMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, SupernaturalBloodlines.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<HybridMob>> HYBRID_MOB = TYPES.register("hybrid_mob",
            () -> EntityType.Builder.of(HybridMob::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("hybrid_mob"));

    /** A villager an Alpha's bite turned (owner 2026-12-10). */
    public static final DeferredHolder<EntityType<?>, EntityType<WerewolfVillager>> WEREWOLF_VILLAGER = TYPES.register("werewolf_villager",
            () -> EntityType.Builder.<WerewolfVillager>of(WerewolfVillager::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10)
                    .build("werewolf_villager"));

    /** A wandering trader an Alpha's bite turned (owner 2026-12-10). */
    public static final DeferredHolder<EntityType<?>, EntityType<WerewolfWanderingTrader>> WEREWOLF_WANDERING_TRADER = TYPES.register("werewolf_wandering_trader",
            () -> EntityType.Builder.<WerewolfWanderingTrader>of(WerewolfWanderingTrader::new, MobCategory.MISC).sized(0.6F, 1.95F).eyeHeight(1.62F)
                    .clientTrackingRange(10).build("werewolf_wandering_trader"));

    private HybridMobs() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(HYBRID_MOB.get(), HybridMob.attributes().build());
            e.put(WEREWOLF_VILLAGER.get(), net.minecraft.world.entity.npc.Villager.createAttributes().build());
            e.put(WEREWOLF_WANDERING_TRADER.get(), net.minecraft.world.entity.Mob.createMobAttributes().build());
        });
    }
}
