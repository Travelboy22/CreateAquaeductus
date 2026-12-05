package dev.travelboy.createaquaeductus.aqueduct;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.travelboy.createaquaeductus.data.AqAqueducts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The bottom of a bucket chain where it dips into a TerraFirmaCraft aqueduct line: a deep stone channel piece that the
 * line runs into, end on, along its axis. The buckets turn round inside it and scoop up the line's water, so a bucket
 * chain can lift the water of one aqueduct up into a higher one. It fills while the aqueduct beside it is full and open
 * towards it; it takes no water of its own and lets none spill into it.
 */
public class AqueductWellBlock extends BaseEntityBlock implements LiquidBlockContainer {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Whether an aqueduct beside it is feeding it water (kept up to date as its neighbours change). */
	public static final BooleanProperty FED = BooleanProperty.create("fed");
	private static final VoxelShape X = Shapes.join(Shapes.block(), Block.box(0, 2, 2, 16, 16, 14), BooleanOp.ONLY_FIRST);
	private static final VoxelShape Z = Shapes.join(Shapes.block(), Block.box(2, 2, 0, 14, 16, 16), BooleanOp.ONLY_FIRST);

	public AqueductWellBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(FED, false));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, FED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		BlockState s = defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis());
		return s.setValue(FED, fed(ctx.getLevel(), ctx.getClickedPos(), s));
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos,
			BlockPos neighbourPos) {
		return state.setValue(FED, fed(level, pos, state));
	}

	/** True when an aqueduct at either open end holds water and is open towards this well. */
	public static boolean fed(BlockGetter level, BlockPos pos, BlockState state) {
		return feedingFluid(level, pos, state) != null;
	}

	/** The fluid of an aqueduct at either open end that is full and open towards this well, or null. */
	@Nullable
	public static Fluid feedingFluid(BlockGetter level, BlockPos pos, BlockState state) {
		Direction.Axis axis = state.getValue(AXIS);
		for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
			Direction d = Direction.fromAxisAndDirection(axis, ad);
			BlockState n = level.getBlockState(pos.relative(d));
			if (!AqAqueducts.isAqueduct(n))
				continue;
			BooleanProperty open = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(d.getOpposite());
			if (!n.hasProperty(open) || !n.getValue(open))
				continue;
			FluidState fs = n.getFluidState();
			if (!fs.isEmpty())
				return fs.getType();
		}
		return null;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return state.getValue(AXIS) == Direction.Axis.X ? X : Z;
	}

	// The aqueduct's open end pours towards this block; it must not fill it with a water block.
	@Override
	public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
		return false;
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
		return false;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new AqueductWellBlockEntity(pos, state);
	}
}
