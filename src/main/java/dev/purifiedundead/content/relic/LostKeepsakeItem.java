package dev.purifiedundead.content.relic;

import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.content.item.AncientContractItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** Opening a held relic never requires equipping it. */
public final class LostKeepsakeItem extends WhiteWitchRelicItem {
    public LostKeepsakeItem() {
        super(new Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    }

    // One companion and one prayer pool per wearer, even when other relics can stack.
    @Override
    protected boolean allowsDuplicates() {
        return false;
    }

    @Override
    public ResourceLocation relicId() {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", "lost_keepsake");
    }

    public static boolean active(ServerPlayer player) {
        if (!PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicsEnabled)
                || !PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.keepsakeFollow)) return false;
        return CuriosApi.getCuriosInventory(player).map(inv -> {
            var slots = inv.getCurios().get(AncientContractItem.WHITE_WITCH_RELIC_SLOT_ID);
            if (slots == null) return false;
            var worn = slots.getStacks();
            for (int i = 0; i < worn.getSlots(); ++i) {
                if (worn.getStackInSlot(i).getItem() instanceof LostKeepsakeItem) return true;
            }
            return false;
        }).orElse(false);
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(
            net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            if (server.isSpectator() || !dev.purifiedundead.keepsake.KeepsakeSlots.valid(stack))
                return net.minecraft.world.InteractionResultHolder.fail(stack);
            dev.purifiedundead.keepsake.KeepsakeMenu.open(server, hand);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level context, java.util.List<Component> lines,
            net.minecraft.world.item.TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".open",
                Integer.bitCount(dev.purifiedundead.keepsake.KeepsakeSlots.mask(stack)),
                dev.purifiedundead.keepsake.KeepsakeSlots.SIZE).withStyle(net.minecraft.ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
