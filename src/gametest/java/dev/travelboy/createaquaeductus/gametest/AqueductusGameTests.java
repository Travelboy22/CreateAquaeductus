package dev.travelboy.createaquaeductus.gametest;

import com.simibubi.create.AllBlocks;

import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import dev.travelboy.createaquaeductus.data.AqAqueducts;
import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlock;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.lifter.LifterKind;
import dev.travelboy.createaquaeductus.lifter.LifterSegmentBlock;
import dev.travelboy.createaquaeductus.noria.NoriaBlock;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import dev.travelboy.createaquaeductus.registry.AqBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Dev-only tests: water must really end up higher than it started, carried only by the machines (no buckets).
 * Every test clears its own area first, because the GameTest world is kept between runs.
 */
@GameTestHolder("createaquaeductus")
@PrefixGameTestTemplate(false)
public class AqueductusGameTests {

	// ------------------------------------------------------------------ helpers

	static void clear(GameTestHelper h) {
		for (int x = 0; x < 24; x++)
			for (int y = 0; y < 24; y++)
				for (int z = 0; z < 24; z++)
					h.setBlock(new BlockPos(x, y, z), y == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
	}

	/** A walled pool of water source blocks at y=1, x/z from (x0,z0) to (x1,z1) inclusive. */
	static void pool(GameTestHelper h, int x0, int z0, int x1, int z1) {
		for (int x = x0 - 1; x <= x1 + 1; x++)
			for (int z = z0 - 1; z <= z1 + 1; z++) {
				boolean wall = x < x0 || x > x1 || z < z0 || z > z1;
				h.setBlock(new BlockPos(x, 1, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState());
			}
	}

	/** Places a head facing {@code facing} at {@code head} and {@code n} segments down its body. Returns the bottom segment. */
	static BlockPos lifter(GameTestHelper h, LifterKind kind, BlockPos head, Direction facing, int n) {
		Block headBlock = switch (kind) {
			case ARCHIMEDES_SCREW -> AqBlocks.ARCHIMEDES_SCREW.get();
			case CHAIN_PUMP -> AqBlocks.CHAIN_PUMP.get();
			case BUCKET_CHAIN -> AqBlocks.BUCKET_CHAIN.get();
		};
		Block seg = switch (kind) {
			case ARCHIMEDES_SCREW -> AqBlocks.ARCHIMEDES_SCREW_SEGMENT.get();
			case CHAIN_PUMP -> AqBlocks.CHAIN_PUMP_SEGMENT.get();
			case BUCKET_CHAIN -> AqBlocks.BUCKET_CHAIN_SEGMENT.get();
		};
		h.setBlock(head, headBlock.defaultBlockState().setValue(LifterHeadBlock.HORIZONTAL_FACING, facing));
		BlockPos pos = head;
		boolean upper = kind.headUpper();
		for (int i = 0; i < n; i++) {
			pos = kind.next(pos, facing, upper);
			upper = kind.nextUpper(upper);
			h.setBlock(pos, LifterSegmentBlock.with(seg.defaultBlockState(), facing, upper));
		}
		return pos;
	}

	/** A creative motor at {@code pos} driving towards {@code towards}. */
	static void motor(GameTestHelper h, BlockPos pos, Direction towards) {
		h.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, towards));
	}

	/** A TerraFirmaCraft aqueduct (granite), or null when TFC is not loaded. */
	static Block tfcAqueduct() {
		Block b = BuiltInRegistries.BLOCK.get(new ResourceLocation("tfc", "rock/aqueduct/granite"));
		return b == Blocks.AIR ? null : b;
	}

	/** Lays a line of aqueducts, then lets each one work out its open sides from its neighbours, as placing by hand does. */
	static void aqueducts(GameTestHelper h, Block aqueduct, BlockPos... line) {
		for (BlockPos p : line)
			h.setBlock(p, aqueduct.defaultBlockState());
		for (BlockPos p : line) {
			BlockPos abs = h.absolutePos(p);
			var level = h.getLevel();
			level.setBlock(abs, Block.updateFromNeighbourShapes(level.getBlockState(abs), level, abs), 3);
		}
	}

	static boolean aqueductFull(GameTestHelper h, BlockPos p) {
		return h.getLevel().getFluidState(h.absolutePos(p)).is(Fluids.WATER);
	}

