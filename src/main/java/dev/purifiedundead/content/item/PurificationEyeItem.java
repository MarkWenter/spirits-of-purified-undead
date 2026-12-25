package dev.purifiedundead.content.item;

import dev.purifiedundead.config.PurifiedUndeadConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class PurificationEyeItem extends Item {
    private static final TagKey<Structure> TARGET = TagKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath("purified_undead", "purification_eye_located"));

    // A spawn callback can invoke a server script before the held stack is charged.
    private static final ThreadLocal<Boolean> LAUNCHING = new ThreadLocal<>();

    public PurificationEyeItem() {
        super(new Properties().stacksTo(16));
    }

    public boolean ready(Player player, InteractionHand hand) {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeEnabled)
                && player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && player.getItemInHand(hand).is(this) && !player.getCooldowns().isOnCooldown(this)
                && LAUNCHING.get() == null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(world instanceof ServerLevel server)) return InteractionResultHolder.success(stack);
        if (!ready(player, hand)) return InteractionResultHolder.fail(stack);
        int radius = PurifiedUndeadConfig.purificationEyeRadius();
        // Vanilla ring lookup scans every ring. Keep a 10,000 block floor for alternate placements too.
        var target = server.dimension() == Level.OVERWORLD
                ? server.findNearestMapStructure(TARGET, player.blockPosition(), radius, false) : null;
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.purified_undead.no_church"), true);
            return InteractionResultHolder.fail(stack);
        }
        var eye = new EyeOfEnder(server, player.getX(), player.getY(0.5), player.getZ());
        eye.setItem(stack.copyWithCount(1));
        eye.signalTo(target);
        LAUNCHING.set(true);
        try {
            if (!server.addFreshEntity(eye)) return InteractionResultHolder.fail(stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            int ticks = PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeCooldownTicks);
            if (ticks > 0) player.getCooldowns().addCooldown(this, ticks);
        } finally {
            LAUNCHING.remove();
        }
        server.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
        server.playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 1f, .45f);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level context, java.util.List<Component> lines,
            net.minecraft.world.item.TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
