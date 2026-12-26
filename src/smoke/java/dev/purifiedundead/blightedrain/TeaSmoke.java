package dev.purifiedundead.blightedrain;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.progress.SnowFlowerTea;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Works with no addons, the ring alone, or the ring and Enigmatic Delicacy. */
public final class TeaSmoke {
    private TeaSmoke() {}

    private static void check(boolean pass, String message) {
        if (!pass) throw new IllegalStateException("TEA_FAILED: " + message);
    }

    private static void craft(FakePlayer player) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player,
                ModItems.SNOW_FLOWER.get().getDefaultInstance(), new SimpleContainer(4)));
    }

    private static void equip(FakePlayer player, Item ring) {
        var slots = CuriosApi.getCuriosInventory(player).orElseThrow(IllegalStateException::new)
                .getCurios().get("ring").getStacks();
        slots.setStackInSlot(0, ring.getDefaultInstance());
    }

    private static void expectSleep(FakePlayer player, boolean allowed) {
        try {
            var legacy = Class.forName("com.aizistral.enigmaticlegacy.EnigmaticLegacy");
            Object handler = legacy.getField("enigmaticHandler").get(null);
            var method = handler.getClass().getMethod("onPlayerTick", LivingEvent.LivingTickEvent.class);
            var counter = Player.class.getDeclaredField("sleepCounter");
            counter.setAccessible(true);
            player.tickCount = 23;
            player.setSleepingPos(player.blockPosition());
            counter.setInt(player, 99);
            method.invoke(handler, new LivingEvent.LivingTickEvent(player));
            check(player.getSleepTimer() == (allowed ? 99 : 90), "curse sleep cap " + allowed);
            player.clearSleepingPos();
            counter.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("TEA_FAILED: ring integration", e);
        }
    }

    public static void run(ServerLevel level) {
        var registry = BuiltInRegistries.ITEM;
        var ring = registry.getOptional(ResourceLocation.fromNamespaceAndPath(
                "enigmaticlegacy", "cursed_ring")).orElse(null);
        var tea = registry.getOptional(ResourceLocation.fromNamespaceAndPath(
                "enigmaticdelicacy", "astral_tea")).orElse(null);
        var cha = ModItems.CELESTIAL_SOOTHING_CHA.get();
        var stack = new ItemStack(cha);
        check(stack.getMaxStackSize() == 16 && stack.getUseAnimation() == UseAnim.DRINK
                && stack.getRarity() == Rarity.RARE && stack.getCraftingRemainingItem().is(Items.GLASS_BOTTLE),
                "tea properties");

        var bare = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "BareTea"));
        if (ring != null) bare.getInventory().add(new ItemStack(ring));
        craft(bare);
        check(bare.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                .getBoolean("purified_undead:snow_flower_crafted"), "first craft persisted");
        if (ring != null) equip(bare, ring);
        craft(bare);
        check(bare.getInventory().countItem(cha) == 0 && (tea == null || bare.getInventory().countItem(tea) == 0),
                "unequipped first craft and no late claim");

        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "RingTea"));
        var food = stack.getFoodProperties(player);
        check(stack.getUseDuration() == 32 && food != null && food.canAlwaysEat()
                && food.getNutrition() == 0, "drink and nutrition");
        if (ring != null) {
            equip(player, ring);
            craft(player);
            craft(player);
            check(player.getInventory().countItem(tea == null ? cha : tea) == 1, "single gift");
            if (tea != null) check(player.getInventory().countItem(cha) == 0, "real tea preferred");
            expectSleep(player, false);
        }
        check(stack.finishUsingItem(level, player).is(Items.GLASS_BOTTLE) && SnowFlowerTea.soothed(player),
                "drink arms sleep and returns bottle");
        if (ring != null) {
            expectSleep(player, true);
            SnowFlowerTea.wake(new PlayerWakeUpEvent(player, true, true));
            check(SnowFlowerTea.soothed(player), "interrupted sleep");
            SnowFlowerTea.wake(new PlayerWakeUpEvent(player, false, false));
            check(!SnowFlowerTea.soothed(player), "one sleep consumed");
            expectSleep(player, false);
        }
        System.out.println("TEA_OK ring=" + (ring != null) + " delicacy=" + (tea != null));
    }
}
