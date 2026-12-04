package dev.travelboy.createaquaeductus.gametest;

import com.simibubi.create.AllBlocks;

import dev.travelboy.createaquaeductus.aqueduct.ChannelBlock;
import dev.travelboy.createaquaeductus.aqueduct.ChannelBlockEntity;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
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
 * Dev-only tests: water must really end up higher than it started, carried only by the machines and channels (no buckets).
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
		boolean upper = true;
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

	static void channel(GameTestHelper h, BlockPos pos, boolean outlet) {
		h.setBlock(pos, (outlet ? AqBlocks.AQUEDUCT_OUTLET : AqBlocks.AQUEDUCT_CHANNEL).get().defaultBlockState());
		BlockPos abs = h.absolutePos(pos);
		h.getLevel().setBlock(abs, ChannelBlock.withConnections(h.getLevel(), abs, h.getLevel().getBlockState(abs)), 3);
	}

	static int water(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof ChannelBlockEntity c)
			return c.fluid().getAmount();
		if (h.getBlockEntity(pos) instanceof CisternBlockEntity c)
			return c.tank().getFluidAmount();
		return 0;
	}

	static LifterHeadBlockEntity head(GameTestHelper h, BlockPos pos) {
		return (LifterHeadBlockEntity) h.getBlockEntity(pos);
	}

	// ------------------------------------------------------------------ lifters

	/**
	 * The goal from the brief: river water lifted up to an aqueduct and carried to an outlet that makes a water source
	 * five blocks above the pool.
	 */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void screwLiftsWaterToAnOutletSource(GameTestHelper h) {
		clear(h);
		pool(h, 3, 10, 7, 14);
		BlockPos head = new BlockPos(5, 7, 5);
		BlockPos bottom = lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 5);
		h.assertTrue(bottom.equals(new BlockPos(5, 2, 10)), "screw body ends at " + bottom);
		motor(h, new BlockPos(5, 7, 6), Direction.NORTH);
		channel(h, new BlockPos(5, 7, 4), false);
		channel(h, new BlockPos(5, 7, 3), false);
		channel(h, new BlockPos(5, 7, 2), true);
		BlockPos fountain = new BlockPos(5, 6, 2);
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.lift() == 5, "lift should be 5, is " + be.lift());
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.WORKING, "screw status " + be.status());
			h.assertTrue(Math.abs(be.calculateStressApplied() - 5 * AqStats.screw().stressPerBlock()) < 1e-4,
				"stress impact should grow with the lift: " + be.calculateStressApplied());
			var fs = h.getLevel().getFluidState(h.absolutePos(fountain));
			h.assertTrue(fs.isSource() && fs.getType().isSame(Fluids.WATER), "no water source at the outlet yet");
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 400)
	public static void chainPumpLiftsIntoACistern(GameTestHelper h) {
		clear(h);
		pool(h, 3, 12, 7, 16);
		BlockPos head = new BlockPos(5, 4, 5);
		// 6 sections, 1 down for every 2 back: 3 blocks of lift, bottom section at (5,1,11) at the pool's edge
		BlockPos bottom = lifter(h, LifterKind.CHAIN_PUMP, head, Direction.NORTH, 6);
		h.assertTrue(bottom.equals(new BlockPos(5, 1, 11)), "chain pump body ends at " + bottom);
		motor(h, new BlockPos(6, 4, 5), Direction.WEST);
		h.setBlock(new BlockPos(5, 4, 4), AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.lift() == 3, "lift should be 3, is " + be.lift());
			h.assertTrue(water(h, new BlockPos(5, 4, 4)) >= 2000, "cistern holds " + water(h, new BlockPos(5, 4, 4)));
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 400)
	public static void bucketChainLiftsSixteen(GameTestHelper h) {
		clear(h);
		pool(h, 4, 4, 6, 6);
		BlockPos head = new BlockPos(5, 18, 5);
		lifter(h, LifterKind.BUCKET_CHAIN, head, Direction.NORTH, 16);
		motor(h, new BlockPos(6, 18, 5), Direction.WEST);
		h.setBlock(new BlockPos(5, 18, 4), AqBlocks.CISTERN.get());
		h.succeedWhen(() -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.lift() == 16, "lift should be 16, is " + be.lift());
			h.assertTrue(water(h, new BlockPos(5, 18, 4)) >= 500, "cistern 17 blocks up holds " + water(h, new BlockPos(5, 18, 4)));
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void tooTallLifterDoesNothing(GameTestHelper h) {
		clear(h);
		pool(h, 4, 4, 6, 6);
		BlockPos head = new BlockPos(5, 9, 5);
		// 7 sections from (6,8,5) down to (12,2,5): one more than a screw may lift
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.WEST, 7);
		motor(h, new BlockPos(6, 9, 5), Direction.WEST);
		h.setBlock(new BlockPos(4, 9, 5), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			LifterHeadBlockEntity be = head(h, head);
			h.assertTrue(be.status() == LifterHeadBlockEntity.Status.TOO_TALL, "a 7-block screw must be too tall, status " + be.status());
			h.assertTrue(water(h, new BlockPos(4, 9, 5)) == 0, "a too-tall screw moved water");
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void dryIntakeLiftsNothing(GameTestHelper h) {
		clear(h);
		BlockPos head = new BlockPos(5, 6, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 4);
		motor(h, new BlockPos(5, 6, 6), Direction.NORTH);
		h.setBlock(new BlockPos(5, 6, 4), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.NO_WATER, "status " + head(h, head).status());
			h.assertTrue(water(h, new BlockPos(5, 6, 4)) == 0, "water appeared from nowhere");
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void noRotationNoWater(GameTestHelper h) {
		clear(h);
		pool(h, 3, 8, 7, 12);
		BlockPos head = new BlockPos(5, 5, 5);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head, Direction.NORTH, 3);
		h.setBlock(new BlockPos(5, 5, 4), AqBlocks.CISTERN.get());
		h.runAtTickTime(100, () -> {
			h.assertTrue(head(h, head).status() == LifterHeadBlockEntity.Status.NO_ROTATION, "status " + head(h, head).status());
			h.assertTrue(water(h, new BlockPos(5, 5, 4)) == 0, "an unpowered screw moved water");
			h.succeed();
		});
	}

	/** Two stages: the first screw fills a cistern, the second screw draws from that cistern and lifts higher. */
	@GameTest(template = "empty24", timeoutTicks = 600)
	public static void twoStagesThroughACistern(GameTestHelper h) {
		clear(h);
		pool(h, 3, 15, 7, 19);
		// stage 1: head (5,5,11), body down to (5,2,14), pours north into a cistern at (5,5,10)
		BlockPos head1 = new BlockPos(5, 5, 11);
		lifter(h, LifterKind.ARCHIMEDES_SCREW, head1, Direction.NORTH, 3);
		motor(h, new BlockPos(5, 5, 12), Direction.NORTH);
		BlockPos cistern = new BlockPos(5, 5, 10);
		h.setBlock(cistern, AqBlocks.CISTERN.get());
		// stage 2: a bucket chain standing beside the cistern; its bottom section draws from it
		BlockPos head2 = new BlockPos(4, 10, 10);
		BlockPos bottom2 = lifter(h, LifterKind.BUCKET_CHAIN, head2, Direction.NORTH, 5);
		h.assertTrue(bottom2.equals(new BlockPos(4, 5, 10)), "stage 2 bottom " + bottom2);
		motor(h, new BlockPos(3, 10, 10), Direction.EAST);
		BlockPos top = new BlockPos(4, 10, 9);
		h.setBlock(top, AqBlocks.CISTERN.get());
		h.succeedWhen(() -> h.assertTrue(water(h, top) >= 1000, "top cistern (9 above the pool) holds " + water(h, top)));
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
		BlockPos out = new BlockPos(7, 7, 5);
		channel(h, out, false);
		h.succeedWhen(() -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.TURNING, "noria status " + be.status());
			h.assertTrue(water(h, out) >= 200, "channel at the top holds " + water(h, out));
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void noriaNeedsACurrent(GameTestHelper h) {
		clear(h);
		pool(h, 3, 3, 9, 9); // still water only
		BlockPos hub = new BlockPos(6, 4, 6);
		h.setBlock(hub, AqBlocks.NORIA.get().defaultBlockState().setValue(NoriaBlock.AXIS, Direction.Axis.X));
		channel(h, new BlockPos(7, 7, 6), false);
		h.runAtTickTime(100, () -> {
			NoriaBlockEntity be = (NoriaBlockEntity) h.getBlockEntity(hub);
			h.assertTrue(be.status() == NoriaBlockEntity.Status.NO_CURRENT, "noria in still water: " + be.status());
			h.assertTrue(water(h, new BlockPos(7, 7, 6)) == 0, "noria lifted still water");
			h.succeed();
		});
	}

	// ------------------------------------------------------------------ aqueduct

	/** Fills a channel from outside every tick, like a lifter would. */
	static void feed(GameTestHelper h, BlockPos pos, Fluid fluid) {
		if (h.getBlockEntity(pos) instanceof ChannelBlockEntity c)
			c.handler().fill(new FluidStack(fluid, 100), IFluidHandler.FluidAction.EXECUTE);
	}

	/**
	 * Level channels carry water only {@code max_level_run} blocks from where it came in; a one-block step down lets it
	 * go on. Runs alone in its batch because it changes the run length.
	 */
	@GameTest(template = "empty24", timeoutTicks = 900, batch = "aqueduct_slope")
	public static void levelRunNeedsAStepDown(GameTestHelper h) {
		clear(h);
		AqStats.Aqueduct saved = AqStats.aqueduct();
		AqStats.setAqueductForTest(new AqStats.Aqueduct(6, saved.channelCapacity(), saved.transferRate(), saved.outletPourRate(),
			saved.outletPlacesSources(), saved.cisternCapacity()));
		// line A: 12 level channels at y=5, x=1..12, z=3
		for (int x = 1; x <= 12; x++)
			channel(h, new BlockPos(x, 5, 3), false);
		// line B: 6 level channels at y=5, then a step down to y=4 for 6 more
		for (int x = 1; x <= 6; x++)
			channel(h, new BlockPos(x, 5, 8), false);
		for (int x = 7; x <= 12; x++)
			channel(h, new BlockPos(x, 4, 8), false);
		// redo connections now that all exist
		for (int x = 1; x <= 12; x++) {
			channel(h, new BlockPos(x, 5, 3), false);
			channel(h, new BlockPos(x, x <= 6 ? 5 : 4, 8), false);
		}
		h.onEachTick(() -> {
			feed(h, new BlockPos(1, 5, 3), Fluids.WATER);
			feed(h, new BlockPos(1, 5, 8), Fluids.WATER);
		});
		h.runAtTickTime(800, () -> {
			AqStats.setAqueductForTest(saved);
			// run 6: channels 0..6 blocks from the inlet (x = 1..7) get water, x = 9 and beyond stay dry
			h.assertTrue(water(h, new BlockPos(7, 5, 3)) > 0, "the 6th level channel should be wet");
			h.assertTrue(water(h, new BlockPos(9, 5, 3)) == 0, "water ran " + 8 + " level blocks: " + water(h, new BlockPos(9, 5, 3)));
			h.assertTrue(water(h, new BlockPos(12, 5, 3)) == 0, "water reached the end of a level run");
			// with the step down at x=7 the water reaches x=12
			h.assertTrue(water(h, new BlockPos(12, 4, 8)) > 0, "water did not pass the step down");
			h.succeed();
		});
	}

	/** A full line keeps its distances from the inlet, so an outlet that empties is filled again. */
	@GameTest(template = "empty24", timeoutTicks = 700)
	public static void fullLineKeepsFlowing(GameTestHelper h) {
		clear(h);
		for (int x = 2; x <= 8; x++)
			channel(h, new BlockPos(x, 6, 3), x == 8);
		for (int x = 2; x <= 8; x++)
			channel(h, new BlockPos(x, 6, 3), x == 8);
		h.onEachTick(() -> feed(h, new BlockPos(2, 6, 3), Fluids.WATER));
		BlockPos fountain = new BlockPos(8, 5, 3);
		h.runAtTickTime(400, () -> {
			for (int x = 2; x <= 8; x++) {
				ChannelBlockEntity c = (ChannelBlockEntity) h.getBlockEntity(new BlockPos(x, 6, 3));
				h.assertTrue(c.dist() <= x - 2, "channel " + (x - 2) + " blocks from the inlet thinks it is " + c.dist() + " away");
			}
			h.setBlock(fountain, Blocks.AIR);
		});
		h.runAtTickTime(460, () -> h.setBlock(fountain, Blocks.AIR));
		h.runAtTickTime(600, () -> {
			var fs = h.getLevel().getFluidState(h.absolutePos(fountain));
			h.assertTrue(fs.isSource(), "the outlet did not make its fountain again");
			h.succeed();
		});
	}

	@GameTest(template = "empty24", timeoutTicks = 300)
	public static void outletFillsACisternBelow(GameTestHelper h) {
		clear(h);
		channel(h, new BlockPos(3, 6, 3), false);
		channel(h, new BlockPos(4, 6, 3), true);
		channel(h, new BlockPos(3, 6, 3), false);
		BlockPos cistern = new BlockPos(4, 5, 3);
		h.setBlock(cistern, AqBlocks.CISTERN.get());
		h.onEachTick(() -> feed(h, new BlockPos(3, 6, 3), Fluids.WATER));
		h.succeedWhen(() -> h.assertTrue(water(h, cistern) >= 1000, "cistern under the outlet holds " + water(h, cistern)));
	}

	@GameTest(template = "empty24", timeoutTicks = 200)
	public static void channelsDoNotMixWaters(GameTestHelper h) {
		Fluid salt = BuiltInRegistries.FLUID.get(new ResourceLocation("tfc", "salt_water"));
		if (salt == Fluids.EMPTY) {
			h.succeed(); // TerraFirmaCraft not loaded
			return;
		}
		clear(h);
		channel(h, new BlockPos(3, 3, 3), false);
		channel(h, new BlockPos(4, 3, 3), false);
		channel(h, new BlockPos(3, 3, 3), false);
		h.onEachTick(() -> feed(h, new BlockPos(3, 3, 3), salt));
		h.runAtTickTime(60, () -> {
			ChannelBlockEntity c = (ChannelBlockEntity) h.getBlockEntity(new BlockPos(4, 3, 3));
			h.assertTrue(c.fluid().getFluid().isSame(salt), "salt water should stay salt water, got " + c.fluid().getFluid());
			int filled = c.handler().fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE);
			h.assertTrue(filled == 0, "fresh water mixed into a salt water channel");
			h.succeed();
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
		// east-facing chain pump: body goes west, half a block down per block
		BlockState a = h.getBlockState(new BlockPos(4, 8, 5)), b = h.getBlockState(new BlockPos(3, 7, 5)),
			c = h.getBlockState(new BlockPos(2, 7, 5));
		h.assertTrue(a.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && !a.getValue(LifterSegmentBlock.UPPER), "first segment " + a);
		h.assertTrue(b.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && b.getValue(LifterSegmentBlock.UPPER), "second segment " + b);
		h.assertTrue(c.is(AqBlocks.CHAIN_PUMP_SEGMENT.get()) && !c.getValue(LifterSegmentBlock.UPPER), "third segment " + c);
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

	/** A book and any machine or aqueduct piece make De Aquaeductu; the piece stays in the grid. */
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
