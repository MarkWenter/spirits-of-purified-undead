package dev.purifiedundead.blightedrain;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.blightedrain.mob.BlightedMobContent;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.progress.EleineAcquisitionEvents;
import dev.purifiedundead.progress.ProgressManagement;
import java.io.File;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Dedicated server fixture for the painting, heart and optional tea. */
@Mod.EventBusSubscriber(modid = "purified_undead")
public final class PaintingServerSmoke {
    @SubscribeEvent
    public static void start(ServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("purified_undead.paintingServer")) return;
        var expected = new File(System.getProperty("purified_undead.paintingDirectory"));
        check(expected.getCanonicalFile().equals(new File(".").getCanonicalFile()), "test directory");
        var level = event.getServer().overworld();
        painting(level);
        TiredHeartSmoke.run(level);
        TeaSmoke.run(level);
        System.out.println("PAINTING_SERVER_OK");
        event.getServer().halt(false);
    }

    private static void painting(ServerLevel level) {
        var id = ResourceLocation.fromNamespaceAndPath("purified_undead", "ungifted_painting");
        var recipe = (CraftingRecipe) level.getServer().getRecipeManager().byKey(id).orElseThrow();
        var picture = ModItems.UNGIFTED_PAINTING.get();
        var spirit = ModItems.BLIGHTED_SPIRIT.get();
        var heart = ModItems.TIRED_HEART.get();
        check(PurifiedUndeadScripts.ungiftedPaintingEnabled(), "acquisition enabled");
        check(PurifiedUndeadScripts.isUngiftedPainting(new ItemStack(picture))
                && !PurifiedUndeadScripts.isUngiftedPainting(new ItemStack(heart)), "item script");
        for (boolean reverse : new boolean[] {false, true}) {
            var stacks = List.of(ItemStack.EMPTY, new ItemStack(reverse ? Items.PAINTING : spirit),
                    new ItemStack(reverse ? spirit : Items.PAINTING), ItemStack.EMPTY);
            var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                    return ItemStack.EMPTY;
                }

                public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                    return true;
                }
            };
            var input = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 2, 2);
            for (int i = 0; i < 4; i++) input.setItem(i, stacks.get(i));
            check(recipe.matches(input, level), "shapeless");
            var result = recipe.assemble(input, level.registryAccess());
            check(result.is(picture) && result.getCount() == 1 && result.getMaxStackSize() == 16, "painting");
        }
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Painting"));
        var events = new EleineAcquisitionEvents();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(heart));
        events.onLivingDeath(new LivingDeathEvent(EntityType.DROWNED.create(level),
                level.damageSources().playerAttack(player)));
        check(ProgressManagement.snapshot(player).eleineDrownedKills() == 0, "no heart kills");
        int count = PurifiedUndeadScripts.ungiftedPaintingKillsRequired();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(picture, 2));
        for (int i = 0; i <= count; i++) {
            var mob = i % 2 == 0 ? EntityType.DROWNED.create(level) : BlightedMobContent.WITCH.get().create(level);
            events.onLivingDeath(new LivingDeathEvent(mob, level.damageSources().playerAttack(player)));
            check(ProgressManagement.snapshot(player).eleineDrownedKills() == Math.min(i + 1, count), "count");
            check(player.getOffhandItem().getCount() == (i + 1 < count ? 2 : 1), "consume once");
        }
        check(player.getInventory().countItem(ModItems.ELEINE_WARRIOR.get()) == 1, "one Eleine");
        System.out.println("PAINTING_REWARD_OK shapeless x2, heart excluded, mixed kills=" + count);
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
