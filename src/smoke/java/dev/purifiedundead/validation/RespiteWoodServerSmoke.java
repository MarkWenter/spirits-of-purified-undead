package dev.purifiedundead.validation;

import static dev.purifiedundead.validation.RespiteWoodChecks.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "purified_undead")
public final class RespiteWoodServerSmoke {
    @SubscribeEvent
    public static void start(ServerStartedEvent event) {
        if (!enabled("woodServer")) return;
        try {
            ServerLevel level = event.getServer().overworld();
            BlockPos pos = new BlockPos(8, 95, 8);
            level.getChunkAt(pos);
            for (String name : ITEMS) item(name);
            crafting(level);
            placements(level, pos);
            drops(level, pos);
            RespiteWoodForestChecks.run(level);
            System.out.println("RESPITE_WOOD_SERVER_OK");
        } catch (RuntimeException | Error failure) {
            System.err.println("RESPITE_WOOD_SERVER_FAILED " + failure);
            throw failure;
        } finally {
            event.getServer().halt(false);
        }
    }

    private static void craft(ServerLevel level, Item result, int count, String... rows) {
        int width = rows[0].length();
        var slots = new ArrayList<ItemStack>();
        for (String row : rows) {
            for (char c : row.toCharArray()) {
                slots.add(switch (c) {
                    case ' ' -> ItemStack.EMPTY;
                    case 'P' -> new ItemStack(item("blighted_planks"));
                    case 'L' -> new ItemStack(item("blighted_log"));
                    case 'W' -> new ItemStack(item("blighted_wood"));
                    case 'S' -> new ItemStack(item("stripped_blighted_log"));
                    case 'T' -> new ItemStack(item("stripped_blighted_wood"));
                    case 'I' -> new ItemStack(Items.STICK);
                    case 'C' -> new ItemStack(Items.CHAIN);
                    case 'H' -> new ItemStack(Items.CHEST);
                    case 'B' -> new ItemStack(item("blighted_boat"));
                    case 'M' -> new ItemStack(item("blighted_mushroom"));
                    case 'R' -> new ItemStack(Items.RED_MUSHROOM);
                    case 'D' -> new ItemStack(Items.BROWN_MUSHROOM);
                    case 'O' -> new ItemStack(Items.BOWL);
                    default -> throw new AssertionError(c);
                });
            }
        }
        var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                return ItemStack.EMPTY;
            }

