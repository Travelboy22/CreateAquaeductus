package dev.travelboy.createaquaeductus.lifter;

import com.mojang.serialization.MapCodec;

import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a lifter's body (trough, casing or frame). It has no logic: the head finds its segments and draws the
 * moving parts (screw blades, paddles, buckets) along them.
 * FACING is the direction the water travels (towards the head); UPPER is the chain pump's upper or lower half-step.
 */
public class LifterSegmentBlock extends HorizontalDirectionalBlock implements ProperWaterloggedBlock {
	public static final BooleanProperty UPPER = BooleanProperty.create("upper");

	private static final VoxelShape CORE = Block.box(2, 2, 2, 14, 14, 14);
	private static final VoxelShape LOWER_HALF = Block.box(0, 0, 0, 16, 9, 16);
	private static final VoxelShape UPPER_HALF = Block.box(0, 7, 0, 16, 16, 16);
	private static final VoxelShape SHAFT = Block.box(1, 0, 1, 15, 16, 15);

	public final LifterKind kind;

	public LifterSegmentBlock(LifterKind kind, Properties props) {
		super(props);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UPPER, false).setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, UPPER, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		boolean upper = kind == LifterKind.CHAIN_PUMP && ctx.getClickLocation().y - ctx.getClickedPos().getY() > 0.5;
		return withWater(defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(UPPER, upper), ctx);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return switch (kind) {
			case CHAIN_PUMP -> state.getValue(UPPER) ? UPPER_HALF : LOWER_HALF;
			case BUCKET_CHAIN -> SHAFT;
			default -> CORE;
		};
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	public static BlockState with(BlockState state, Direction facing, boolean upper) {
		return state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(UPPER, upper);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return fluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos,
			BlockPos neighbourPos) {
		updateWater(level, state, pos);
		return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
	}
}
