package net.scorchedskills.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** Makes a better Soul Core out of a lesser one, which keeps its liquid Arcana and its damage. */
public class CoreTierRecipe extends ShapedRecipe {
    public CoreTierRecipe(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null), recipe.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        for (ItemStack stack : input.items()) {
            CoreState state = stack.get(SoulCoreContent.CORE_STATE.get());
            if (state == null || tier(stack) == null || tier(result) == null) continue;
            // A disabled core stays at the health it had, and one that was never used stays full.
            float health = state.disabled() || state.health() < 0 ? state.health()
                    : Math.max(0f, state.health() + tier(result).health() - tier(stack).health());
            result.set(SoulCoreContent.CORE_STATE.get(), new CoreState(health, state.disabled(), state.liquid(), state.live()));
        }
        return result;
    }

    private static CoreTier tier(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof SoulCoreBlock core ? core.tier() : null;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SoulCoreContent.CORE_TIER_RECIPE.get();
    }

    /** Reads the same JSON as a shaped recipe. */
    public static class Serializer implements RecipeSerializer<CoreTierRecipe> {
        private static final MapCodec<CoreTierRecipe> CODEC = ShapedRecipe.Serializer.CODEC.xmap(CoreTierRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, CoreTierRecipe> STREAM_CODEC =
                ShapedRecipe.Serializer.STREAM_CODEC.map(CoreTierRecipe::new, r -> r);

        @Override
        public MapCodec<CoreTierRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CoreTierRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
