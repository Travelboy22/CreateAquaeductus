package dev.travelboy.createaquaeductus.lifter;

import java.util.function.Supplier;

import dev.travelboy.createaquaeductus.data.AqStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * The three Create-powered lifters. Each is a head block at the top (takes rotation, pours out of its front) and a line of
 * segment blocks running down behind and below it into the water.
 */
public enum LifterKind implements StringRepresentable {
	/** Archimedes screw: rises one block for every block back (45 degrees). Turned along its own axis. */
	ARCHIMEDES_SCREW("archimedes_screw", AqStats::screw),
	/** Chinese square-pallet chain pump ("dragon backbone"): a trough rising one block for every two back. */
	CHAIN_PUMP("chain_pump", AqStats::chainPump),
	/** Bucket chain (sakia / Roman bucket chain): straight down a shaft. */
	BUCKET_CHAIN("bucket_chain", AqStats::bucketChain);

	private final String name;
	private final Supplier<AqStats.Lifter> stats;

	LifterKind(String name, Supplier<AqStats.Lifter> stats) {
		this.name = name;
		this.stats = stats;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	public AqStats.Lifter stats() {
		return stats.get();
	}

	/** The screw turns about the line of the screw (the head's facing); the chain machines about the cross axis. */
	public Direction.Axis rotationAxis(Direction facing) {
		return this == ARCHIMEDES_SCREW ? facing.getAxis() : facing.getClockWise().getAxis();
	}

	public boolean hasShaftTowards(Direction facing, Direction face) {
		if (this == ARCHIMEDES_SCREW)
			return face == facing.getOpposite();
		return face.getAxis() == rotationAxis(facing);
	}

	/**
	 * The next segment position going down from a block of the structure.
	 *
	 * @param upper for the chain pump: whether the block we step from is a head or an upper-half segment
	 */
	public BlockPos next(BlockPos from, Direction facing, boolean upper) {
		Direction back = facing.getOpposite();
		return switch (this) {
			case ARCHIMEDES_SCREW -> from.relative(back).below();
			case BUCKET_CHAIN -> from.below();
			case CHAIN_PUMP -> upper ? from.relative(back) : from.relative(back).below();
		};
	}

	/** Chain pump: whether the segment reached from a block with the given half is an upper-half segment. */
	public boolean nextUpper(boolean fromUpper) {
		return this == CHAIN_PUMP && !fromUpper;
	}
}
