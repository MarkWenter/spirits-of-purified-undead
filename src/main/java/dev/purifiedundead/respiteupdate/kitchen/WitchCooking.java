package dev.purifiedundead.respiteupdate.kitchen;

import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.registry.ModRecipeTypes;

/** Loaded by an active cauldron only. Keep FD types out of common registration and menus. */
final class WitchCooking {
    private static final Map<Item, Item> REMAINDERS = remainderOverrides();

    // Forge FD before 1.2.3 only used the ingredient's own crafting remainder.
    private static Map<Item, Item> remainderOverrides() {
        try {
            return CookingPotBlockEntity.INGREDIENT_REMAINDER_OVERRIDES;
        } catch (NoSuchFieldError legacy) {
            return Map.of();
        }
    }

    private final RecipeManager.CachedCheck<RecipeWrapper, CookingPotRecipe> recipes =
            RecipeManager.createCheck(ModRecipeTypes.COOKING.get());
    private final RecipeWrapper inputs;

    WitchCooking(WitchCauldronBlockEntity pot) {
        inputs = new RecipeWrapper(new InvWrapper(pot));
    }

    boolean cook(Level world, WitchCauldronBlockEntity pot) {
        var match = recipes.getRecipeFor(inputs, world).orElse(null);
        if (match == null) return false;
        CookingPotRecipe recipe = match;
        // Invoke the mapped Recipe interface, so a custom recipe can assemble component-rich meals.
        Recipe<RecipeWrapper> vanilla = recipe;
        if (pot.advance(vanilla.getId(), recipe.getCookTime())) {
            ItemStack result = vanilla.assemble(inputs, world.registryAccess());
            if (!result.isEmpty()) {
                pot.finish(result, recipe.getOutputContainer(), recipe.getExperience());
            }
        }
        return true;
    }

    static ItemStack remainder(ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        if (input.hasCraftingRemainingItem()) return input.getCraftingRemainingItem();
        Item override = REMAINDERS.get(input.getItem());
        return override == null ? ItemStack.EMPTY : override.getDefaultInstance();
    }
}
