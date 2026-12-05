package dev.travelboy.createaquaeductus.lifter;

import java.util.Set;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlock;
import dev.travelboy.createaquaeductus.data.AqConfig;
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
 * Where a lifter's bottom end gets its water. The screw and the chain pump only ever take water from the world: a river, a
 * pond, a well, at least {@code min_water_blocks} water blocks around and below their bottom end (not used up unless the
 * pack turns that on). They never draw from a tank. A bucket chain can also stand with its bottom end in a cistern (its
 * buckets dip into the cistern's water) or in an aqueduct well (they scoop up the water of the aqueduct running into it),
 * so it can lift water a second stage higher.
 */
public final class Intake {
	private Intake() {}

	/** The result of looking around the bottom end; cached by the machine and refreshed every second. */
	public record Source(Fluid fluid, int worldBlocks, @Nullable BlockPos tankPos, @Nullable Direction tankSide, boolean aqueduct) {
		public static final Source NONE = new Source(Fluids.EMPTY, 0, null, null, false);

		public boolean isTank() {
			return tankPos != null;
		}

		/** Drawing from a cistern or an aqueduct: the second stage of a lift. */
		public boolean isStaged() {
			return tankPos != null || aqueduct;
		}
	}

	/**
	 * Looks for water for a lifter of {@code kind} whose bottom end is {@code bottom}: for a bucket chain, in the cistern or
	 * aqueduct well it stands in; otherwise among the fluid blocks in the 3x2x3 box around and below it. Positions in
	 * {@code structure} (the machine itself) are skipped.
	 */
	public static Source find(Level level, BlockPos bottom, Set<BlockPos> structure, int minWaterBlocks, LifterKind kind) {
		if (kind == LifterKind.BUCKET_CHAIN) {
			var state = level.getBlockState(bottom);
			if (state.getBlock() instanceof CisternBlock && AqConfig.bucketChainFromCisterns()) {
				IFluidHandler h = AqFluids.handler(level, bottom, Direction.UP);
				if (h != null)
					for (int t = 0; t < h.getTanks(); t++) {
						FluidStack in = h.getFluidInTank(t);
						if (AqFluids.isLiftable(in))
							return new Source(in.getFluid(), 0, bottom, Direction.UP, false);
					}
				return Source.NONE;
			}
			if (state.getBlock() instanceof AqueductWellBlock && AqConfig.bucketChainFromWells()) {
				Fluid f = AqueductWellBlock.feedingFluid(level, bottom, state);
				Fluid collected = f == null ? Fluids.EMPTY : AqFluids.collected(f.defaultFluidState());
				return collected == Fluids.EMPTY ? Source.NONE : new Source(collected, 0, null, null, true);
			}
		}
		Fluid found = Fluids.EMPTY;
		int count = 0;
		boolean sourceOnly = AqConfig.sourceBlocksOnly();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int dy = -1; dy <= 0; dy++)
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					m.setWithOffset(bottom, dx, dy, dz);
					if (structure.contains(m))
						continue;
					FluidState fs = level.getFluidState(m);
					Fluid f = AqFluids.collected(fs);
					if (f == Fluids.EMPTY || (sourceOnly && !fs.isSource()))
						continue;
					if (found == Fluids.EMPTY)
						found = f;
					if (f.isSame(found))
						count++;
				}
		if (count >= minWaterBlocks)
			return new Source(found, count, null, null, false);
		return Source.NONE;
	}

	/** Whether {@code state} can be a bucket chain's bottom end, below its shaft sections: a cistern or an aqueduct well. */
	public static boolean isSump(net.minecraft.world.level.block.state.BlockState state) {
		return state.getBlock() instanceof CisternBlock || state.getBlock() instanceof AqueductWellBlock;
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
