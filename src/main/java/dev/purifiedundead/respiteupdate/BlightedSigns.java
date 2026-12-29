package dev.purifiedundead.respiteupdate;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Use the normal sign editor and renderers with block entity types scoped to our own blocks. */
public final class BlightedSigns {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, PurifiedUndead.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, PurifiedUndead.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PurifiedUndead.MOD_ID);
    public static final WoodType TYPE =
            new WoodType(PurifiedUndead.MOD_ID + ":blighted", BlockSetType.OAK);

    private static final Supplier<Block> SIGN =
            BLOCKS.register(
                    "blighted_sign",
                    () -> {
                        // The block registry runs synchronously, unlike parallel mod construction.
                        WoodType.register(TYPE);
                        return new Standing();
                    });
    private static final Supplier<Block> WALL = BLOCKS.register("blighted_wall_sign", Wall::new);
    private static final Supplier<Block> HANGING =
            BLOCKS.register("blighted_hanging_sign", Hanging::new);
    private static final Supplier<Block> WALL_HANGING =
            BLOCKS.register("blighted_wall_hanging_sign", WallHanging::new);

    private static final Supplier<Item> SIGN_ITEM =
            ITEMS.register(
                    "blighted_sign",
                    () -> new SignItem(new Item.Properties().stacksTo(16), SIGN.get(), WALL.get()));
    private static final Supplier<Item> HANGING_ITEM =
            ITEMS.register(
                    "blighted_hanging_sign",
                    () ->
                            new HangingSignItem(
                                    HANGING.get(),
                                    WALL_HANGING.get(),
                                    new Item.Properties().stacksTo(16)));

    public static final Supplier<BlockEntityType<SignBlockEntity>> SIGN_ENTITY =
            ENTITIES.register(
                    "blighted_sign",
                    () ->
                            BlockEntityType.Builder.of(
                                            BlightedSigns::createSign, SIGN.get(), WALL.get())
                                    .build(null));
    public static final Supplier<BlockEntityType<SignBlockEntity>> HANGING_ENTITY =
            ENTITIES.register(
                    "blighted_hanging_sign",
                    () ->
                            BlockEntityType.Builder.of(
                                            BlightedSigns::createHanging,
                                            HANGING.get(),
                                            WALL_HANGING.get())
                                    .build(null));

    private BlightedSigns() {}

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    static void creative(Consumer<ItemLike> output) {
        output.accept(SIGN_ITEM.get());
        output.accept(HANGING_ITEM.get());
    }

    private static Properties board(Block block) {
        return Properties.copy(block).mapColor(MapColor.COLOR_GRAY);
    }

    private static SignBlockEntity createSign(BlockPos pos, BlockState state) {
        return new SignBlockEntity(SIGN_ENTITY.get(), pos, state);
    }

    private static SignBlockEntity createHanging(BlockPos pos, BlockState state) {
        return new HangingSignBlockEntity(HANGING_ENTITY.get(), pos, state);
    }

    private static final class Standing extends StandingSignBlock {
        Standing() {
            super(board(Blocks.OAK_SIGN), TYPE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return createSign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, SIGN_ENTITY.get(), SignBlockEntity::tick);
        }
    }

    private static final class Wall extends WallSignBlock {
        Wall() {
            super(board(Blocks.OAK_WALL_SIGN).dropsLike(SIGN.get()), TYPE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return createSign(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, SIGN_ENTITY.get(), SignBlockEntity::tick);
        }
    }

    private static final class Hanging extends CeilingHangingSignBlock {
        Hanging() {
            super(board(Blocks.OAK_HANGING_SIGN), TYPE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return createHanging(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, HANGING_ENTITY.get(), SignBlockEntity::tick);
        }
    }

    private static final class WallHanging extends WallHangingSignBlock {
        WallHanging() {
            super(board(Blocks.OAK_WALL_HANGING_SIGN).dropsLike(HANGING.get()), TYPE);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return createHanging(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                Level level, BlockState state, BlockEntityType<T> type) {
            return createTickerHelper(type, HANGING_ENTITY.get(), SignBlockEntity::tick);
        }
    }
}
