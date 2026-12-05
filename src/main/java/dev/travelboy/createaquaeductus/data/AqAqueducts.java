package dev.travelboy.createaquaeductus.data;

import dev.travelboy.createaquaeductus.book.WaterworksTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Feeding TerraFirmaCraft's aqueducts. A TFC aqueduct carries water along its whole line from a water source beside its
 * open end, and spills it out of the far end. A working lifter or noria takes the place of that source: it keeps the
 * aqueduct next to it full, pointing back at the machine, and empties it again when the machine stops, so the line drains.
 * <p>
 * Aqueducts are recognised by their block class name, so the mod has no code dependency on TFC.
 */
public final class AqAqueducts {
	private AqAqueducts() {}

	public static boolean isAqueduct(BlockState state) {
		for (Class<?> c = state.getBlock().getClass(); c != null && c != Block.class; c = c.getSuperclass())
			if (c.getSimpleName().equals("AqueductBlock"))
				return true;
		return false;
	}

	/**
	 * Keeps the aqueduct at {@code pos} full of {@code fluid}, fed from its side {@code towardsMachine}. Returns true when it
	 * takes the water: its end towards the machine is open (TFC opens the far side of the last block of a line) and it can
	 * hold the fluid, or it is already full of it from somewhere else. Always false when the pack turned
	 * {@code feedTfcAqueducts} off. {@code machinePos} and {@code machine} only name the feeder for the aqueductFed hook.
	 */
	public static boolean feed(Level level, BlockPos pos, Direction towardsMachine, Fluid fluid, BlockPos machinePos, String machine) {
		BlockState state = level.getBlockState(pos);
		if (!isAqueduct(state) || fluid == Fluids.EMPTY || !AqConfig.feedAqueducts())
			return false;
		BooleanProperty open = PipeBlock.PROPERTY_BY_DIRECTION.get(towardsMachine);
		Property<?> held = fluidProperty(state);
		if (held == null || !state.hasProperty(open) || !state.getValue(open))
			return false;
		String name = BuiltInRegistries.FLUID.getKey(fluid).getPath();
		String now = valueName(state, held);
		if (now.equals(name))
			return true;
		if (!now.equals("empty"))
			return false;
		BlockState full = withValue(state, held, name);
		if (full == null)
			return false;
		full = full.setValue(HorizontalDirectionalBlock.FACING, towardsMachine);
		level.setBlockAndUpdate(pos, full);
		WaterworksTrigger.fireNear(level, pos, "aqueduct_fed");
		if (level instanceof net.minecraft.server.level.ServerLevel server)
			dev.travelboy.createaquaeductus.api.AquaeductusEvents.aqueductFed(server, machinePos, machine, pos, fluid);
		// let the water spill out of the open far end, the way TFC does when an aqueduct fills
		Fluid type = full.getFluidState().getType();
		if (type != Fluids.EMPTY)
			level.scheduleTick(pos, type, type.getTickDelay(level));
		return true;
	}

	/** Empties the aqueduct at {@code pos} if this machine is what fills it; the rest of the line then drains on its own. */
	public static void stopFeeding(Level level, BlockPos pos, Direction towardsMachine) {
		BlockState state = level.getBlockState(pos);
		if (!isAqueduct(state) || state.getValue(HorizontalDirectionalBlock.FACING) != towardsMachine)
			return;
		Property<?> held = fluidProperty(state);
		if (held == null || valueName(state, held).equals("empty"))
			return;
		BlockState empty = withValue(state, held, "empty");
		if (empty != null)
			level.setBlockAndUpdate(pos, empty);
	}

	/**
	 * Puts (or, with {@code on} false, takes away) the invisible stopper at {@code pos} that keeps an aqueduct's open end from
	 * spilling into a machine's space: under a lifter's head, or at the top of a noria's wheel. Only replaces air or loose water.
	 */
	public static void stopper(Level level, BlockPos pos, boolean on) {
		BlockState there = level.getBlockState(pos);
		boolean is = there.is(dev.travelboy.createaquaeductus.registry.AqBlocks.AQUEDUCT_STOPPER.get());
		if (on && !is && (there.isAir() || there.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock))
			level.setBlockAndUpdate(pos, dev.travelboy.createaquaeductus.registry.AqBlocks.AQUEDUCT_STOPPER.get().defaultBlockState());
		else if (!on && is)
			level.removeBlock(pos, false);
	}

	/** For the Ponder scenes: the aqueduct state full of the named fluid ("water"), fed from {@code towardsMachine}. */
	public static BlockState filled(BlockState state, String fluidName, Direction towardsMachine) {
		Property<?> held = fluidProperty(state);
		BlockState full = held == null ? null : withValue(state, held, fluidName);
		return full == null ? state : full.setValue(HorizontalDirectionalBlock.FACING, towardsMachine);
	}

	private static Property<?> fluidProperty(BlockState state) {
		for (Property<?> p : state.getProperties())
			if (p.getName().equals("fluid"))
				return p;
		return null;
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> p) {
		return p.getName(state.getValue(p));
	}

	private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> p, String name) {
		for (T v : p.getPossibleValues())
			if (p.getName(v).equals(name))
				return state.setValue(p, v);
		return null;
	}
}
