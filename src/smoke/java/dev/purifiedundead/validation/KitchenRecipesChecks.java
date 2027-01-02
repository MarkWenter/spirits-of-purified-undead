package dev.purifiedundead.validation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;

import static dev.purifiedundead.validation.KitchenServerChecks.tick;

/** Cook every recipe supplied by the loaded data packs, including an independent test namespace. */
final class KitchenRecipesChecks {
    private KitchenRecipesChecks() {}

    static void run(ServerLevel level, BlockPos pos) throws ReflectiveOperationException {
        var type = BuiltInRegistries.RECIPE_TYPE.getOptional(
                ResourceLocation.fromNamespaceAndPath("farmersdelight", "cooking")).orElseThrow();
        var fixture = ResourceLocation.fromNamespaceAndPath("kitchen_fixture", "foreign_dish");
        var pot = (WorldlyContainer) level.getBlockEntity(pos);
        var display = pot.removeItemNoUpdate(8);
        var area = new AABB(pos).inflate(2);
        var previous = level.getEntitiesOfClass(ItemEntity.class, area);
        int total = 0, nativeRecipes = 0;
        boolean external = false;
        for (var recipe : level.getRecipeManager().getRecipes()) {
            if (recipe.getType() != type) continue;
            var id = recipe.getId();
            pot.clearContent();
            cook(level, pos, pot, id, recipe, id.equals(fixture));
            total++;
            if (id.getNamespace().equals("farmersdelight")) nativeRecipes++;
            if (id.equals(fixture)) external = true;
        }
        if (nativeRecipes == 0 || !external)
            throw new AssertionError("Missing cooking recipes: FD=" + nativeRecipes + ", " + fixture + "=" + external);
        // Leave the client preview as it was, without loose milk buckets from the recipe sweep.
        for (var item : level.getEntitiesOfClass(ItemEntity.class, area)) if (!previous.contains(item)) item.discard();
        pot.setItem(8, display);
        System.out.println("KITCHEN_RECIPES_OK total=" + total + " farmersdelight=" + nativeRecipes
                + " external=" + fixture + " 81->45 ticks, 4 golden carrots");
    }

    private static void cook(ServerLevel level, BlockPos pos, WorldlyContainer pot, ResourceLocation id,
                             Recipe<?> recipe, boolean fixture) throws ReflectiveOperationException {
        var ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.size() > 6)
            throw new AssertionError(id + ": invalid ingredient count " + ingredients.size());
        for (int i = 0; i < ingredients.size(); i++) {
            var ingredient = ingredients.get(i);
            var sample = Arrays.stream(ingredient.getItems())
                    .filter(stack -> !stack.isEmpty() && !stack.is(Items.BARRIER) && ingredient.test(stack))
                    .findFirst();
            if (sample.isEmpty()) throw new AssertionError(id + ": empty tag or invalid ingredient at slot " + i);
            pot.setItem(i, sample.get().copyWithCount(1));
        }

        // FD-specific accessors stay out of class signatures when the optional mod is absent.
        int time = (int) recipe.getClass().getMethod("getCookTime").invoke(recipe);
        var vessel = (ItemStack) recipe.getClass().getMethod("getOutputContainer").invoke(recipe);
        var expected = recipe.getResultItem(level.registryAccess());
        int ticks = (int) Math.ceil(time * 5.0 / 9);
        int count = 2 * expected.getCount();
        if (ticks <= 0 || expected.isEmpty()) throw new AssertionError(id + ": invalid recipe data");
        if (fixture && (time != 81 || ticks != 45 || count != 4 || !expected.is(Items.GOLDEN_CARROT)))
            throw new AssertionError(id + ": unexpected test datapack");

        tick(level, pos, ticks - 1);
        if (!pot.getItem(6).isEmpty() || !pot.getItem(8).isEmpty() || pot.getItem(0).isEmpty())
            throw new AssertionError(id + ": finished before tick " + ticks);
        tick(level, pos, 1);
        for (int i = 0; i < 6; i++) if (!pot.getItem(i).isEmpty())
            throw new AssertionError(id + ": unconsumed " + pot.getItem(i) + " at tick " + ticks);
        var first = pot.getItem(vessel.isEmpty() ? 8 : 6);
        if (!ItemStack.isSameItemSameTags(first, expected)
                || first.getCount() != Math.min(count, expected.getMaxStackSize())
                || (!vessel.isEmpty() && !pot.getItem(8).isEmpty()))
            throw new AssertionError(id + ": incorrect initial dish " + first + ", expected " + count + " x " + expected);

        // A double batch may exceed a single stack. Collect the entire result, one vessel per serving.
        int served = 0;
        while (served < count) {
            if (!vessel.isEmpty()) pot.setItem(7, vessel.copyWithCount(1));
            if (pot.getItem(8).isEmpty()) tick(level, pos, 1);
            var stack = pot.removeItemNoUpdate(8);
            if (!ItemStack.isSameItemSameTags(stack, expected) || stack.isEmpty() || !pot.getItem(7).isEmpty()
                    || (!vessel.isEmpty() && stack.getCount() != 1))
                throw new AssertionError(id + ": serving " + stack + " with " + vessel);
            served += stack.getCount();
        }
        tick(level, pos, 1);
        if (served != count || !pot.isEmpty())
            throw new AssertionError(id + ": expected " + count + ", served " + served + ", leftovers=" + !pot.isEmpty());
    }
}
