package dev.purifiedundead.respiteupdate.kitchen;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;

/** A permanent heat source. Use the stove's own registered item even in optional packs. */
public final class BlightedStoveBlock extends HorizontalDirectionalBlock {
    public BlightedStoveBlock() {
        super(Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHER_BRICKS)
                .strength(3.5F, 6F).requiresCorrectToolForDrops().lightLevel(state -> 13));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder context) {
        return List.of(new ItemStack(this));
    }
}
