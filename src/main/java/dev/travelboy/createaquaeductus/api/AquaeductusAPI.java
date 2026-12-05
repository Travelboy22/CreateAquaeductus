package dev.travelboy.createaquaeductus.api;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Read-only questions about the machines, for other mods and scripts (bound in KubeJS as {@code Aquaeductus}).
 * <pre>
 * Aquaeductus.status(level, pos)        // 'working', 'no_rotation', ... or null when no machine is there
 * Aquaeductus.isWorking(level, pos)
 * Aquaeductus.lift(level, pos)          // a lifter's height in blocks, 0 for anything else
 * Aquaeductus.stats('bucket_chain')     // the machine values in effect (config plus datapack overrides)
 * </pre>
 */
public final class AquaeductusAPI {
	private AquaeductusAPI() {}

	/** The status of the lifter head or noria hub at {@code pos}, lower case, or null when there is none. */
	@Nullable
	public static String status(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof LifterHeadBlockEntity lifter)
			return lifter.status().name().toLowerCase(java.util.Locale.ROOT);
		if (be instanceof NoriaBlockEntity noria)
			return noria.status().name().toLowerCase(java.util.Locale.ROOT);
		return null;
	}

	/** True when the machine at {@code pos} is lifting water (a noria counts while it turns). */
	public static boolean isWorking(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof LifterHeadBlockEntity lifter)
			return lifter.status() == LifterHeadBlockEntity.Status.WORKING;
		return be instanceof NoriaBlockEntity noria && noria.isTurning();
	}

	/** A lifter's height in blocks, or 0. */
	public static int lift(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof LifterHeadBlockEntity lifter ? lifter.lift() : 0;
	}

	/**
	 * The values in effect for {@code archimedes_screw}, {@code chain_pump}, {@code bucket_chain}, {@code noria} or
	 * {@code cistern}: a record whose fields read like the datapack fields ({@code maxLift}, {@code flowPerRpm}, ...).
	 */
	@Nullable
	public static Record stats(String machine) {
		return switch (machine) {
			case "archimedes_screw" -> AqStats.screw();
			case "chain_pump" -> AqStats.chainPump();
			case "bucket_chain" -> AqStats.bucketChain();
			case "noria" -> AqStats.noria();
			case "cistern" -> AqStats.cistern();
			default -> null;
		};
	}
}
