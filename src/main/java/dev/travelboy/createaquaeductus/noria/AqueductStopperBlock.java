package dev.travelboy.createaquaeductus.noria;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An invisible, intangible stopper in front of the open end of an aqueduct that a machine feeds: under a lifter's head
 * (where its chute runs out to the aqueduct below and in front) or in a noria's wheel (where the funnel pours into the
 * aqueduct beside it). A TFC aqueduct spills water out of every open end; without this, that end would pour into the
 * machine. The machine places it while it feeds the aqueduct and takes it away when it stops. It has no item and no
 * hitbox, and it removes itself if its machine is gone.
 */
public class AqueductStopperBlock extends Block implements LiquidBlockContainer {
	public AqueductStopperBlock(Properties props) {
		super(props);
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return Shapes.empty();
	}

	@Override
	public boolean canPlaceLiquid(Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
		return false;
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
		return false;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		level.scheduleTick(pos, this, 40);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos.above()) instanceof dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity
				|| level.getBlockEntity(pos.below(NoriaBlock.OUTLET_HEIGHT)) instanceof NoriaBlockEntity)
			level.scheduleTick(pos, this, 40);
		else
			level.removeBlock(pos, false);
	}
}
