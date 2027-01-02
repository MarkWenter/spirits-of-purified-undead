package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.blightedrain.content.RainItems;
import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.respiteupdate.RespiteUpdateContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Run against actual loaded recipes, item behavior and block tickers, with and without FD. */
@EventBusSubscriber(modid = "purified_undead")
public final class KitchenServerChecks {
    private static final BlockPos TABLE = new BlockPos(8, -60, 8);
    private static final String FD = "farmersdelight";

    private KitchenServerChecks() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("Kitchen: " + message);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(id(path)).orElseThrow();
    }

    private static Item fdItem(String path) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(FD, path)).orElseThrow();
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getOptional(id(path)).orElseThrow();
    }

    @SubscribeEvent
    public static void start(ServerStartedEvent event) {
        if (!Boolean.getBoolean("purified_undead.kitchenServer")) return;
        var server = event.getServer();
        try {
            ServerLevel level = server.overworld();
            check(server.isDedicatedServer() && level.getChunkSource().getGenerator() instanceof FlatLevelSource,
                    "requires fresh flat development world");
            level.getChunkAt(TABLE);
            check(level.getBlockState(TABLE.below()).is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(TABLE),
                    "test ground occupied");
            boolean loaded = ModList.get().isLoaded(FD);
            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "KitchenTester"));
            player.moveTo(TABLE.south(2), 0, 0);
            entries(level, loaded);
            eating(level, player, loaded);
            drops(level);
            if (loaded) {
                cutting(level, player, "blighted_apple", "blighted_apple_dice");
                cutting(level, player, "blighted_mushroom", "blighted_mushroom_slice");
                System.out.println("KITCHEN_BOARD_OK");
                heaters(level);
                cooking(level, player);
                KitchenRecipesChecks.run(level, TABLE.above());
            }
            System.out.println("KITCHEN_SERVER_OK farmersdelight=" + loaded);
        } catch (Throwable t) {
            System.err.println("KITCHEN_SERVER_FAILED");
            t.printStackTrace();
        } finally {
            server.halt(false);
        }
    }

    private static void entries(ServerLevel level, boolean loaded) {
        var tab = new ArrayList<Item>();
        RespiteUpdateContent.creative(value -> tab.add(value.asItem()));
        for (var name : List.of("blighted_apple", "muddy_tree_core", "profane_feast"))
            check(Collections.frequency(tab, item(name)) == 1, "creative entry " + name);
        for (var name : List.of("blighted_apple_dice", "blighted_mushroom_slice", "witch_cauldron", "blighted_stove")) {
            check(BuiltInRegistries.ITEM.containsKey(id(name)) == loaded, "item availability " + name);
            if (loaded) check(Collections.frequency(tab, item(name)) == 1, "creative entry " + name);
        }
        for (var name : List.of("witch_cauldron", "blighted_stove"))
            check(BuiltInRegistries.BLOCK.containsKey(id(name)) == loaded, "block availability " + name);
        for (var name : List.of("cutting/blighted_apple", "cutting/blighted_mushroom", "witch_cauldron", "blighted_stove"))
            check(level.getRecipeManager().byKey(id(name)).isPresent() == loaded, "recipe availability " + name);
        for (var name : List.of("witch_cauldron", "blighted_stove")) {
            var unlock = level.getServer().getAdvancements().getAdvancement(id("recipes/misc/" + name));
            check((unlock != null) == loaded, "recipe book availability " + name);
        }
        var mush = item("blighted_mushroom");
        craft(level, "profane_feast", Items.AIR, item("blighted_apple"), Items.AIR,
                mush, item("muddy_tree_core"), mush, Items.AIR, Items.BOWL, Items.AIR);
        if (loaded) {
            var iron = Items.IRON_INGOT;
            var steel = ModItems.PURIFIED_ARCSTEEL.get();
            craft(level, "witch_cauldron", Items.BRICK, RainItems.BLIGHTED_TWIG.get(), Items.BRICK,
                    iron, Items.CAULDRON, iron, steel, iron, steel);
            var ingot = Items.NETHERITE_INGOT;
            var brick = Items.NETHER_BRICKS;
            craft(level, "blighted_stove", ingot, ingot, ingot, brick, ModItems.BLIGHTED_SPIRIT.get(), brick,
                    brick, Items.SOUL_CAMPFIRE, brick);
        }
        System.out.println("KITCHEN_ENTRIES_OK farmersdelight=" + loaded);
    }

    private static void craft(ServerLevel level, String output, Item... grid) {
        var slots = new ArrayList<ItemStack>();
        for (var ingredient : grid) slots.add(new ItemStack(ingredient));
        var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
            public boolean stillValid(Player player) { return true; }
        };
        var input = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < slots.size(); i++) input.setItem(i, slots.get(i));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow(() -> new AssertionError("No crafting recipe for " + output));
        var result = recipe.assemble(input, level.registryAccess());
        check(result.is(item(output)) && result.getCount() == 1, "crafting " + output + ": " + result);
    }

    private static ItemStack consume(ServerLevel level, Player player, String path, int points) {
        player.removeAllEffects();
        var food = player.getFoodData();
        food.setFoodLevel(4);
        food.setSaturation(0);
        var result = new ItemStack(item(path)).finishUsingItem(level, player);
        check(food.getFoodLevel() == 4 + points, "nutrition " + path + " = " + food.getFoodLevel());
        return result;
    }

    private static void eating(ServerLevel level, Player player, boolean loaded) {
        var bowl = consume(level, player, "profane_feast", 8);
        check(bowl.is(Items.BOWL) && bowl.getCount() == 1, "feast must return a bowl");
        check(Math.abs(player.getFoodData().getSaturationLevel() - 6.5F) < .001F, "feast saturation");
        var effect = player.getEffect(ModEffects.BLIGHTED_TRANSFORMATION.get());
        check(effect != null && effect.getDuration() == 24_000, "feast effect");
        fruit(level, player, "blighted_apple", 4);
        if (loaded) {
            fruit(level, player, "blighted_apple_dice", 1);
            consume(level, player, "blighted_mushroom_slice", 2);
            check(player.getActiveEffects().isEmpty(), "sliced mushroom should not cause fruit effects");
        }
        System.out.println("KITCHEN_FOOD_OK");
    }

    private static void fruit(ServerLevel level, Player player, String path, int points) {
        int hits = 0;
        for (int i = 0; i < 128; i++) {
            consume(level, player, path, points);
            if (points == 4) check(Math.abs(player.getFoodData().getSaturationLevel() - 2.4F) < .001F,
                    "vanilla apple saturation");
            var poison = player.getEffect(MobEffects.POISON);
            var weakness = player.getEffect(MobEffects.WEAKNESS);
            if (poison == null && weakness == null) continue;
            check(poison != null && poison.getDuration() == 20 && poison.getAmplifier() == 0
                    && weakness != null && weakness.getDuration() == 100 && weakness.getAmplifier() == 0,
                    "meat effect pair " + path);
            hits++;
        }
        check(hits > 0 && hits < 128, "fruit effect must be probabilistic " + path);
        player.removeAllEffects();
    }

    private static void drops(ServerLevel level) {
        var state = RespiteUpdateContent.LEAVES.get().defaultBlockState();
        var fruit = item("blighted_apple");
        int total = 0;
        for (int i = 0; i < 10000; i++) {
            for (var drop : Block.getDrops(state, level, TABLE, null, null, ItemStack.EMPTY))
                if (drop.is(fruit)) total += drop.getCount();
        }
        check(total >= 30 && total <= 130, "apple drops " + total);
        check(Block.getDrops(state, level, TABLE, null, null, new ItemStack(Items.SHEARS))
                .stream().noneMatch(stack -> stack.is(fruit)), "sheared apple");
        ForestLootChecks.run(level, TABLE.west(4));
        System.out.println("KITCHEN_DROPS_OK apples=" + total + "/10000 and treant cores");
    }

    // Exercise FD's own board and random output path. Invoke the optional public methods
    // by name so neither loader has to resolve FD classes on the no-integration run.
    private static void cutting(ServerLevel level, Player player, String input, String output)
            throws ReflectiveOperationException {
        var block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(FD, "cutting_board")).orElseThrow();
        level.setBlockAndUpdate(TABLE, block.defaultBlockState());
        var board = level.getBlockEntity(TABLE);
        check(board != null, "cutting board");
        var add = board.getClass().getMethod("addItem", ItemStack.class);
        var cut = board.getClass().getMethod("processStoredItemUsingTool", ItemStack.class, Player.class);
        var knife = new ItemStack(fdItem("iron_knife"));
        add.invoke(board, new ItemStack(item(input)));
        check(!(boolean) cut.invoke(board, new ItemStack(Items.STICK), player), "accepted stick " + input);
        check((boolean) cut.invoke(board, knife, player), "knife failed " + input);
        var products = level.getEntitiesOfClass(ItemEntity.class, new AABB(TABLE).inflate(2),
                drop -> drop.getItem().is(item(output)));
        check(products.stream().mapToInt(drop -> drop.getItem().getCount()).sum() == 4, "cut yield " + output);
        for (var drop : products) drop.discard();
        level.removeBlock(TABLE, false);
    }

    @SuppressWarnings("unchecked")
    static void tick(ServerLevel level, BlockPos pos, int count) {
        var state = level.getBlockState(pos);
        var pot = level.getBlockEntity(pos);
        check(pot != null, "missing cauldron");
        var ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, pot.getType());
        check(ticker != null, "missing ticker");
        for (int i = 0; i < count; i++) ticker.tick(level, pos, state, pot);
    }

    private static BlockPlaceContext placement(Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(TABLE).add(0, .5, 0), Direction.UP, TABLE, false);
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
        check(context.getClickedPos().equals(TABLE.above()), "unexpected placement target");
        return context;
    }

    private static void heaters(ServerLevel level) {
        var warnings = new ArrayList<Component>();
        var actor = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "HeatTester")) {
            @Override
            public void displayClientMessage(Component message, boolean actionBar) {
                check(actionBar, "heat warning must appear above hotbar");
                warnings.add(message);
            }
        };
        actor.moveTo(TABLE.south(2), 0, 0);
        var cauldron = block("witch_cauldron");
        var stove = block("blighted_stove");
        var ordinary = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(FD, "stove")).orElseThrow();
        var heatWarning = Component.translatable("message.purified_undead.cauldron_heat");
        for (var base : List.of(Blocks.CAMPFIRE, Blocks.FURNACE, Blocks.MAGMA_BLOCK, ordinary, Blocks.STONE, stove)) {
            level.setBlockAndUpdate(TABLE, base.defaultBlockState());
            warnings.clear();
            var state = cauldron.getStateForPlacement(placement(actor, new ItemStack(cauldron)));
            if (base == Blocks.STONE || base == stove) {
                check(state != null && state.is(cauldron) && warnings.isEmpty(), "allowed base " + base);
            } else {
                check(state == null && warnings.equals(List.of(heatWarning)), "reject and warn on " + base);
            }
        }
        System.out.println("KITCHEN_PLACEMENT_OK rejected 4 heaters with warning, allowed stone and blighted stove");
    }

    // Mirror the removal-before-loot order of playerDestroy. A cooked but unplated batch
    // travels inside the dropped block, with no extra serving or container on the ground.
    private static WorldlyContainer moveRice(ServerLevel level, Player player, BlockPos pos) {
        var state = level.getBlockState(pos);
        var old = level.getBlockEntity(pos);
        check(level.removeBlock(pos, false), "remove cooked cauldron");
        var drops = Block.getDrops(state, level, pos, old, player, new ItemStack(Items.IRON_PICKAXE));
        check(drops.size() == 1 && drops.get(0).is(item("witch_cauldron")) && drops.get(0).getCount() == 1,
                "single packed cauldron " + drops);
        var rice = fdItem("cooked_rice");
        check(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                drop -> drop.getItem().is(rice) || drop.getItem().is(Items.BOWL)
                        || drop.getItem().is(item("witch_cauldron"))).isEmpty(), "duplicate loose drops");
        var packed = drops.get(0);
        var result = ((BlockItem) packed.getItem()).place(placement(player, packed));
        check(result.consumesAction() && packed.isEmpty(), "re-place and consume one packed cauldron");
        var pot = (WorldlyContainer) level.getBlockEntity(pos);
        check(pot != null && pot != old, "new cauldron entity");
        tick(level, pos, 2);
        check(pot.getItem(6).is(rice) && pot.getItem(6).getCount() == 2
                && pot.getItem(7).isEmpty() && pot.getItem(8).isEmpty(), "keep unplated rice without free bowls");
        pot.setItem(7, new ItemStack(Items.GLASS_BOTTLE));
        tick(level, pos, 2);
        check(pot.getItem(6).getCount() == 2 && pot.getItem(8).isEmpty()
                && pot.removeItemNoUpdate(7).is(Items.GLASS_BOTTLE), "bottle cannot serve packed rice");
        return pot;
    }

    private static void cooking(ServerLevel level, Player player) throws ReflectiveOperationException {
        var stove = block("blighted_stove").defaultBlockState();
        var pos = TABLE.above();
        level.setBlockAndUpdate(TABLE, Blocks.CAMPFIRE.defaultBlockState());
        level.setBlockAndUpdate(pos, block("witch_cauldron").defaultBlockState());
        var pot = (WorldlyContainer) level.getBlockEntity(pos);
        check(pot != null && pot.getContainerSize() == 9, "cauldron layout");
        check(pot.canPlaceItemThroughFace(0, new ItemStack(fdItem("rice")), Direction.UP),
                "top ingredient insertion");
        pot.setItem(0, new ItemStack(fdItem("rice")));
        tick(level, pos, 120);
        check(pot.getItem(0).is(fdItem("rice")) && pot.getItem(6).isEmpty(), "campfire must not cook");
        level.setBlockAndUpdate(TABLE, Blocks.STONE.defaultBlockState());
        tick(level, pos, 120);
        check(pot.getItem(0).is(fdItem("rice")) && pot.getItem(6).isEmpty(), "stone must not cook");
        level.setBlockAndUpdate(TABLE, stove);
        // FD cooked rice takes 100 ticks. 100 / 1.8, rounded up, is 56.
        tick(level, pos, 55);
        check(pot.getItem(0).is(fdItem("rice")) && pot.getItem(6).isEmpty(), "rice finished early");
        tick(level, pos, 1);
        check(pot.getItem(0).isEmpty() && pot.getItem(6).is(fdItem("cooked_rice"))
                && pot.getItem(6).getCount() == 2, "two servings after 56 ticks " + pot.getItem(6));
        check(pot.getItem(8).isEmpty(), "rice needs bowls");
        pot = moveRice(level, player, pos);
        pot.setItem(7, new ItemStack(Items.BOWL));
        tick(level, pos, 2);
        check(pot.getItem(7).isEmpty() && pot.getItem(6).getCount() == 1
                && pot.getItem(8).is(fdItem("cooked_rice")) && pot.getItem(8).getCount() == 1,
                "one bowl, one serving");
        pot.setItem(7, new ItemStack(Items.BOWL));
        tick(level, pos, 2);
        check(pot.getItem(6).isEmpty() && pot.getItem(7).isEmpty() && pot.getItem(8).getCount() == 2,
                "rice serving count");
        check(pot.canTakeItemThroughFace(8, pot.getItem(8), Direction.DOWN), "bottom output access");
        pot.removeItemNoUpdate(8);
        System.out.println("KITCHEN_PACKING_OK 2 rice restored, 2 bowls consumed, no loose or free meals");

        // FD may raise vanilla stew's stack limit. Leave exactly one free serving in either case.
        int limit = new ItemStack(Items.MUSHROOM_STEW).getMaxStackSize();
        if (limit > 1) pot.setItem(8, new ItemStack(Items.MUSHROOM_STEW, limit - 1));
        pot.setItem(0, new ItemStack(Items.RED_MUSHROOM));
        pot.setItem(1, new ItemStack(Items.BROWN_MUSHROOM));
        pot.setItem(7, new ItemStack(Items.BOWL, 2));
        tick(level, pos, 150);
        check(pot.getItem(0).isEmpty() && pot.getItem(1).isEmpty() && pot.getItem(7).getCount() == 1
                && pot.getItem(8).is(Items.MUSHROOM_STEW) && pot.getItem(8).getCount() == limit
                && pot.getItem(6).is(Items.MUSHROOM_STEW) && pot.getItem(6).getCount() == 1,
                "full soup output must not waste bowls " + pot.getItem(8) + "/" + limit);
        pot.removeItemNoUpdate(8);
        tick(level, pos, 2);
        check(pot.getItem(6).isEmpty() && pot.getItem(7).isEmpty() && pot.getItem(8).is(Items.MUSHROOM_STEW)
                && pot.getItem(8).getCount() == 1, "held second soup");
        pot.removeItemNoUpdate(8);

        // The original dumpling recipe already makes two, with no serving container.
        pot.setItem(0, new ItemStack(fdItem("wheat_dough")));
        pot.setItem(1, new ItemStack(fdItem("cabbage")));
        pot.setItem(2, new ItemStack(fdItem("onion")));
        pot.setItem(3, new ItemStack(Items.BROWN_MUSHROOM));
        tick(level, pos, 115);
        check(pot.getItem(8).is(fdItem("dumplings")) && pot.getItem(8).getCount() == 4,
                "double multi-item dish " + pot.getItem(8));
        check(pot.getItem(6).isEmpty() && pot.getItem(7).isEmpty(), "dumplings container");
        for (int i = 0; i < 4; i++) check(pot.getItem(i).isEmpty(), "unconsumed dumpling ingredient " + i);

        var other = TABLE.east(2);
        level.setBlockAndUpdate(other, stove);
        var original = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(FD, "cooking_pot")).orElseThrow();
        level.setBlockAndUpdate(other.above(), original.defaultBlockState());
        var fdPot = level.getBlockEntity(other.above());
        check(fdPot != null && (boolean) fdPot.getClass().getMethod("isHeated").invoke(fdPot),
                "FD pot did not recognize stove");
        System.out.println("KITCHEN_COOKING_OK 100->56 ticks, 2 rice, 2 soup, 4 dumplings, automation, FD heat");
    }
}
