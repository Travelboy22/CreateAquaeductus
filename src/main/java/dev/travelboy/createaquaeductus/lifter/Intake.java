package dev.travelboy.createaquaeductus.lifter;

import java.util.Set;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.data.AqFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Where a lifter's bottom end gets its water: first from a tank next to it (cistern, channel, barrel: for stacked stages),
 * otherwise from water in the world around and below it. World water is not used up unless the pack turns that on.
 */
public final class Intake {
	private Intake() {}

	/** The result of looking around the bottom end; cached by the machine and refreshed every second. */
	public record Source(Fluid fluid, int worldBlocks, @Nullable BlockPos tankPos, @Nullable Direction tankSide) {
		public static final Source NONE = new Source(Fluids.EMPTY, 0, null, null);

		public boolean isTank() {
			return tankPos != null;
		}
	}

	/**
	 * Looks for water around {@code bottom}: tanks on its six sides first, then fluid blocks in the 3x2x3 box around and
	 * below it. Positions in {@code structure} (the machine itself) are skipped.
	 */
	public static Source find(Level level, BlockPos bottom, Set<BlockPos> structure, int minWaterBlocks) {
		for (Direction dir : Direction.values()) {
			BlockPos p = bottom.relative(dir);
			if (structure.contains(p))
				continue;
			if (level.getBlockEntity(p) instanceof dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity)
				continue;
			IFluidHandler h = AqFluids.handler(level, p, dir.getOpposite());
			if (h == null)
				continue;
			for (int t = 0; t < h.getTanks(); t++) {
				FluidStack in = h.getFluidInTank(t);
				if (AqFluids.isLiftable(in))
					return new Source(in.getFluid(), 0, p, dir.getOpposite());
			}
		}
		Fluid found = Fluids.EMPTY;
		int count = 0;
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int dy = -1; dy <= 0; dy++)
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					m.setWithOffset(bottom, dx, dy, dz);
					if (structure.contains(m))
						continue;
					FluidState fs = level.getFluidState(m);
					Fluid f = AqFluids.collected(fs);
					if (f == Fluids.EMPTY)
						continue;
					if (found == Fluids.EMPTY)
						found = f;
					if (f.isSame(found))
						count++;
				}
		if (count >= minWaterBlocks)
			return new Source(found, count, null, null);
		return Source.NONE;
	}

	/** Takes up to {@code amount} mB from the source. For world water nothing is removed (see {@link #removeOneSource}). */
	public static FluidStack take(Level level, Source source, int amount, boolean simulate) {
		if (source.fluid() == Fluids.EMPTY || amount <= 0)
			return FluidStack.EMPTY;
		if (source.isTank()) {
			IFluidHandler h = AqFluids.handler(level, source.tankPos(), source.tankSide());
			if (h == null)
				return FluidStack.EMPTY;
			FluidStack drained = h.drain(new FluidStack(source.fluid(), amount),
				simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
			return AqFluids.isLiftable(drained) ? drained : FluidStack.EMPTY;
		}
		return new FluidStack(source.fluid(), amount);
	}

	/** When a pack makes machines use up world water: removes one source block of the fluid near the bottom end. */
	public static void removeOneSource(Level level, BlockPos bottom, Set<BlockPos> structure, Fluid fluid) {
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int dy = -1; dy <= 0; dy++)
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					m.setWithOffset(bottom, dx, dy, dz);
					if (structure.contains(m))
						continue;
					FluidState fs = level.getFluidState(m);
					if (fs.isSource() && AqFluids.collected(fs).isSame(fluid) && level.getBlockState(m).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) {
						level.setBlock(m, Blocks.AIR.defaultBlockState(), 3);
						return;
					}
				}
	}
}
