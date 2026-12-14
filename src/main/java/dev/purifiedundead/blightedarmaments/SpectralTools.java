package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class SpectralTools {
    private SpectralTools() {}

    private static final int HOLD = 72000;

    public static boolean usable(ItemStack stack) {
        return stack.is(SpiritWeapons.KING.get()) || stack.getItem() instanceof SpiritItem
                || stack.is(SpiritWeapons.SUBJECT.get())
                || chargeTicks(stack) > 0;
    }

    static boolean weapon(ItemStack stack) {
        return stack.getItem() instanceof AirBlade || usable(stack)
                || stack.getItem() instanceof FallenArcherItem
                || stack.getItem()
                        instanceof dev.purifiedundead.blightedrain.content.HeadlessKnightItem
                || stack.is(dev.purifiedundead.blightedrain.content.RainItems.YOUTH.get());
    }

    public static int chargeTicks(ItemStack stack) {
        if (stack.getItem() instanceof Sword) return SENTINEL_CHARGE;
        if (stack.getItem() instanceof Axe) return EXECUTIONER_CHARGE;
        return 0;
    }

    private static InteractionResultHolder<ItemStack> begin(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isSpectator()
                || player.isUsingItem()
                || player.getCooldowns().isOnCooldown(stack.getItem()))
            return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer) SpiritSounds.draw(player);
        return InteractionResultHolder.consume(stack);
    }

    private static void fire(ItemStack stack, LivingEntity user, int remaining, int kind) {
        if (!(user instanceof ServerPlayer p)
                || p.isSpectator()
                || !p.isAlive()
                || !p.isUsingItem()
                || p.getUseItem() != stack
                || p.getItemInHand(p.getUsedItemHand()) != stack
                || remaining < 0
                || HOLD - remaining < chargeTicks(stack)
                || p.getTicksUsingItem() < chargeTicks(stack)
                || p.getCooldowns().isOnCooldown(stack.getItem())) return;
        var hand = p.getUsedItemHand();
        var item = stack.getItem();
        if (!PhantomStrike.release(p, stack, kind)) return;
        stack.hurtAndBreak(1, p, userPlayer -> userPlayer.broadcastBreakEvent(hand));
        p.awardStat(Stats.ITEM_USED.get(item));
    }

    static final class Axe extends AxeItem {
        Axe() {
            super(Tiers.IRON, 6F, -3.1F, new Properties().durability(EXECUTIONER_DURABILITY));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return HOLD;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.SPEAR;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(
                Level level, Player player, InteractionHand hand) {
            return begin(player, hand);
        }

        @Override
        public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
            fire(stack, user, remaining, PhantomStrike.AXE);
        }
    }

    static final class Sword extends SwordItem {
        Sword() {
            super(Tiers.IRON, 3, -2.4F, new Properties().durability(SENTINEL_DURABILITY));
        }

        @Override
        public int getUseDuration(ItemStack stack) {
            return HOLD;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.SPEAR;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(
                Level level, Player player, InteractionHand hand) {
            return begin(player, hand);
        }

        @Override
        public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
            fire(stack, user, remaining, PhantomStrike.SWORD);
        }
    }
}
