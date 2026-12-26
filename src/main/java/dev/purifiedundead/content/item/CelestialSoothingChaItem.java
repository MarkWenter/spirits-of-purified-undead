package dev.purifiedundead.content.item;

import dev.purifiedundead.progress.SnowFlowerTea;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A one-off gift, deliberately absent from creative tabs and recipes. */
public final class CelestialSoothingChaItem extends Item {
    public CelestialSoothingChaItem() {
        super(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE).rarity(Rarity.RARE)
                .food(new FoodProperties.Builder().alwaysEat().build()));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity consumer) {
        if (consumer instanceof ServerPlayer player) SnowFlowerTea.drink(player);
        var bottle = stack.getCraftingRemainingItem();
        var result = super.finishUsingItem(stack, level, consumer);
        if (result.isEmpty()) return bottle;
        if (consumer instanceof ServerPlayer player && !player.getAbilities().instabuild) {
            player.getInventory().placeItemBackInInventory(bottle, false);
        }
        return result;
    }
}
