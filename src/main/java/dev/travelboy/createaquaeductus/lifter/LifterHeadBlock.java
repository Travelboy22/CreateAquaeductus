package dev.travelboy.createaquaeductus.lifter;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The top of a lifter. FACING points the way the water comes out (into a channel, cistern or other tank). It takes
 * Create rotation: the screw through a shaft at its back, the chain pump and bucket chain through shafts at its sides.
 */
public class LifterHeadBlock extends HorizontalKineticBlock implements IBE<LifterHeadBlockEntity>, ProperWaterloggedBlock {
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(1, 4, 1, 15, 15, 15));

	public final LifterKind kind;

	public LifterHeadBlock(LifterKind kind, Properties props) {
		super(props);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(WATERLOGGED));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return withWater(defaultBlockState().setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection()), ctx);
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return kind.rotationAxis(state.getValue(HORIZONTAL_FACING));
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return kind.hasShaftTowards(state.getValue(HORIZONTAL_FACING), face);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPE;
	}

	@Override
	public Class<LifterHeadBlockEntity> getBlockEntityClass() {
		return LifterHeadBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends LifterHeadBlockEntity> getBlockEntityType() {
		return AqBlockEntities.LIFTER_HEAD.get();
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
