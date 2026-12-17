package net.ofatech.supernaturalbloodlines.compat.bloodaddons;

import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * Create Vampirism's raw organs ship with no food component, so nobody can eat them (owner 2026-12-17: make them edible). The humanoid liver eats like
 * Werewolves' liver, the other organs like raw beef, the animal ones a little lower. Arms, legs, cut meat and Bloody Mass stay processing inputs.
 * Names no Create Vampirism class: call {@link #register} only when it is loaded.
 */
public final class CreateOrganFoods {
    private static final FoodProperties LIVER = new FoodProperties.Builder().nutrition(6).saturationModifier(0.4f).build();
    private static final FoodProperties ANIMAL_LIVER = new FoodProperties.Builder().nutrition(5).saturationModifier(0.35f).build();
    private static final FoodProperties ORGAN = new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).build();
    private static final FoodProperties ANIMAL_ORGAN = new FoodProperties.Builder().nutrition(2).saturationModifier(0.25f).build();

    public static final Map<String, FoodProperties> FOODS = Map.of(
            "liver", LIVER, "animal_liver", ANIMAL_LIVER,
            "brain", ORGAN, "guts", ORGAN, "lungs", ORGAN, "stomach", ORGAN,
            "animal_brain", ANIMAL_ORGAN, "animal_guts", ANIMAL_ORGAN, "animal_lungs", ANIMAL_ORGAN, "animal_stomach", ANIMAL_ORGAN);

    private CreateOrganFoods() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((ModifyDefaultComponentsEvent e) -> FOODS.forEach((path, food) ->
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("create_vampirism", path)).filter(i -> !i.components().has(DataComponents.FOOD))
                        .ifPresent(i -> e.modify(i, b -> b.set(DataComponents.FOOD, food)))));
    }
}
