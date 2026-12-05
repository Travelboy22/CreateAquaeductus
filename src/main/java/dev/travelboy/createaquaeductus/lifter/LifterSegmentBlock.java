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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of a lifter's body (trough, casing or frame). It has no logic: the head finds its segments and draws the
 * moving parts (screw blades, paddles, buckets) along them.
 * FACING is the direction the water travels (towards the head); UPPER is the chain pump's upper or lower half-step.
 * LINKED (chain pump only): this section leads up to a chain pump head, which draws the trough at its true slope. A
 * loose section shows a stepped piece of trough of its own instead. Sections check this every two seconds.
 * CHUTE: the side a lifter head's chute points in from (a screw pouring into the cistern this bucket chain stands in);
 * the bucket chain's frame leaves out its bottom beam on that side, so the chute meets it.
 */
public class LifterSegmentBlock extends HorizontalDirectionalBlock implements ProperWaterloggedBlock {
	public static final BooleanProperty UPPER = BooleanProperty.create("upper");
	public static final EnumProperty<ChuteSide> CHUTE = EnumProperty.create("chute", ChuteSide.class);
	public static final BooleanProperty LINKED = BooleanProperty.create("linked");

	public enum ChuteSide implements StringRepresentable {
		NONE, NORTH, EAST, SOUTH, WEST;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		static ChuteSide of(Direction d) {
			return switch (d) {
				case NORTH -> NORTH;
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NONE;
			};
		}
	}

	private static final VoxelShape CORE = Block.box(2, 2, 2, 14, 14, 14);
	private static final VoxelShape LOWER_HALF = Block.box(0, 0, 0, 16, 9, 16);
	private static final VoxelShape UPPER_HALF = Block.box(0, 7, 0, 16, 16, 16);
	private static final VoxelShape SHAFT = Block.box(1, 0, 1, 15, 16, 15);

	public final LifterKind kind;

	public LifterSegmentBlock(LifterKind kind, Properties props) {
		super(props);
		this.kind = kind;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UPPER, false).setValue(WATERLOGGED, false)
			.setValue(CHUTE, ChuteSide.NONE).setValue(LINKED, false));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, UPPER, WATERLOGGED, CHUTE, LINKED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		boolean upper = kind == LifterKind.CHAIN_PUMP && ctx.getClickLocation().y - ctx.getClickedPos().getY() > 0.5;
		BlockState s = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(UPPER, upper);
		return withWater(s.setValue(CHUTE, chuteSide(ctx.getLevel(), ctx.getClickedPos())), ctx);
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
		if (dir.getAxis().isHorizontal())
			state = state.setValue(CHUTE, chuteSide(level, pos));
		return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
	}

	@Override
	protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moving) {
		if (kind == LifterKind.CHAIN_PUMP)
			level.scheduleTick(pos, this, 2);
	}

	@Override
	protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
		if (kind != LifterKind.CHAIN_PUMP)
			return;
		boolean linked = leadsToHead(level, pos, state);
		if (linked != state.getValue(LINKED))
			level.setBlock(pos, state.setValue(LINKED, linked), 2);
		level.scheduleTick(pos, this, 40);
	}

	/**
	 * Chain pump: walks back up the body (the reverse of {@link LifterKind#next}) to see whether it reaches a chain pump
	 * head facing the same way. An upper-half section is reached from the block in front and one up (a lower half or the
	 * head); a lower-half section from the block in front (an upper half).
	 */
	public static boolean leadsToHead(BlockGetter level, BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		boolean upper = state.getValue(UPPER);
		BlockPos p = pos;
		for (int i = 0; i < 128; i++) {
			BlockPos prev = upper ? p.relative(facing).above() : p.relative(facing);
			BlockState s = level.getBlockState(prev);
			if (upper && s.getBlock() instanceof LifterHeadBlock h)
				return h.kind == LifterKind.CHAIN_PUMP && s.getValue(LifterHeadBlock.HORIZONTAL_FACING) == facing;
			if (!(s.getBlock() instanceof LifterSegmentBlock seg) || seg.kind != LifterKind.CHAIN_PUMP || s.getValue(FACING) != facing
					|| s.getValue(UPPER) == upper)
				return false;
			p = prev;
			upper = !upper;
		}
		return false;
	}

	/** The side from which a lifter head's chute points into this block, if any. */
	public static ChuteSide chuteSide(BlockGetter level, BlockPos pos) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockState n = level.getBlockState(pos.relative(d));
			if (n.getBlock() instanceof LifterHeadBlock && n.getValue(LifterHeadBlock.HORIZONTAL_FACING) == d.getOpposite())
				return ChuteSide.of(d);
		}
		return ChuteSide.NONE;
	}
}
