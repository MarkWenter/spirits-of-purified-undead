package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public final class SpiritItem extends Item {
    enum Kind {
        FLAIL,
        RAVEN,
        HOUND,
        CLOUD,
        FLOWER,
        GARDEN,
        CHIEF,
        LEADER,
        ORPHAN,
        SHELL
    }

    final Kind kind;

    SpiritItem(Kind kind, int uses) {
        super(uses == 0 ? new Properties().stacksTo(1) : new Properties().durability(uses));
        this.kind = kind;
    }

    private Item reference() {
        return switch (kind) {
            case FLAIL, LEADER -> Items.IRON_SWORD;
            case RAVEN, SHELL, CHIEF -> Items.BOW;
            default -> Items.AIR;
        };
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return reference() != Items.AIR;
    }

    @Override
    public int getEnchantmentValue() {
        return kind == Kind.FLAIL || kind == Kind.LEADER ? 14 : 1;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment e) {
        return reference() != Items.AIR
                && e != Enchantments.INFINITY_ARROWS
                && e.canEnchant(new ItemStack(reference()));
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return EnchantmentHelper.getEnchantments(book).keySet().stream()
                .allMatch(e -> canApplyAtEnchantingTable(stack, e));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (SpiritWeapons.charges(stack) == 0 || p.getCooldowns().isOnCooldown(this))
            return InteractionResultHolder.fail(stack);
        if (p instanceof ServerPlayer sp) {
            boolean returning =
                    switch (kind) {
                        case RAVEN -> SpiritSummons.active(sp, "raven");
                        case HOUND -> SpiritSummons.active(sp, "hound");
                        default -> false;
                    };
            boolean created =
                    switch (kind) {
                        case CHIEF -> ArsenalCast.fireball(sp, stack);
                        case LEADER -> SiegridFlail.cast(sp, stack);
                        case ORPHAN -> SpiritSummons.dragon(sp);
                        case FLAIL -> SiegridFlail.cast(sp, stack);
                        case RAVEN -> SpiritSummons.raven(sp, stack);
                        case HOUND -> SpiritSummons.hound(sp);
                        case CLOUD -> SpiritSummons.cloud(sp, SporeCloud.SPORE);
                        case FLOWER -> SpiritSummons.cloud(sp, SporeCloud.FLOWER);
                        case GARDEN -> SpiritSummons.cloud(sp, SporeCloud.GARDEN);
                        case SHELL -> SpiritSummons.volley(sp, stack);
                    };
            if (!created) return InteractionResultHolder.fail(stack);
            SpiritSounds.cast(sp, kind, returning);
            spend(stack);
            p.getCooldowns()
                    .addCooldown(
                            this,
                            kind == Kind.CHIEF
                                    ? ArsenalConfig.CHIEF_COOLDOWN
                                    : kind == Kind.SHELL ? VOLLEY_TICKS : 4);
            p.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    // Charges are a resource. Vanilla damage/break hooks must not consume an empty item.
    static void spend(ItemStack stack) {
        if (stack.isDamageableItem())
            stack.setDamageValue(Math.min(stack.getMaxDamage(), stack.getDamageValue() + 1));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean held) {
        recharge(stack, level, owner, slot);
    }

    static void recharge(ItemStack stack, Level level, Entity owner, int slot) {
        if (level.isClientSide() || !(owner instanceof Player) || !stack.isDamaged()) return;
        int batch = REPAIR_TICKS % 20 == 0 ? 20 : REPAIR_TICKS % 5 == 0 ? 5 : 1;
        if (Math.floorMod(owner.tickCount + slot, batch) != 0) return;
        var data = stack.getOrCreateTag();
        int ticks =
                Math.max(0, Math.min(REPAIR_TICKS - 1, data.getInt("SpiritRecoveryTicks"))) + batch;
        if (ticks >= REPAIR_TICKS) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
            ticks -= REPAIR_TICKS;
        }
        if (stack.isDamaged() && ticks > 0) data.putInt("SpiritRecoveryTicks", ticks);
        else data.remove("SpiritRecoveryTicks");
    }
}
