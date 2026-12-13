package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;

/**
 * A shaped crafting recipe for jewellery that reads the metal from the ingot slots. Only matches when every metal
 * slot holds the same metal (no mixed metals), and the result gets the METAL component from MetalTable. Results are
 * unbound and do nothing until a rite binds them.
 */
public final class JewelleryRecipe extends ShapedRecipe {
    public static final RecipeSerializer<JewelleryRecipe> SERIALIZER = new Serializer();
    final ShapedRecipePattern rawPattern;
    final ItemStack rawResult;

    public JewelleryRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result) {
        super(group, category, pattern, result);
        this.rawPattern = pattern;
        this.rawResult = result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public boolean matches(CraftingInput input, net.minecraft.world.level.Level level) {
        if (!super.matches(input, level)) {
            return false;
        }
        Optional<Metal> first = Optional.empty();
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (!s.isEmpty()) {
                Optional<Metal> m = MetalTable.of(s);
                if (m.isPresent()) {
                    if (first.isEmpty()) {
                        first = m;
                    } else if (first.get() != m.get()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack out = super.assemble(input, registries).copy();
        for (int i = 0; i < input.size(); i++) {
            Optional<Metal> m = MetalTable.of(input.getItem(i));
            if (m.isPresent()) {
                out.set(ArtifactItems.METAL.get(), m.get());
                break;
            }
        }
        return out;
    }

    private static final class Serializer implements RecipeSerializer<JewelleryRecipe> {
        private static final MapCodec<JewelleryRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::getGroup),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(r -> r.category()),
                ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.rawPattern),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.rawResult)
        ).apply(instance, JewelleryRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, JewelleryRecipe> STREAM = StreamCodec.of(
                (buf, recipe) -> {
                    buf.writeUtf(recipe.getGroup());
                    CraftingBookCategory.STREAM_CODEC.encode(buf, recipe.category());
                    ShapedRecipePattern.STREAM_CODEC.encode(buf, recipe.rawPattern);
                    ItemStack.STREAM_CODEC.encode(buf, recipe.rawResult);
                },
                buf -> {
                    String group = buf.readUtf();
                    CraftingBookCategory category = CraftingBookCategory.STREAM_CODEC.decode(buf);
                    ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buf);
                    ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
                    return new JewelleryRecipe(group, category, pattern, result);
                }
        );

        @Override
        public MapCodec<JewelleryRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, JewelleryRecipe> streamCodec() {
            return STREAM;
        }
    }
}