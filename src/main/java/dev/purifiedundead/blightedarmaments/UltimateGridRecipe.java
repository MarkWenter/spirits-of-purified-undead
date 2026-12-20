package dev.purifiedundead.blightedarmaments;

import com.google.gson.JsonObject;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * A full 3x3 display grid keeps the guidebook and recipe transfer aligned with the required slots.
 */
public final class UltimateGridRecipe extends ShapedRecipe {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, "purified_undead");
    private static final Supplier<RecipeSerializer<UltimateGridRecipe>> TYPE =
            SERIALIZERS.register("ultimate_grid", GridSerializer::new);
    private final ShapedRecipe source;

    static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    private static NonNullList<Ingredient> centered(ShapedRecipe source) {
        if (source.getWidth() == 2 && source.getHeight() == 3) {
            // A cropped 2x3 recipe occupies the left two columns, in a full workbench.
            var left = NonNullList.withSize(9, Ingredient.EMPTY);
            for (int row = 0; row < 3; row++)
                for (int col = 0; col < 2; col++)
                    left.set(3 * row + col, source.getIngredients().get(2 * row + col));
            return left;
        }
        if (source.getWidth() != 3 || (source.getHeight() != 1 && source.getHeight() != 3))
            throw new IllegalArgumentException("Expected a fixed 3x3, left 2x3 or middle 3x1 grid");
        var grid = NonNullList.withSize(9, Ingredient.EMPTY);
        int offset = source.getHeight() == 1 ? 3 : 0;
        for (int i = 0; i < source.getIngredients().size(); i++)
            grid.set(offset + i, source.getIngredients().get(i));
        return grid;
    }

    private UltimateGridRecipe(ShapedRecipe source) {
        super(
                source.getId(),
                source.getGroup(),
                source.category(),
                3,
                3,
                centered(source),
                source.getResultItem(RegistryAccess.EMPTY),
                source.showNotification());
        this.source = source;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TYPE.get();
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        if (input.getWidth() != 3 || input.getHeight() != 3) return false;
        for (int i = 0; i < 9; i++)
            if (!getIngredients().get(i).test(input.getItem(i))) return false;
        return true;
    }

    private static final class GridSerializer implements RecipeSerializer<UltimateGridRecipe> {
        private final ShapedRecipe.Serializer vanilla = new ShapedRecipe.Serializer();

        public UltimateGridRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new UltimateGridRecipe(vanilla.fromJson(id, json));
        }

        public UltimateGridRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new UltimateGridRecipe(vanilla.fromNetwork(id, buffer));
        }

        public void toNetwork(FriendlyByteBuf buffer, UltimateGridRecipe recipe) {
            vanilla.toNetwork(buffer, recipe.source);
        }
    }
}
