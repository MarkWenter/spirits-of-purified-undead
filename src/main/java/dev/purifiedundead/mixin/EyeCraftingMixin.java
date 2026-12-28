package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.purifiedundead.purification.PurificationEyeRecipe;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** Shared by the player's 2x2 grid and the crafting table. No player means no unlock. */
@Mixin(CraftingMenu.class)
abstract class EyeCraftingMixin {
    @WrapMethod(method = {"slotChangedCraftingGrid", "m_150546_"}, remap = false)
    private static void purifiedUndead$withCrafter(AbstractContainerMenu menu, Level world, Player player,
            CraftingContainer grid, ResultContainer output, Operation<Void> original) {
        Player previous = PurificationEyeRecipe.swapCrafter(player);
        try {
            original.call(menu, world, player, grid, output);
        } finally {
            PurificationEyeRecipe.swapCrafter(previous);
        }
    }
}