	static int water(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof CisternBlockEntity c)
			return c.tank().getFluidAmount();
		return 0;
	}

	static LifterHeadBlockEntity head(GameTestHelper h, BlockPos pos) {
		return (LifterHeadBlockEntity) h.getBlockEntity(pos);
	}

	// ------------------------------------------------------------------ lifters

	/** River water lifted five blocks into a cistern; the stress impact grows with the lift. */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void screwLiftsIntoACistern(GameTestHelper h) {
		clear(h);
		pool(h, 3, 10, 7, 14);
		BlockPos head = new BlockPos(5, 7, 5);
		BlockPos bottom = lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 5);
		h.assertTrue(bottom.equals(new BlockPos(5, 2, 10)), "screw body ends at " + bottom);
		// the shaft comes in from the side of the head now
		motor(h, new BlockPos(6, 7, 5), Direction.WEST);
		// every head pours down its chute into the block in front and one down
		BlockPos cistern = new BlockPos(5, 6, 4);
		h.setBlock(cistern, AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.lift() == 5, "lift should be 5, is " + be.lift());
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.WORKING, "screw status " + be.status());
			h.assertTrue(Math.abs(be.calculateStressApplied() - 5 * AqStats.screw().stressPerBlock()) < 1e-4,
				"stress impact should grow with the lift: " + be.calculateStressApplied());
			h.assertTrue(water(h, cistern) >= 2000, "cistern holds " + water(h, cistern));
		});
	}

	/**
	 * The goal from the brief, TerraFirmaCraft's way: a running screw keeps a TFC aqueduct line full, the line pours out of its
	 * far end, and when the screw stops the line drains.
	 */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void screwFeedsATfcAqueduct(GameTestHelper h) {
		Block aqueduct = tfcAqueduct();
		if (aqueduct == null) {
			h.succeed(); // TerraFirmaCraft not loaded
			return;
		}
		clear(h);
		pool(h, 3, 10, 7, 14);
		BlockPos head = new BlockPos(5, 7, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 5);
		BlockPos motor = new BlockPos(6, 7, 5);
		motor(h, motor, Direction.WEST);
		BlockPos a = new BlockPos(5, 6, 4), b = new BlockPos(5, 6, 3), c = new BlockPos(5, 6, 2);
		aqueducts(h, aqueduct, a, b, c);
		h.runAtTickTime(200, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.WORKING, "screw status " + head(h, head).status());
			h.assertTrue(aqueductFull(h, a) && aqueductFull(h, b) && aqueductFull(h, c), "the aqueduct line is not full");
			boolean spilt = false;
			for (int y = 1; y <= 6; y++)
				spilt |= !h.getLevel().getFluidState(h.absolutePos(new BlockPos(5, y, 1))).isEmpty();
			// the aqueduct's end under the head is stopped, so nothing spills back there
			h.assertTrue(h.getLevel().getFluidState(h.absolutePos(new BlockPos(5, 6, 5))).isEmpty(), "water spilt under the head");
			h.assertTrue(spilt, "no water poured out of the end of the aqueduct");
			h.setBlock(motor, Blocks.AIR);
		});
		h.runAtTickTime(450, () -> {
			h.assertTrue(!aqueductFull(h, a) && !aqueductFull(h, c), "the aqueduct did not drain when the screw stopped");
			h.succeed();
		});
	}

	/** The chain pump lifts with its paddles climbing; turned the other way it says so and lifts nothing. */
	@GameTest(template = "empty24", timeoutTicks = 500)
	public static void chainPumpLiftsOnlyOneWay(GameTestHelper h) {
		clear(h);
		pool(h, 3, 12, 7, 16);
		BlockPos head = new BlockPos(5, 4, 5);
		// 6 sections, 1 down for every 2 back, the first one back and one down: 3 blocks of lift, bottom at the pool's edge
		BlockPos bottom = lifter(h, LifterKind.CHAIN_PUMP, head, Direction.NORTH, 6);
		h.assertTrue(bottom.equals(new BlockPos(5, 1, 11)), "chain pump body ends at " + bottom);
		BlockPos east = new BlockPos(6, 4, 5), west = new BlockPos(4, 4, 5);
		motor(h, east, Direction.WEST);
		BlockPos cistern = new BlockPos(5, 3, 4);
		h.setBlock(cistern, AqBlocks.CISTERN.get());
		boolean[] firstWay = new boolean[1];
		h.runAtTickTime(60, () -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.lift() == 3, "lift should be 3, is " + be.lift());
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.WORKING || be.status() == LifterHeadBlockEntity.Status.BACKWARDS,
				"status " + be.status());
			firstWay[0] = be.status() == LifterHeadBlockEntity.Status.WORKING;
			h.assertTrue(firstWay[0] == water(h, cistern) > 0, "water moved " + water(h, cistern) + " while " + be.status());
			// a motor on the other side, facing the other way, turns the shaft the other way
			h.setBlock(east, Blocks.AIR);
			motor(h, west, Direction.EAST);
		});
		h.runAtTickTime(160, () -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.status() == (firstWay[0] ? LifterHeadBlockEntity.Status.BACKWARDS : LifterHeadBlockEntity.Status.WORKING),
				"reversing the shaft should swap working and backwards, status " + be.status());
		});
		h.runAtTickTime(400, () -> {
			h.assertTrue(water(h, cistern) >= 1000, "cistern holds " + water(h, cistern));
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 400)
	public static void bucketChainLiftsSixteen(GameTestHelper h) {
		clear(h);
		pool(h, 4, 4, 6, 6);
		BlockPos head = new BlockPos(5, 18, 5);
		lifter(h, LifterKind.BUCKET_CHAIN, head, Direction.NORTH, 16);
		motor(h, new BlockPos(6, 18, 5), Direction.WEST);
		h.setBlock(new BlockPos(5, 17, 4), AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.WORKING, "bucket chain status " + be.status());
			h.assertTrue(be.lift() == 16, "lift should be 16, is " + be.lift());
			h.assertTrue(water(h, new BlockPos(5, 17, 4)) >= 500, "cistern 16 blocks up holds " + water(h, new BlockPos(5, 17, 4)));
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void tooTallLifterDoesNothing(GameTestHelper h) {
		clear(h);
		pool(h, 4, 4, 6, 6);
		BlockPos head = new BlockPos(5, 9, 5);
		// 7 sections from (6,8,5) down to (12,2,5): one more than a screw may lift
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.WEST, 7);
		motor(h, new BlockPos(5, 9, 6), Direction.NORTH);
		h.setBlock(new BlockPos(4, 8, 5), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.TOO_TALL, "a 7-block screw must be too tall, status " + be.status());
			h.assertTrue(water(h, new BlockPos(4, 8, 5)) == 0, "a too-tall screw moved water");
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void dryIntakeLiftsNothing(GameTestHelper h) {
		clear(h);
		BlockPos head = new BlockPos(5, 6, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 4);
		motor(h, new BlockPos(6, 6, 5), Direction.WEST);
		h.setBlock(new BlockPos(5, 5, 4), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.NO_WATER, "status " + head(h, head).status());
			h.assertTrue(water(h, new BlockPos(5, 5, 4)) == 0, "water appeared from nowhere");
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void noRotationNoWater(GameTestHelper h) {
		clear(h);
		pool(h, 3, 8, 7, 12);
		BlockPos head = new BlockPos(5, 5, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 3);
		h.setBlock(new BlockPos(5, 4, 4), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.NO_ROTATION, "status " + head(h, head).status());
			h.assertTrue(water(h, new BlockPos(5, 4, 4)) == 0, "an unpowered screw moved water");
			h.succeed();
		});
	}

	/**
	 * Two stages: a screw pours into a cistern, and a bucket chain built down into that cistern (the cistern is its bottom
	 * section) lifts the water higher.
	 */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void twoStagesThroughACistern(GameTestHelper h) {
		clear(h);
		pool(h, 3, 15, 7, 19);
		// stage 1: head (5,5,11), body down to (5,2,14), pours down its chute into a cistern at (5,4,10)
		BlockPos head1 = new BlockPos(5, 5, 11);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head1, Direction.NORTH, 3);
		motor(h, new BlockPos(6, 5, 11), Direction.WEST);
		BlockPos cistern = new BlockPos(5, 4, 10);
		h.setBlock(cistern, AqBlocks.CISTERN.get());
		// stage 2: a bucket chain from (5,10,10) down to the cistern
		BlockPos head2 = new BlockPos(5, 10, 10);
		lifter(h, LifterKind.BUCKET_CHAIN, head2, Direction.NORTH, 5);
		motor(h, new BlockPos(6, 10, 10), Direction.WEST);
		BlockPos top = new BlockPos(5, 9, 9);
		h.setBlock(top, AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head2);
			h.assertTrue(be.lift() == 6, "the bucket chain should reach down into the cistern, lift " + be.lift());
			h.assertTrue(water(h, top) >= 1000, "top cistern holds " + water(h, top));
		});
	}

	/** A screw whose slant passes through a solid block won't turn until the block is gone. */
	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void screwObstructedBySolidBlock(GameTestHelper h) {
		clear(h);
		pool(h, 3, 10, 7, 14);
		BlockPos head = new BlockPos(5, 7, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 5);
		motor(h, new BlockPos(6, 7, 5), Direction.WEST);
		h.setBlock(new BlockPos(5, 6, 4), AqBlocks.CISTERN.get());
		// the corner under the third section, which the tube passes through on its way to the fourth
		BlockPos corner = new BlockPos(5, 3, 8);
		h.setBlock(corner, Blocks.STONE);
		h.runAtTickTime(60, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.OBSTRUCTED, "status " + head(h, head).status());
			h.assertTrue(water(h, new BlockPos(5, 6, 4)) == 0, "an obstructed screw moved water");
			h.setBlock(corner, Blocks.AIR);
		});
		h.runAtTickTime(160, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.WORKING, "status after clearing " + head(h, head).status());
			h.succeed();
		});
	}

	/** A chain pump with solid ground under one of its low sections (where the trough dips) won't run. */
	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void chainPumpObstructedByGround(GameTestHelper h) {
		clear(h);
		pool(h, 3, 12, 7, 16);
		BlockPos head = new BlockPos(5, 4, 5);
		lifter(h, LifterKind.CHAIN_PUMP, head, Direction.NORTH, 6);
		motor(h, new BlockPos(6, 4, 5), Direction.WEST);
		// (5,2,9) is a low section; the block under it is in the trough's way
		h.setBlock(new BlockPos(5, 1, 9), Blocks.DIRT);
		h.runAtTickTime(60, () -> {
			var st = head(h, head).status();
			h.assertTrue(st == LifterHeadBlockEntity.Status.OBSTRUCTED, "status " + st);
			h.succeed();
		});
	}

	/** Screws and chain pumps never draw from a tank, even a full one right beside their bottom end. */
	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void screwIgnoresTanks(GameTestHelper h) {
		clear(h);
		BlockPos head = new BlockPos(5, 5, 5);
		BlockPos bottom = lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 3);
		motor(h, new BlockPos(6, 5, 5), Direction.WEST);
		BlockPos side = bottom.east();
		h.setBlock(side, AqBlocks.CISTERN.get());
		((CisternBlockEntity) h.getBlockEntity(side)).tank().fill(new FluidStack(Fluids.WATER, 8000), IFluidHandler.FluidAction.EXECUTE);
		h.runAtTickTime(100, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.NO_WATER, "status " + head(h, head).status());
			h.assertTrue(water(h, side) == 8000, "the screw drew from the cistern");
			h.succeed();
		});
	}

	/** With TerraFirmaCraft: a screw fills an aqueduct line, the line runs into a well, and a bucket chain in the well lifts it on. */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void bucketChainLiftsFromAnAqueductWell(GameTestHelper h) {
		Block aqueduct = tfcAqueduct();
		if (aqueduct == null) {
			h.succeed();
			return;
		}
		clear(h);
		pool(h, 3, 10, 7, 14);
		BlockPos screw = new BlockPos(5, 7, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, screw, Direction.NORTH, 5);
		motor(h, new BlockPos(6, 7, 5), Direction.WEST);
		// the line from in front of the screw, one down, north to a well
		aqueducts(h, aqueduct, new BlockPos(5, 6, 4), new BlockPos(5, 6, 3));
		BlockPos well = new BlockPos(5, 6, 2);
		h.setBlock(well, AqBlocks.AQUEDUCT_WELL.get().defaultBlockState().setValue(
			dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.AXIS, Direction.Axis.Z));
		aqueducts(h, aqueduct, new BlockPos(5, 6, 4), new BlockPos(5, 6, 3));
		// a bucket chain facing west from (5,10,2) down into the well, pouring into a cistern at (4,9,2)
		BlockPos head = new BlockPos(5, 10, 2);
		lifter(h, LifterKind.BUCKET_CHAIN, head, Direction.WEST, 3);
		motor(h, new BlockPos(5, 10, 3), Direction.NORTH);
		BlockPos top = new BlockPos(4, 9, 2);
		h.setBlock(top, AqBlocks.CISTERN.get());
		h.runAtTickTime(80, () -> {
			// whichever way that motor turns it, make it the lifting way
			if (head(h, head).status() == LifterHeadBlockEntity.Status.BACKWARDS) {
				h.setBlock(new BlockPos(5, 10, 3), Blocks.AIR);
				motor(h, new BlockPos(5, 10, 1), Direction.SOUTH);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(h.getBlockState(well).getValue(dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.FED), "the well is not fed");
			h.assertTrue(head(h, head).lift() == 4, "lift " + head(h, head).lift());
			h.assertTrue(water(h, top) >= 500, "cistern above holds " + water(h, top));
		});
	}

	// ------------------------------------------------------------------ noria

	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void noriaLiftsFromFlowingWater(GameTestHelper h) {
		clear(h);
		// a 1-wide stream along z at y=1: source at z=1, flowing water from z=2 to z=8
		for (int z = 0; z <= 10; z++) {
			h.setBlock(new BlockPos(5, 1, z), Blocks.STONE);
			h.setBlock(new BlockPos(7, 1, z), Blocks.STONE);
		}
		h.setBlock(new BlockPos(6, 1, 0), Blocks.STONE);
		h.setBlock(new BlockPos(6, 1, 1), Blocks.WATER);
		BlockPos hub = new BlockPos(6, 4, 5);
		h.setBlock(hub, AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		BlockPos out = new BlockPos(7, 6, 5);
		h.setBlock(out, AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.TURNING, "noria status " + be.status());
			h.assertTrue(water(h, out) >= 200, "cistern at the top holds " + water(h, out));
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void noriaNeedsACurrent(GameTestHelper h) {
		clear(h);
		pool(h, 3, 3, 9, 9); // still water only
		BlockPos hub = new BlockPos(6, 4, 6);
		h.setBlock(hub, AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		h.setBlock(new BlockPos(7, 6, 6), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.NO_CURRENT, "noria in still water: " + be.status());
			h.assertTrue(water(h, new BlockPos(7, 6, 6)) == 0, "noria lifted still water");
			h.succeed();
		});
	}

	/** A stream running one way, then the other: the wheel turns so that its bottom goes downstream. */
	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void noriaTurnsWithTheStream(GameTestHelper h) {
		clear(h);
		int[] signs = new int[2];
		for (int run = 0; run < 2; run++) {
			int x = run == 0 ? 4 : 14;
			for (int z = 0; z <= 10; z++) {
				h.setBlock(new BlockPos(x - 1, 1, z), Blocks.STONE);
				h.setBlock(new BlockPos(x + 1, 1, z), Blocks.STONE);
			}
			// source at the north end of the first stream, at the south end of the second; the ends are closed, or water
			// runs off towards any drop just past the arena's edge instead of along the stream
			h.setBlock(new BlockPos(x, 1, 0), Blocks.STONE);
			h.setBlock(new BlockPos(x, 1, 10), Blocks.STONE);
			h.setBlock(new BlockPos(x, 1, run == 0 ? 1 : 9), Blocks.WATER);
			h.setBlock(new BlockPos(x, 4, 5), AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
			h.setBlock(new BlockPos(x + 1, 6, 5), AqBlocks.CISTERN.get());
		}
		h.runAtTickTime(150, () -> {
			for (int run = 0; run < 2; run++) {
				NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(new BlockPos(run == 0 ? 4 : 14, 4, 5));
				h.assertTrue(be.status() == NoriaBlockEntity.Status.TURNING, "noria " + run + " status " + be.status());
				signs[run] = be.wheelSign();
			}
			h.assertTrue(signs[0] == -signs[1], "streams running opposite ways should turn the wheels opposite ways: " + signs[0] + " " + signs[1]);
			h.succeed();
		});
	}

	/** With TerraFirmaCraft: a noria keeps an aqueduct beside the top of its wheel full. */
	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void noriaFeedsATfcAqueduct(GameTestHelper h) {
		Block aqueduct = tfcAqueduct();
		if (aqueduct == null) {
			h.succeed();
			return;
		}
		clear(h);
		for (int z = 0; z <= 10; z++) {
			h.setBlock(new BlockPos(5, 1, z), Blocks.STONE);
			h.setBlock(new BlockPos(7, 1, z), Blocks.STONE);
		}
		h.setBlock(new BlockPos(6, 1, 0), Blocks.STONE);
		h.setBlock(new BlockPos(6, 1, 1), Blocks.WATER);
		h.setBlock(new BlockPos(6, 4, 5), AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		aqueducts(h, aqueduct, new BlockPos(7, 6, 5), new BlockPos(8, 6, 5), new BlockPos(9, 6, 5));
		h.succeedWhen(() -> {
			NoriaBlockEntity nb = (NoriaBlockEntity) h.getBlockEntity(new BlockPos(6, 4, 5));
			h.assertTrue(aqueductFull(h, new BlockPos(7, 6, 5)) && aqueductFull(h, new BlockPos(9, 6, 5)), "aqueduct beside the wheel is not full: "
				+ h.getBlockState(new BlockPos(7, 6, 5)) + " / " + h.getBlockState(new BlockPos(9, 6, 5)) + ", noria " + nb.status());
			h.assertTrue(h.getLevel().getFluidState(h.absolutePos(new BlockPos(6, 6, 5))).isEmpty(), "the aqueduct spilt into the wheel");
			h.assertTrue(((NoriaBlockEntity) h.getBlockEntity(new BlockPos(6, 4, 5))).outletSide() == 1, "the pots should pour east");
		});
	}

	/** A TFC block state by id, with named property values (e.g. "flow" -> "s"); null without TerraFirmaCraft. */
	static BlockState tfcState(String id, String... props) {
		Block b = BuiltInRegistries.BLOCK.get(new ResourceLocation("tfc", id));
		if (b == Blocks.AIR)
			return null;
		BlockState s = b.defaultBlockState();
		for (int i = 0; i + 1 < props.length; i += 2)
			s = withNamed(s, props[i], props[i + 1]);
		return s;
	}

	static <T extends Comparable<T>> BlockState withNamed(BlockState s, String prop, String value) {
		for (var p : s.getProperties())
			if (p.getName().equals(prop))
				return setNamed(s, p, value);
		throw new IllegalArgumentException("no property " + prop + " on " + s);
	}

	static <T extends Comparable<T>> BlockState setNamed(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p, String value) {
		return s.setValue(p, p.getValue(value).orElseThrow());
	}

	/** With TerraFirmaCraft: a noria in a TFC river (river water with a current) turns and lifts plain fresh water. */
	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void noriaTurnsInATfcRiver(GameTestHelper h) {
		BlockState river = tfcState("fluid/river_water", "flow", "s");
		if (river == null) {
			h.succeed();
			return;
		}
		clear(h);
		for (int z = 0; z <= 10; z++) {
			h.setBlock(new BlockPos(5, 1, z), Blocks.STONE);
			h.setBlock(new BlockPos(7, 1, z), Blocks.STONE);
			h.setBlock(new BlockPos(6, 1, z), river);
		}
		BlockPos hub = new BlockPos(6, 4, 5);
		h.setBlock(hub, AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		BlockPos out = new BlockPos(7, 6, 5);
		h.setBlock(out, AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.TURNING, "noria in a TFC river: " + be.status());
			h.assertTrue(water(h, out) >= 200, "cistern holds " + water(h, out));
			var held = ((CisternBlockEntity) h.getBlockEntity(out)).tank().getFluid().getFluid();
			h.assertTrue(held == Fluids.WATER, "river water should arrive as fresh water, got " + held);
		});
	}

	/** With TerraFirmaCraft: still salt water (the sea) has no current, so it doesn't turn a noria. */
	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void noriaIgnoresStillSaltWater(GameTestHelper h) {
		BlockState salt = tfcState("fluid/salt_water");
		if (salt == null) {
			h.succeed();
			return;
		}
		clear(h);
		for (int x = 3; x <= 9; x++)
			for (int z = 3; z <= 9; z++)
				h.setBlock(new BlockPos(x, 1, z), salt);
		BlockPos hub = new BlockPos(6, 4, 6);
		h.setBlock(hub, AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		h.setBlock(new BlockPos(7, 6, 6), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.NO_CURRENT, "noria over still salt water: " + be.status());
			h.succeed();
		});
	}

	/** With TerraFirmaCraft: a screw in salt water fills its aqueduct with salt water, not fresh. */
	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void screwKeepsSaltWaterSalt(GameTestHelper h) {
		Block aqueduct = tfcAqueduct();
		BlockState salt = tfcState("fluid/salt_water");
		if (aqueduct == null || salt == null) {
			h.succeed();
			return;
		}
		clear(h);
		for (int x = 2; x <= 8; x++)
			for (int z = 9; z <= 15; z++)
				h.setBlock(new BlockPos(x, 1, z), x == 2 || x == 8 || z == 9 || z == 15 ? Blocks.STONE.defaultBlockState() : salt);
		BlockPos head = new BlockPos(5, 7, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 5);
		motor(h, new BlockPos(6, 7, 5), Direction.WEST);
		BlockPos a = new BlockPos(5, 6, 4), b = new BlockPos(5, 6, 3);
		aqueducts(h, aqueduct, a, b);
		h.succeedWhen(() -> {
			var fs = h.getLevel().getFluidState(h.absolutePos(a));
			h.assertTrue(!fs.isEmpty(), "the aqueduct is empty (screw " + head(h, head).status() + ")");
			String id = BuiltInRegistries.FLUID.getKey(fs.getType()).toString();
			h.assertTrue(id.equals("tfc:salt_water"), "the aqueduct should carry salt water, carries " + id);
		});
	}

	@GameTest(template = "empty24")
	public static void riverWaterCollectsAsFreshWater(GameTestHelper h) {
		Fluid river = BuiltInRegistries.FLUID.get(new ResourceLocation("tfc", "river_water"));
		h.assertTrue(AqFluids.collected(Fluids.FLOWING_WATER.getFlowing(3, false)) == Fluids.WATER, "flowing water must give water");
		if (river != Fluids.EMPTY)
			h.assertTrue(AqFluids.collected(river.defaultFluidState()) == Fluids.WATER, "TFC river water must give plain water, got "
				+ AqFluids.collected(river.defaultFluidState()));
		h.assertTrue(AqFluids.collected(Fluids.LAVA.defaultFluidState()) == Fluids.EMPTY, "lava must not be liftable");
		h.succeed();
	}

	@GameTest(template = "empty24")
	public static void segmentItemExtendsTheBody(GameTestHelper h) {
		clear(h);
		BlockPos head = new BlockPos(5, 8, 5);
		h.setBlock(head, AqBlocks.CHAIN_PUMP.get().defaultBlockState().setValue(LifterHeadBlock.HORIZONTAL_FACING, Direction.EAST));
		var player = h.makeMockPlayer();
		var stack = new net.minecraft.world.item.ItemStack(AqBlocks.CHAIN_PUMP_SEGMENT.get(), 3);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
		for (int i = 0; i < 3; i++)
			h.useBlock(head, player);
		// east-facing chain pump: body goes west, half a block down per block, starting one back and one down
		BlockState a = h.getBlockState(new BlockPos(4, 7, 5)), b = h.getBlockState(new BlockPos(3, 7, 5)),
			c = h.getBlockState(new BlockPos(2, 6, 5));
		h.assertTrue(a.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && a.getValue(LifterSegmentBlock.UPPER), "first segment " + a);
		h.assertTrue(b.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && !b.getValue(LifterSegmentBlock.UPPER), "second segment " + b);
		h.assertTrue(c.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && c.getValue(LifterSegmentBlock.UPPER), "third segment " + c);
		// (1.20.1's mock player is in creative mode, so the stack is not used up here)
		h.succeed();
	}

	/** Sections built down into water are waterlogged: the water stays around and inside them. */
	@GameTest(template = "empty24")
	public static void sectionsInWaterAreWaterlogged(GameTestHelper h) {
		clear(h);
		pool(h, 3, 3, 7, 7);
		BlockPos head = new BlockPos(5, 4, 5);
		h.setBlock(head, AqBlocks.BUCKET_CHAIN.get().defaultBlockState().setValue(LifterHeadBlock.HORIZONTAL_FACING, Direction.EAST));
		var player = h.makeMockPlayer();
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
			new net.minecraft.world.item.ItemStack(AqBlocks.BUCKET_CHAIN_SEGMENT.get(), 3));
		for (int i = 0; i < 3; i++)
			h.useBlock(head, player);
		for (int y = 1; y <= 3; y++) {
			BlockPos p = new BlockPos(5, y, 5);
			BlockState s = h.getBlockState(p);
			boolean inPool = h.getLevel().getFluidState(h.absolutePos(p.east())).is(Fluids.WATER);
			h.assertTrue(s.is(AqBlocks.BUCKET_CHAIN_SEGMENT.get()), "no section at " + p + ": " + s);
			h.assertTrue(s.getValue(com.simibubi.create.foundation.block.ProperWaterloggedBlock.WATERLOGGED) == inPool,
				"section at y=" + y + " waterlogged " + s + ", water beside it: " + inPool);
			h.assertTrue(h.getLevel().getFluidState(h.absolutePos(p)).isSource() == inPool, "fluid inside the section at y=" + y);
		}
		h.succeed();
	}

	// ------------------------------------------------------------------ guide book

	/** A book and any machine or the cistern make De Aquaeductu; the piece stays in the grid. */
	@GameTest(template = "empty24")
	public static void bookRecipeKeepsTheCatalyst(GameTestHelper h) {
		var level = h.getLevel();
		var input = grid(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK),
			new net.minecraft.world.item.ItemStack(AqBlocks.CISTERN.get()));
		var match = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
		h.assertTrue(match.isPresent(), "no recipe for book + cistern");
		var recipe = match.get();
		var book = recipe.assemble(input, level.registryAccess());
		h.assertTrue(BuiltInRegistries.ITEM.getKey(book.getItem()).toString().equals("patchouli:guide_book")
			&& book.getTag() != null && dev.travelboy.createaquaeductus.book.AqBook.BOOK_ID.equals(book.getTag().getString("patchouli:book")),
			"book + cistern should make the De Aquaeductu Patchouli book, made " + book + " " + book.getTag());
		var remaining = recipe.getRemainingItems(input);
		h.assertTrue(remaining.get(1).is(AqBlocks.CISTERN.get().asItem()) && remaining.get(1).getCount() == 1, "the cistern was used up: " + remaining);
		h.assertTrue(remaining.get(0).isEmpty(), "the book should be used up");
		var other = grid(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK),
			new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));
		h.assertTrue(level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, other, level).isEmpty(),
			"book + stone made something");
		h.succeed();
	}

	/** A 2x1 crafting grid holding the two stacks. */
	static net.minecraft.world.inventory.CraftingContainer grid(net.minecraft.world.item.ItemStack a, net.minecraft.world.item.ItemStack b) {
		var menu = new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
			@Override
			public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
				return net.minecraft.world.item.ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(net.minecraft.world.entity.player.Player p) {
				return true;
			}
		};
		var grid = new net.minecraft.world.inventory.TransientCraftingContainer(menu, 2, 1);
		grid.setItem(0, a);
		grid.setItem(1, b);
		return grid;
	}

	/**
	 * The tutorial criterion completes its advancement. (A player standing in the test world can't be used here:
	 * TerraFirmaCraft sends packets to joining players that the test's mock connection refuses.)
	 */
	@GameTest(template = "empty24")
	public static void tutorialTriggerCompletesItsStep(GameTestHelper h) {
		var server = h.getLevel().getServer();
		var player = new net.minecraft.server.level.ServerPlayer(server, h.getLevel(),
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "aquaeductus_test"));
		var id = new ResourceLocation("createaquaeductus", "noria_turning");
		var adv = server.getAdvancements().getAdvancement(id);
		h.assertTrue(adv != null, "advancement " + id + " is missing");
		var progress = server.getPlayerList().getPlayerAdvancements(player);
		h.assertTrue(!progress.getOrStartProgress(adv).isDone(), "step done before the event");
		dev.travelboy.createaquaeductus.book.AqBook.TRIGGER.trigger(player, "water_lifted");
		h.assertTrue(!progress.getOrStartProgress(adv).isDone(), "a different event completed the noria step");
		dev.travelboy.createaquaeductus.book.AqBook.TRIGGER.trigger(player, "noria_turning");
		h.assertTrue(progress.getOrStartProgress(adv).isDone(), "noria_turning did not complete its milestone");
		progress.stopListening();
		h.succeed();
	}
}
