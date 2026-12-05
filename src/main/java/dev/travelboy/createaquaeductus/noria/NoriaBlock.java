package dev.travelboy.createaquaeductus.noria;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The hub of a noria: a 7-block water wheel with clay pots on its rim, turned by the river itself (no Create power).
 * Place the hub 3 blocks above moving water (a TFC river or flowing water) with the wheel's disc free. The pots empty
 * at the top, through a funnel, into an aqueduct or tank beside the wheel at hub height + 2, on either side along the axle.
 */
public class NoriaBlock extends BaseEntityBlock implements ProperWaterloggedBlock {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final int RADIUS = 3;
	/**
	 * How far above the hub the outlet is: the aqueduct or tank beside the wheel, one block below its top. The tubes pour
	 * into a funnel standing on it, at the height of the wheel's top.
	 */
	public static final int OUTLET_HEIGHT = RADIUS - 1;
	private static final VoxelShape X = Block.box(0, 5, 5, 16, 11, 11);
	private static final VoxelShape Z = Block.box(5, 5, 0, 11, 11, 16);

	public NoriaBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		// the wheel faces the player, like Create's water wheel: the axle points the way the player looks, so the whole
		// circle of the wheel is in front of them
		return withWater(defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis()), ctx);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(AXIS) == Direction.Axis.X ? X : Z;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new NoriaBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, AqBlockEntities.NORIA.get(),
			level.isClientSide ? NoriaBlockEntity::clientTick : NoriaBlockEntity::serverTick);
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
