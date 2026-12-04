package dev.travelboy.createaquaeductus.aqueduct;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Decorative aqueduct arch for bridges: a stone block with a round underside. SINGLE spans a one-block opening; LEFT and
 * RIGHT together span a two-block opening. Placing an arch next to a single arch along the same line pairs them up; a
 * Create wrench cycles the shape.
 */
public class ArchBlock extends Block implements IWrenchable, ProperWaterloggedBlock {
	public enum Shape implements StringRepresentable {
		SINGLE, LEFT, RIGHT;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);

	/** Height (in pixels) of the underside in each 2-pixel column, along the arch's axis. Shared with the model generator. */
	public static int underside(Shape shape, int column) {
		double u = column * 2 + 1;
		return switch (shape) {
			case SINGLE -> (int) Math.round(Math.sqrt(Math.max(0, 64 - (u - 8) * (u - 8))));
			case LEFT -> (int) Math.round(Math.min(12, Math.sqrt(Math.max(0, 256 - (16 - u) * (16 - u)))));
			case RIGHT -> (int) Math.round(Math.min(12, Math.sqrt(Math.max(0, 256 - u * u))));
		};
	}

	private static final VoxelShape[][] SHAPES = new VoxelShape[3][2];
	static {
		for (Shape s : Shape.values()) {
			VoxelShape x = Shapes.empty(), z = Shapes.empty();
			for (int c = 0; c < 8; c++) {
				int h = underside(s, c);
				x = Shapes.or(x, Block.box(c * 2, h, 0, c * 2 + 2, 16, 16));
				z = Shapes.or(z, Block.box(0, h, c * 2, 16, 16, c * 2 + 2));
			}
			SHAPES[s.ordinal()][0] = x.optimize();
			SHAPES[s.ordinal()][1] = z.optimize();
		}
	}

	public ArchBlock(Properties props) {
		super(props);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(SHAPE, Shape.SINGLE).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, SHAPE, WATERLOGGED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction.Axis axis = ctx.getHorizontalDirection().getClockWise().getAxis();
		Level level = ctx.getLevel();
		BlockPos pos = ctx.getClickedPos();
		// pair up with a single arch beside us on the same line
		for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
			Direction d = Direction.fromAxisAndDirection(axis, ad);
			BlockState n = level.getBlockState(pos.relative(d));
			if (n.getBlock() == this && n.getValue(AXIS) == axis && n.getValue(SHAPE) == Shape.SINGLE) {
				boolean neighbourIsLeft = ad == Direction.AxisDirection.NEGATIVE;
				if (!level.isClientSide)
					level.setBlock(pos.relative(d), n.setValue(SHAPE, neighbourIsLeft ? Shape.LEFT : Shape.RIGHT), 3);
				return withWater(defaultBlockState().setValue(AXIS, axis).setValue(SHAPE, neighbourIsLeft ? Shape.RIGHT : Shape.LEFT), ctx);
			}
		}
		return withWater(defaultBlockState().setValue(AXIS, axis), ctx);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext ctx) {
		Shape next = Shape.values()[(state.getValue(SHAPE).ordinal() + 1) % 3];
		if (!ctx.getLevel().isClientSide)
			ctx.getLevel().setBlock(ctx.getClickedPos(), state.setValue(SHAPE, next), 3);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return SHAPES[state.getValue(SHAPE).ordinal()][state.getValue(AXIS) == Direction.Axis.X ? 0 : 1];
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
			Direction.Axis axis = state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
			return state.setValue(AXIS, axis);
		}
		return state;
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
