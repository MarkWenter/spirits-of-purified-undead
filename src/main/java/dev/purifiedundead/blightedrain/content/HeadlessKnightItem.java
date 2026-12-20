package dev.purifiedundead.blightedrain.content;

import dev.purifiedundead.blightedarmaments.SpiritSounds;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class HeadlessKnightItem extends ShieldItem {
    public HeadlessKnightItem() {
        super(new Properties().durability(336));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(
            Level level, Player player, InteractionHand hand) {
        var result = super.use(level, player, hand);
        if (!level.isClientSide() && result.getResult().consumesAction() && player.isUsingItem())
            SpiritSounds.guard(player);
        return result;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(net.minecraft.tags.ItemTags.PLANKS)
                || super.isValidRepairItem(stack, ingredient);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            net.minecraft.world.level.Level context,
            java.util.List<net.minecraft.network.chat.Component> lines,
            TooltipFlag flag) {
        lines.add(
                net.minecraft.network.chat.Component.translatable(
                                "item.purified_undead.headless_knight.desc")
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
