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

    private HybridMobs() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(HYBRID_MOB.get(), HybridMob.attributes().build()));
    }
}
