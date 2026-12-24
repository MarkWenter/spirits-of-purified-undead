package dev.purifiedundead.church;

import dev.purifiedundead.content.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A single fixed item. No ticker, entity, inventory or client-side award. */
public final class VesselPedestal extends Block {
    public static final BooleanProperty OCCUPIED =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.OCCUPIED;
    private static final VoxelShape PLINTH = Block.box(0, 0, 0, 16, 11, 16);

    public VesselPedestal() {
        super(
                Properties.of()
                        .strength(1.5f, 6f)
                        .sound(SoundType.STONE)
                        .noOcclusion()
                        .pushReaction(PushReaction.BLOCK)
                        .lightLevel(s -> s.getValue(OCCUPIED) ? 12 : 0));
        registerDefaultState(defaultBlockState().setValue(OCCUPIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OCCUPIED);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return PLINTH;
    }

    @Override
    public InteractionResult use(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (!state.getValue(OCCUPIED) || player.isSpectator()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockState current = level.getBlockState(pos);
            if (!current.is(this)
                    || !current.getValue(OCCUPIED)
                    || !level.setBlock(pos, current.setValue(OCCUPIED, false), Block.UPDATE_ALL)) {
                return InteractionResult.PASS;
            }
            ItemStack vessel = new ItemStack(ModItems.WHITE_PRIESTESS_VESSEL.get());
            if (!player.addItem(vessel)) player.drop(vessel, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
