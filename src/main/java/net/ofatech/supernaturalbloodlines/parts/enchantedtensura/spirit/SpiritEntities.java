package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import io.github.manasmods.tensura.entity.monster.SylphideEntity;
import io.github.manasmods.tensura.entity.monster.UndineEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** The two Greater Spirits Tensura does not have (R370): Light and Darkness, built on Sylphide and Undine. */
public final class SpiritEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, SupernaturalBloodlines.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<LightSpiritEntity>> LIGHT_SPIRIT = TYPES.register("light_spirit",
            () -> EntityType.Builder.of(LightSpiritEntity::new, MobCategory.MONSTER).sized(0.8F, 2.4F).clientTrackingRange(10).build("light_spirit"));
    public static final DeferredHolder<EntityType<?>, EntityType<DarknessSpiritEntity>> DARKNESS_SPIRIT = TYPES.register("darkness_spirit",
            () -> EntityType.Builder.of(DarknessSpiritEntity::new, MobCategory.MONSTER).sized(0.8F, 2.4F).clientTrackingRange(10).build("darkness_spirit"));

    private SpiritEntities() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(LIGHT_SPIRIT.get(), SylphideEntity.setAttributes().build());
            e.put(DARKNESS_SPIRIT.get(), UndineEntity.setAttributes().build());
        });
    }

    /** The size of the Tensura spirit this one is built on (so the hitbox fits the model), or {@code own} when Tensura's type is not found. */
    static EntityDimensions sizeOf(String tensuraType, EntityDimensions own, float scale) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(tensuraType)).map(t -> t.getDimensions().scale(scale)).orElse(own);
    }
}
