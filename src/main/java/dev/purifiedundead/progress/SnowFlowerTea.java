package dev.purifiedundead.progress;

import dev.purifiedundead.content.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/** The real tea owns its own effects. Only our fallback drink ever arms the sleep hook. */
@Mod.EventBusSubscriber(modid = "purified_undead")
public final class SnowFlowerTea {
    private static final ResourceLocation RING =
            ResourceLocation.fromNamespaceAndPath("enigmaticlegacy", "cursed_ring");
    private static final ResourceLocation TEA =
            ResourceLocation.fromNamespaceAndPath("enigmaticdelicacy", "astral_tea");
    private static final String CRAFTED = "purified_undead:snow_flower_crafted";
    private static final String SOOTHED = "purified_undead:cha_sleep";

    private SnowFlowerTea() {}

    private static boolean wearingRing(Player player) {
        var ring = BuiltInRegistries.ITEM.getOptional(RING).orElse(null);
        return ring != null && CuriosApi.getCuriosInventory(player)
                .map(curios -> curios.isEquipped(stack -> stack.is(ring))).orElse(false);
    }

    // The loader copies this subtag on death and returning from the End.
    private static CompoundTag persisted(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent
    public static void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getCrafting().is(ModItems.SNOW_FLOWER.get())) return;
        var data = persisted(player);
        if (data.getBoolean(CRAFTED)) return;
        // Record the first craft even if the ring was absent. ResultSlot awards the stat
        // before this event, so exclude the current output when checking older saves.
        data.putBoolean(CRAFTED, true);
        if (player.getStats().getValue(Stats.ITEM_CRAFTED, ModItems.SNOW_FLOWER.get())
                > event.getCrafting().getCount() || !wearingRing(player)) return;
        var gift = BuiltInRegistries.ITEM.getOptional(TEA).orElseGet(ModItems.CELESTIAL_SOOTHING_CHA);
        player.getInventory().placeItemBackInInventory(gift.getDefaultInstance(), false);
    }

    public static void drink(ServerPlayer player) {
        persisted(player).putBoolean(SOOTHED, true);
    }

    public static boolean soothed(Player player) {
        return player instanceof ServerPlayer serverPlayer
                && serverPlayer.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(SOOTHED);
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(ModItems.CELESTIAL_SOOTHING_CHA.get())
                && event.getEntity() != null && wearingRing(event.getEntity())) {
            event.getToolTip().add(Component.translatable("item.purified_undead.celestial_soothing_cha.summary")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @SubscribeEvent
    public static void sleeping(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player && player.isSleeping()
                && player.getSleepTimer() == 30 && soothed(player) && wearingRing(player)) {
            player.sendSystemMessage(Component.translatable("message.purified_undead.cha_sleep")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    @SubscribeEvent
    public static void wake(PlayerWakeUpEvent event) {
        if (!event.wakeImmediately() && event.getEntity() instanceof ServerPlayer player
                && soothed(player) && wearingRing(player)) {
            persisted(player).remove(SOOTHED);
        }
    }
}
