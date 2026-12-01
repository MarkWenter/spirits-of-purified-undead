package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.slate.MemoryStorage;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class WitchBook extends Item {
    static final int HOLD = UltimateContent.CONFIG.integer("book.holdTicks", 8, 1, 60);

    WitchBook() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    public static int selected(ItemStack book) {
        return net.minecraft.util.Mth.clamp(
                book.hasTag() ? book.getTag().getInt("UltimateSlot") : 0, 0, 7);
    }

    static void select(ItemStack book, int slot) {
        book.getOrCreateTag().putInt("UltimateSlot", slot);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Level context, java.util.List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.purified_undead.blighted_witch_book.controls"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack book, int left) {
        if (72000 - left != HOLD || !(user instanceof ServerPlayer p)) return;
        var art = UltimateContent.art(MemoryStorage.read(book).get(selected(book)));
        if (art == null)
            p.displayClientMessage(
                    Component.translatable("message.purified_undead.empty_ultimate"), true);
        else if (!UltimateCast.cast(p, art))
            p.displayClientMessage(
                    Component.translatable(
                            "message.purified_undead.ultimate_cooldown",
                            (UltimateCast.remaining(p, art) + 19) / 20),
                    true);
        p.stopUsingItem();
    }

    @Override
    public void releaseUsing(ItemStack book, Level level, LivingEntity user, int left) {
        if (72000 - left >= HOLD || !(user instanceof ServerPlayer p)) return;
        p.openMenu(
                new SimpleMenuProvider(
                        (id, inv, who) -> new UltimateMenu(id, inv), book.getHoverName()));
    }
}
