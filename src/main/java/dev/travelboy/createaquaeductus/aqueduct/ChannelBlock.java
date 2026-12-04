package dev.travelboy.createaquaeductus.aqueduct;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlock;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A stone aqueduct channel (specus). The four side properties say which sides are open: towards another channel on the
 * same level, a channel one block lower (a small cascade), or a tank the water flows into. The outlet variant also pours
 * through a spout in its floor.
 */
public class ChannelBlock extends BaseEntityBlock {
	public static final BooleanProperty NORTH = PipeBlock.NORTH;
	public static final BooleanProperty EAST = PipeBlock.EAST;
	public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
	public static final BooleanProperty WEST = PipeBlock.WEST;
	public static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
		Direction.SOUTH, SOUTH, Direction.WEST, WEST);

	private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 4, 16);
	private static final Map<Direction, VoxelShape> WALLS = Map.of(
		Direction.NORTH, Block.box(0, 4, 0, 16, 14, 3),
		Direction.SOUTH, Block.box(0, 4, 13, 16, 14, 16),
		Direction.WEST, Block.box(0, 4, 0, 3, 14, 16),
		Direction.EAST, Block.box(13, 4, 0, 16, 14, 16));
	private static final VoxelShape[] SHAPES = new VoxelShape[16];
	static {
		for (int mask = 0; mask < 16; mask++) {
			VoxelShape s = FLOOR;
			for (Direction d : Direction.Plane.HORIZONTAL)
				if ((mask & (1 << d.get2DDataValue())) == 0)
					s = Shapes.or(s, WALLS.get(d));
			// corner posts always stay
			s = Shapes.or(s, Block.box(0, 4, 0, 3, 14, 3), Block.box(13, 4, 0, 16, 14, 3), Block.box(0, 4, 13, 3, 14, 16),
				Block.box(13, 4, 13, 16, 14, 16));
			SHAPES[mask] = s;
		}
	}

	public final boolean outlet;

	public ChannelBlock(boolean outlet, Properties props) {
		super(props);
		this.outlet = outlet;
		registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
			.setValue(WEST, false));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return withConnections(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState());
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos,
			BlockPos otherPos) {
		if (dir.getAxis().isHorizontal() && level instanceof Level l)
			return state.setValue(SIDES.get(dir), connects(l, pos, dir));
		return state;
	}

	public static BlockState withConnections(Level level, BlockPos pos, BlockState state) {
		for (Direction d : Direction.Plane.HORIZONTAL)
			state = state.setValue(SIDES.get(d), connects(level, pos, d));
		return state;
	}

	/** Whether the side towards {@code dir} is open. */
	public static boolean connects(Level level, BlockPos pos, Direction dir) {
		BlockPos n = pos.relative(dir);
		BlockState ns = level.getBlockState(n);
		if (ns.getBlock() instanceof ChannelBlock)
			return true;
		if (ns.getBlock() instanceof LifterHeadBlock)
			return ns.getValue(LifterHeadBlock.HORIZONTAL_FACING) == dir.getOpposite();
		if (level.getBlockState(n.below()).getBlock() instanceof ChannelBlock && ns.getCollisionShape(level, n).isEmpty())
			return true; // cascade down to the next channel
		return level.getBlockEntity(n) != null && AqFluids.handler(level, n, dir.getOpposite()) != null;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		int mask = 0;
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (state.getValue(SIDES.get(d)))
				mask |= 1 << d.get2DDataValue();
		return SHAPES[mask];
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ChannelBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, AqBlockEntities.CHANNEL.get(),
			level.isClientSide ? ChannelBlockEntity::clientTick : ChannelBlockEntity::serverTick);
	}
}