            public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                return true;
            }
        };
        var input = new net.minecraft.world.inventory.TransientCraftingContainer(menu, width, rows.length);
        for (int i = 0; i < slots.size(); i++) input.setItem(i, slots.get(i));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow(() -> new AssertionError("Missing recipe for " + result));
        var output = recipe.assemble(input, level.registryAccess());
        check(output.is(result) && output.getCount() == count, "Expected " + count + " " + result + ", got " + output);
    }

    private static void crafting(ServerLevel level) {
        for (String log : List.of("L", "W", "S", "T")) craft(level, item("blighted_planks"), 4, log);
        craft(level, item("blighted_wood"), 3, "LL", "LL");
        craft(level, item("stripped_blighted_wood"), 3, "SS", "SS");
        craft(level, item("blighted_stairs"), 4, "P  ", "PP ", "PPP");
        craft(level, item("blighted_slab"), 6, "PPP");
        craft(level, item("blighted_fence"), 3, "PIP", "PIP");
        craft(level, item("blighted_fence_gate"), 1, "IPI", "IPI");
        craft(level, item("blighted_door"), 3, "PP", "PP", "PP");
        craft(level, item("blighted_trapdoor"), 2, "PPP", "PPP");
        craft(level, item("blighted_button"), 1, "P");
        craft(level, item("blighted_pressure_plate"), 1, "PP");
        craft(level, item("blighted_sign"), 3, "PPP", "PPP", " I ");
        craft(level, item("blighted_hanging_sign"), 6, "C C", "SSS", "SSS");
        craft(level, item("blighted_boat"), 1, "P P", "PPP");
        craft(level, item("blighted_chest_boat"), 1, "HB");
        craft(level, Items.CRAFTING_TABLE, 1, "PP", "PP");
        craft(level, Items.STICK, 4, "P", "P");
        craft(level, Items.MUSHROOM_STEW, 1, "DM", "O ");
        craft(level, Items.MUSHROOM_STEW, 1, "OR", " D");
        System.out.println("RESPITE_WOOD_RECIPES_OK");
    }

    private static void placements(ServerLevel level, BlockPos pos) {
        var player = FakePlayerFactory.getMinecraft(level);
        var axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        for (String name : List.of("blighted_log", "blighted_wood")) {
            var log = block(name).defaultBlockState();
            check(log.is(BlockTags.LOGS) && new ItemStack(item(name)).is(ItemTags.LOGS), "logs " + name);
            for (var axis : Direction.Axis.values()) {
                level.setBlockAndUpdate(pos, log.setValue(RotatedPillarBlock.AXIS, axis));
                axe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                var state = level.getBlockState(pos);
                check(state.is(block("stripped_" + name))
                        && state.getValue(RotatedPillarBlock.AXIS) == axis, "strip " + name + " " + axis);
            }
        }
        check(new ItemStack(item("blighted_planks")).is(ItemTags.PLANKS), "planks");
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        var grass = block("blighted_grass").defaultBlockState();
        check(grass.canSurvive(level, pos), "short grass");
        DoublePlantBlock.placeAt(level, block("tall_blighted_grass").defaultBlockState(), pos, 3);
        check(level.getBlockState(pos.above()).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER,
                "upper grass");
        level.removeBlock(pos, false);
        check(level.isEmptyBlock(pos.above()), "upper grass cleanup");
        level.setBlockAndUpdate(pos.below(), Blocks.MYCELIUM.defaultBlockState());
        check(block("blighted_mushroom").defaultBlockState().canSurvive(level, pos), "mushroom");
        level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
        for (String name : List.of("blighted_sign", "blighted_wall_sign",
                "blighted_hanging_sign", "blighted_wall_hanging_sign")) {
            level.setBlockAndUpdate(pos, block(name).defaultBlockState());
            var entity = (SignBlockEntity) level.getBlockEntity(pos);
            check(entity != null && entity.getType().isValid(level.getBlockState(pos)), "entity " + name);
            check(entity.updateText(text -> text.setMessage(0, Component.literal(name)), true), "write " + name);
            check(name.equals(entity.getText(true).getMessage(0, false).getString()), "read " + name);
        }
        var pool = pos.west(4);
        level.setBlockAndUpdate(pool, Blocks.WATER.defaultBlockState());
        var area = new net.minecraft.world.phys.AABB(pool).inflate(2);
        player.getAbilities().instabuild = false;
        player.moveTo(pool.getX() + .5, pool.getY() + 1.5, pool.getZ() + .5, 0, 90);
        for (String name : List.of("blighted_boat", "blighted_chest_boat")) {
            var held = new ItemStack(item(name));
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            // The hull extends 3/16 of a block beyond the centre water block.
            level.setBlockAndUpdate(pool.east(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pool.east().above(), Blocks.STONE.defaultBlockState());
            held.use(level, player, InteractionHand.MAIN_HAND);
            check(!held.isEmpty() && level.getEntitiesOfClass(Boat.class, area).isEmpty(), "blocked " + name);
            level.removeBlock(pool.east().above(), false);
            level.removeBlock(pool.east(), false);
            held.use(level, player, InteractionHand.MAIN_HAND);
            var boats = level.getEntitiesOfClass(Boat.class, area);
            check(held.isEmpty() && boats.size() == 1, "launch " + name);
            Boat boat = boats.get(0);
            check(boat.getType() == BuiltInRegistries.ENTITY_TYPE.getOptional(id(name)).orElseThrow()
                    && boat.getDropItem() == item(name), "boat item " + name);
            boat.discard();
        }
        System.out.println("RESPITE_WOOD_BOATS_OK");
        System.out.println("RESPITE_WOOD_BLOCKS_OK");
    }

    private static void drops(ServerLevel level, BlockPos pos) {
        var leaves = block("blighted_leaves").defaultBlockState();
        check(leaves.is(BlockTags.LEAVES), "leaf tag");
        var placed = leaves.setValue(LeavesBlock.PERSISTENT, true);
        var silk = new ItemStack(Items.DIAMOND_HOE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        for (var tool : List.of(silk, new ItemStack(Items.SHEARS))) {
            var stacks = Block.getDrops(leaves, level, pos, null, null, tool);
            check(stacks.size() == 1 && stacks.get(0).is(item("blighted_leaves")), "leaf harvest");
        }
        var soil = block("ashen_soil").defaultBlockState();
        var ordinary = Block.getDrops(soil, level, pos, null, null, new ItemStack(Items.DIAMOND_SHOVEL));
        var exact = Block.getDrops(soil, level, pos, null, null, silk);
        check(ordinary.size() == 1 && ordinary.get(0).is(Items.DIRT), "ordinary soil drops");
        check(exact.size() == 1 && exact.get(0).is(item("ashen_soil")), "silk soil drops");
        var fruit = item("blighted_apple");
        int apples = 0, placedApples = 0;
        int twigs = 0, placedTwigs = 0, sticks = 0, saplings = 0, placedSaplings = 0;
        for (int roll = 0; roll < 10000; roll++) {
            for (var stack : Block.getDrops(leaves, level, pos, null, null, ItemStack.EMPTY)) {
                if (stack.is(item("blighted_twig"))) twigs++;
                else if (stack.is(Items.STICK)) sticks++;
                else if (stack.is(item("blighted_sapling"))) saplings++;
                else if (stack.is(fruit)) {
                    check(stack.getCount() == 1, "single leaf apple");
                    apples++;
                } else throw new AssertionError("Unexpected leaf loot " + stack);
            }
            for (var stack : Block.getDrops(placed, level, pos, null, null, ItemStack.EMPTY)) {
                if (stack.is(item("blighted_twig"))) placedTwigs++;
                else if (stack.is(item("blighted_sapling"))) placedSaplings++;
                else if (stack.is(fruit)) {
                    check(stack.getCount() == 1, "single placed leaf apple");
                    placedApples++;
                } else if (!stack.is(Items.STICK)) throw new AssertionError("Unexpected placed leaf loot " + stack);
            }
        }
        // Broad sanity bounds. The exact chances live in the loot table.
        check(twigs > 35 && twigs < 180 && sticks > 110 && sticks < 320,
                "leaf loot twigs=" + twigs + " sticks=" + sticks);
        check(placedTwigs > 35 && placedTwigs < 180, "placed leaf twigs=" + placedTwigs);
        check(saplings > 350 && saplings < 650 && placedSaplings > 350 && placedSaplings < 650,
                "leaf saplings " + saplings + "/" + placedSaplings);
        check(apples >= 30 && apples <= 130 && placedApples >= 30 && placedApples <= 130,
                "leaf apples " + apples + "/" + placedApples);
        System.out.println("RESPITE_WOOD_LEAVES_OK rolls=10000/state twigs=" + twigs
                + " placedTwigs=" + placedTwigs + " sticks=" + sticks
                + " saplings=" + saplings + " placedSaplings=" + placedSaplings
                + " apples=" + apples + " placedApples=" + placedApples);
    }
}
