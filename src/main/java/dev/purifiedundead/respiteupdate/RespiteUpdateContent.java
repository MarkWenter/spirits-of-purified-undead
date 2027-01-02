package dev.purifiedundead.respiteupdate;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.extensions.IForgeBlock;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Blighted timber and understory. Natural generation is independent of block registration. */
public final class RespiteUpdateContent {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, PurifiedUndead.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, PurifiedUndead.MOD_ID);

    private static final Supplier<Block> STRIPPED_LOG =
            block("stripped_blighted_log", () -> new Timber(Blocks.STRIPPED_OAK_LOG, null));
    private static final Supplier<Block> STRIPPED_WOOD =
            block("stripped_blighted_wood", () -> new Timber(Blocks.STRIPPED_OAK_WOOD, null));
    public static final Supplier<Block> LOG =
            block("blighted_log", () -> new Timber(Blocks.OAK_LOG, STRIPPED_LOG));
    private static final Supplier<Block> WOOD =
            block("blighted_wood", () -> new Timber(Blocks.OAK_WOOD, STRIPPED_WOOD));
    public static final Supplier<Block> PLANKS = block("blighted_planks", Planks::new);

    public static final Supplier<Block> LEAVES;
    public static final Supplier<Block> GRASS;

    static {
        block("blighted_stairs", Stairs::new);
        block("blighted_slab", Slab::new);
        block("blighted_fence", Fence::new);
        block("blighted_fence_gate", Gate::new);
        block(
                "blighted_door",
                () -> new DoorBlock(wood(Blocks.OAK_DOOR), BlockSetType.OAK),
                DoubleHighBlockItem::new);
        block(
                "blighted_trapdoor",
                () -> new TrapDoorBlock(wood(Blocks.OAK_TRAPDOOR), BlockSetType.OAK));
        block(
                "blighted_button",
                () -> new ButtonBlock(wood(Blocks.OAK_BUTTON), BlockSetType.OAK, 30, true));
        block(
                "blighted_pressure_plate",
                () ->
                        new PressurePlateBlock(
                                PressurePlateBlock.Sensitivity.EVERYTHING,
                                wood(Blocks.OAK_PRESSURE_PLATE),
                                BlockSetType.OAK));
        LEAVES = block("blighted_leaves", Foliage::new);
        GRASS = block("blighted_grass", Grass::new);
    }

    public static final Supplier<Block> TALL_GRASS =
            block("tall_blighted_grass", TallGrass::new, DoubleHighBlockItem::new);
    public static final Supplier<Block> MUSHROOM = block("blighted_mushroom", Mushroom::new);

    public static final Supplier<Block> SOIL =
            block(
                    "ashen_soil",
                    () -> new SnowyDirtBlock(
                            Properties.of()
                                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                                    .strength(0.6F)
                                    .sound(SoundType.GRASS)));
    public static final Supplier<Block> SAPLING = block("blighted_sapling", BlightedTrees::sapling);

    private RespiteUpdateContent() {}

    private static Supplier<Block> block(String name, Supplier<Block> factory) {
        return block(name, factory, BlockItem::new);
    }

    private static Supplier<Block> block(
            String name,
            Supplier<Block> factory,
            java.util.function.BiFunction<Block, Item.Properties, BlockItem> item) {
        Supplier<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> item.apply(block.get(), new Item.Properties()));
        return block;
    }

    private static Properties wood(Block base) {
        return Properties.copy(base).mapColor(MapColor.COLOR_GRAY);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BlightedSigns.register(bus);
        BlightedBoats.register(bus);
        BlightedTrees.register(bus);
        dev.purifiedundead.respiteupdate.mob.ForestMobs.register(bus);
        dev.purifiedundead.respiteupdate.kitchen.RespiteFoods.register(bus);
        dev.purifiedundead.respiteupdate.kitchen.KitchenContent.register(bus);
        dev.purifiedundead.respiteupdate.forest.ForestEcology.register(bus);
    }

    public static void creative(Consumer<ItemLike> output) {
        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
        BlightedSigns.creative(output);
        BlightedBoats.creative(output);
        dev.purifiedundead.respiteupdate.mob.ForestMobs.creative(output);
        dev.purifiedundead.respiteupdate.kitchen.RespiteFoods.creative(output);
        dev.purifiedundead.respiteupdate.kitchen.KitchenContent.creative(output);
    }

    // Match the vanilla fire table without writing to the global burn/ignition maps.
    private interface Burnable extends IForgeBlock {
        private boolean wet(BlockState state) {
            return state.hasProperty(BlockStateProperties.WATERLOGGED)
                    && state.getValue(BlockStateProperties.WATERLOGGED);
        }

        @Override
        default int getFlammability(
                BlockState state, BlockGetter world, BlockPos pos, Direction face) {
            if (wet(state)) return 0;
            if (this instanceof Timber) return 5;
            if (this instanceof Foliage) return 60;
            return this instanceof BushBlock ? 100 : 20;
        }

        @Override
        default int getFireSpreadSpeed(
                BlockState state, BlockGetter world, BlockPos pos, Direction face) {
            if (wet(state)) return 0;
            if (this instanceof Foliage) return 30;
            return this instanceof BushBlock ? 60 : 5;
        }
    }

    private static final class Timber extends RotatedPillarBlock implements Burnable {
        private final Supplier<Block> stripped;

        Timber(Block base, Supplier<Block> stripped) {
            super(
                    wood(base)
                            .mapColor(
                                    stripped == null
                                            ? MapColor.COLOR_RED
                                            : MapColor.COLOR_LIGHT_GRAY));
            this.stripped = stripped;
        }

        @Override
        public BlockState getToolModifiedState(
                BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
            if (stripped != null
                    && action == ToolActions.AXE_STRIP
                    && context.getItemInHand().canPerformAction(action)) {
                return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
            return super.getToolModifiedState(state, context, action, simulate);
        }
    }

    private static final class Planks extends Block implements Burnable {
        Planks() {
            super(wood(Blocks.OAK_PLANKS));
        }
    }

    private static final class Stairs extends StairBlock implements Burnable {
        Stairs() {
            super(() -> PLANKS.get().defaultBlockState(), wood(Blocks.OAK_STAIRS));
        }
    }

    private static final class Slab extends SlabBlock implements Burnable {
        Slab() {
            super(wood(Blocks.OAK_SLAB));
        }
    }

    private static final class Fence extends FenceBlock implements Burnable {
        Fence() {
            super(wood(Blocks.OAK_FENCE));
        }
    }

    private static final class Gate extends FenceGateBlock implements Burnable {
        Gate() {
            super(wood(Blocks.OAK_FENCE_GATE), BlightedSigns.TYPE);
        }
    }

    private static final class Foliage extends LeavesBlock implements Burnable {
        Foliage() {
            super(
                    Properties.copy(Blocks.OAK_LEAVES)
                            .mapColor(MapColor.COLOR_RED)
                            .isValidSpawn(
                                    (state, level, pos, type) ->
                                            type == EntityType.OCELOT || type == EntityType.PARROT)
                            .isSuffocating((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false)
                            .isRedstoneConductor((state, level, pos) -> false));
        }
    }

    private static final class Grass extends TallGrassBlock implements Burnable {
        Grass() {
            super(wood(Blocks.GRASS));
        }

        @Override
        public void performBonemeal(
                ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockState tall = TALL_GRASS.get().defaultBlockState();
            if (level.isEmptyBlock(pos.above())
                    && !level.isOutsideBuildHeight(pos.above())
                    && tall.canSurvive(level, pos)) {
                DoublePlantBlock.placeAt(level, tall, pos, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static final class TallGrass extends DoublePlantBlock implements Burnable {
        TallGrass() {
            super(wood(Blocks.TALL_GRASS));
        }
    }

    private static final class Mushroom extends MushroomBlock {
        private static final VoxelShape CAP = Block.box(4, 0, 4, 12, 8, 12);

        Mushroom() {
            super(Properties.copy(Blocks.RED_MUSHROOM), TreeFeatures.HUGE_RED_MUSHROOM);
        }

        @Override
        public VoxelShape getShape(
                BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return CAP;
        }

        // Preserve ordinary small mushroom spread without converting into a vanilla giant.
        @Override
        public boolean isValidBonemealTarget(
                LevelReader level, BlockPos pos, BlockState state, boolean client) {
            return false;
        }
    }
}
