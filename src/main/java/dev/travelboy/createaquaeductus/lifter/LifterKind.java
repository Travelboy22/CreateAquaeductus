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
	/** Archimedes screw: rises one block for every block back (45 degrees). */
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

	/**
	 * Every lifter takes its rotation from a shaft across the machine (at right angles to its facing), through either side
	 * of the head. The screw meets it with a pair of bevel gears, the two chain machines carry their wheel on it.
	 */
	public Direction.Axis rotationAxis(Direction facing) {
		return facing.getClockWise().getAxis();
	}

	public boolean hasShaftTowards(Direction facing, Direction face) {
		return face.getAxis() == rotationAxis(facing);
	}

	/**
	 * Where the head pours, from the head: the block in front and one down. The screw and the chain pump bring their water up
	 * to about the head's floor, and the bucket chain's buckets tip forward over a drum in the middle of the head; a TFC
	 * aqueduct carries its water in the top of its block, so it has to lie one block lower to catch it. Each head pours
	 * along a chute out of its front, down into that block.
	 */
	public BlockPos outlet(BlockPos head, Direction facing) {
		return head.relative(facing).below();
	}

	/**
	 * Chain pump: whether the head counts as an upper-half block when walking down. It doesn't: the first section is one back
	 * and one down, so the trough's line passes through the middle of the head, where the chain wheel turns on the shaft.
	 */
	public boolean headUpper() {
		return this != CHAIN_PUMP;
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
