package net.ofatech.supernaturalbloodlines.core.tint;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

public final class CoreTint {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, NS);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, NS);
    public static final TagKey<Item> TINTABLE = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NS, "dye_tintable"));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DyeColor>> TINT =
            COMPONENTS.registerComponentType("tint", b -> b.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));
    static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<TintDyeRecipe>> DYE =
            SERIALIZERS.register("tint_dye", () -> new SimpleCraftingRecipeSerializer<>(TintDyeRecipe::new));

    private CoreTint() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        SERIALIZERS.register(bus);
    }
}
