package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;
import static dev.purifiedundead.blightedrain.content.CliffYouthItem.enchantment;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

final class FallenArcherItem extends BowItem {
    FallenArcherItem() {
        super(new Properties().durability(BOW_CHARGES));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        var stack = p.getItemInHand(hand);
        if (SpiritWeapons.charges(stack) == 0) return InteractionResultHolder.fail(stack);
        var result = super.use(level, p, hand);
        if (!level.isClientSide() && result.getResult().consumesAction() && p.isUsingItem())
            SpiritSounds.draw(p);
        return result;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean held) {
        SpiritItem.recharge(stack, level, owner, slot);
    }

    @Override
    public void releaseUsing(ItemStack bow, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player p) || SpiritWeapons.charges(bow) <= 0) return;
        var ammo = p.getProjectile(bow);
        boolean free =
                p.getAbilities().instabuild
                        || enchantment(bow, level, Enchantments.INFINITY_ARROWS) > 0;
        int ticks =
                net.minecraftforge.event.ForgeEventFactory.onArrowLoose(
                        bow, level, p, getUseDuration(bow) - remaining, !ammo.isEmpty() || free);
        if (ticks < 0 || ammo.isEmpty() && !free) return;
        float pull = getPowerForTime(ticks);
        if (pull < .1F) return;
        if (ammo.isEmpty()) ammo = new ItemStack(Items.ARROW);
        ArrowItem item = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
        boolean infinite = p.getAbilities().instabuild || item.isInfinite(ammo, bow, p);
        if (!level.isClientSide()) {
            int power = enchantment(bow, level, Enchantments.POWER_ARROWS);
            int punch = enchantment(bow, level, Enchantments.PUNCH_ARROWS);
            int flame = enchantment(bow, level, Enchantments.FLAMING_ARROWS);
            int count = pull == 1 ? BOW_ARROWS : 1;
            FallenVolley volley = count > 1 ? new FallenVolley() : null;
            boolean fired = false;
            for (int i = 0; i < count; i++) {
                AbstractArrow arrow = customArrow(item.createArrow(level, ammo, p));
                if (pull == 1 && i == 0) arrow.setCritArrow(true);
                if (power > 0) arrow.setBaseDamage(arrow.getBaseDamage() + power * .5 + .5);
                if (punch > 0) arrow.setKnockback(punch);
                if (flame > 0) arrow.setSecondsOnFire(100);
                if (infinite || i > 0) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                arrow.getPersistentData().putBoolean("purified_undead:fallen_arrow", true);
                if (volley != null) volley.attach(arrow);
                launch(p, arrow, i, count, pull * 3);
                fired |= level.addFreshEntity(arrow);
            }
            if (!fired) return;
            if (!infinite) {
                ammo.shrink(1);
                if (ammo.isEmpty()) p.getInventory().removeItem(ammo);
            }
            SpiritItem.spend(bow);
        }
        level.playSound(
                null,
                p.getX(),
                p.getY(),
                p.getZ(),
                SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS,
                1,
                1 / (level.random.nextFloat() * .4F + 1.2F) + pull * .5F);
        p.awardStat(Stats.ITEM_USED.get(this));
    }

    private static void launch(
            LivingEntity user,
            net.minecraft.world.entity.projectile.Projectile arrow,
            int index,
            int count,
            float speed) {
        float fraction = count == 1 ? 0 : index / (float) (count - 1);
        float offset = count == 1 ? 0 : (fraction - .5F) * BOW_SPREAD;
        arrow.shootFromRotation(
                user,
                user.getXRot() + offset,
                user.getYRot(),
                0,
                speed * (1 - .36F * fraction),
                count == 1 ? 1 : 0);
    }
}
