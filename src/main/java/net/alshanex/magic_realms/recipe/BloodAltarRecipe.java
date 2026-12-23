package net.alshanex.magic_realms.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alshanex.magic_realms.registry.MRItems;
import net.alshanex.magic_realms.registry.MRRecipeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Data-driven ritual conversion recipe performed on the Blood Altar.
 */
public record BloodAltarRecipe(Ingredient ingredient, ItemStack result, boolean convertFullStack)
        implements Recipe<SingleRecipeInput> {

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        int multiplier = convertFullStack ? Math.max(1, input.item().getCount()) : 1;
        return result.copyWithCount(result.getCount() * multiplier);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(MRItems.BLOOD_ALTAR.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MRRecipeRegistry.BLOOD_ALTAR_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MRRecipeRegistry.BLOOD_ALTAR_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<BloodAltarRecipe> {
        public static final MapCodec<BloodAltarRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(BloodAltarRecipe::ingredient),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(BloodAltarRecipe::result),
                Codec.BOOL.optionalFieldOf("convert_full_stack", false).forGetter(BloodAltarRecipe::convertFullStack)
        ).apply(inst, BloodAltarRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, BloodAltarRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, BloodAltarRecipe::ingredient,
                ItemStack.STREAM_CODEC, BloodAltarRecipe::result,
                ByteBufCodecs.BOOL, BloodAltarRecipe::convertFullStack,
                BloodAltarRecipe::new
        );

        @Override
        public MapCodec<BloodAltarRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BloodAltarRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
