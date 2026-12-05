package dev.travelboy.createaquaeductus.lifter;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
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
 * The top of a lifter. FACING points the way the water comes out: down a chute into the block in front and one down
 * (an aqueduct, cistern or other tank). It takes Create rotation through shafts at its sides.
 * <p>
 * SHORT_CHUTE: a bucket chain stands right in front (built down into the cistern this head pours into), so the chute
 * stops at the head's front face instead of reaching into the bucket chain's shaft, where its buckets run.
 */
public class LifterHeadBlock extends HorizontalKineticBlock implements IBE<LifterHeadBlockEntity>, ProperWaterloggedBlock {
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(1, 4, 1, 15, 15, 15));

	public static final BooleanProperty SHORT_CHUTE = BooleanProperty.create("short_chute");

	public final LifterKind kind;

	public LifterHeadBlock(LifterKind kind, Properties props) {
		super(props);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false).setValue(SHORT_CHUTE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(WATERLOGGED, SHORT_CHUTE));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState s = defaultBlockState().setValue(HORIZONTAL_FACING, ctx.getHorizontalDirection());
		return withWater(s.setValue(SHORT_CHUTE, bucketChainInFront(ctx.getLevel(), ctx.getClickedPos(), s)), ctx);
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
		if (dir == state.getValue(HORIZONTAL_FACING))
			state = state.setValue(SHORT_CHUTE, bucketChainInFront(level, pos, state));
		return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
	}

	/** Whether a bucket chain's head or shaft section stands in the block in front of this head. */
	public static boolean bucketChainInFront(BlockGetter level, BlockPos pos, BlockState state) {
		BlockState front = level.getBlockState(pos.relative(state.getValue(HORIZONTAL_FACING)));
		return (front.getBlock() instanceof LifterHeadBlock h && h.kind == LifterKind.BUCKET_CHAIN)
			|| (front.getBlock() instanceof LifterSegmentBlock s && s.kind == LifterKind.BUCKET_CHAIN);
	}
}
