package dev.travelboy.createaquaeductus.data;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Which fluids the machines move, and the small world/fluid helpers they share. */
public final class AqFluids {
	private AqFluids() {}

	/** Fluids that lifters, norias and aqueducts carry. Default: vanilla water and TFC's waters (fresh, river, salt, spring). */
	public static final TagKey<Fluid> LIFTABLE = TagKey.create(Registries.FLUID, CreateAquaeductus.id("liftable"));

	/** Fluids a lifter or noria never takes from the world, even when they are in {@link #LIFTABLE}. Empty by default. */
	public static final TagKey<Fluid> NOT_FROM_WORLD = TagKey.create(Registries.FLUID, CreateAquaeductus.id("not_from_world"));

	/**
	 * The fluid a machine collects from this fluid state: the still (source) form, so TFC river water and flowing water give
	 * plain water, and flowing salt water gives salt water. {@link Fluids#EMPTY} when it is not liftable.
	 */
	public static Fluid collected(FluidState state) {
		if (state.isEmpty() || !state.is(LIFTABLE) || state.is(NOT_FROM_WORLD))
			return Fluids.EMPTY;
		Fluid fluid = state.getType();
		if (fluid instanceof FlowingFluid flowing)
			fluid = flowing.getSource();
		return fluid;
	}

	public static boolean isLiftable(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid().is(LIFTABLE);
	}

	/** A copy of the stack with another amount. */
	public static FluidStack withAmount(FluidStack stack, int amount) {
		FluidStack copy = stack.copy();
		copy.setAmount(amount);
		return copy;
	}

	/** True when the water at this spot is moving: flowing water, or TFC river water with a current. */
	public static boolean hasCurrent(Level level, BlockPos pos, FluidState state) {
		if (state.isEmpty())
			return false;
		if (!state.isSource())
			return true;
		return state.getFlow(level, pos).lengthSqr() > 1.0e-4;
	}

	@Nullable
	public static IFluidHandler handler(Level level, BlockPos pos, @Nullable Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null : be.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElse(null);
	}

	/**
	 * Puts one block of the fluid into the world at pos: as a source block in an empty or replaceable spot (or over a
	 * flowing fluid), or into a block that holds liquids (waterloggable blocks, TFC aqueducts).
	 * Returns false when the spot already holds that fluid's source or can't take it.
	 */
	public static boolean placeSource(Level level, BlockPos pos, Fluid fluid) {
		if (!(fluid instanceof FlowingFluid flowing))
			return false;
		FluidState source = flowing.getSource(false);
		BlockState there = level.getBlockState(pos);
		FluidState existing = there.getFluidState();
		if (existing.isSource() && existing.getType().isSame(fluid))
			return false;
		if (there.getBlock() instanceof LiquidBlockContainer container && !there.isAir()) {
			if (existing.isEmpty() && container.canPlaceLiquid(level, pos, there, fluid))
				return container.placeLiquid(level, pos, there, source);
			if (!there.canBeReplaced(fluid))
				return false;
		}
		if (there.isAir() || there.canBeReplaced(fluid) || (!existing.isEmpty() && !existing.isSource() && there.canBeReplaced())) {
			return level.setBlock(pos, source.createLegacyBlock(), 3);
		}
		return false;
	}
}
