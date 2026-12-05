package dev.travelboy.createaquaeductus.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import dev.travelboy.createaquaeductus.data.AqAqueducts;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import dev.travelboy.createaquaeductus.registry.AqBlocks;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The Ponder scenes. The builds come from assets/createaquaeductus/ponder/*.nbt, made by tools/genponder.py; the scene
 * text is copied into the lang file by tools/genresources.py, in the order the text appears in each scene.
 * <p>
 * The builds have a cistern in front of each machine. With TerraFirmaCraft loaded the scenes put a TFC aqueduct there
 * instead, since that is what carries the water on in a TFC world.
 */
public final class AqPonderScenes {
	private AqPonderScenes() {}

	private static final float RPM = 16;

	// ---------------------------------------------------------------- the lifters

	public static void archimedesScrew(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		Frame f = new Frame(util, 7, true);
		scene.title("archimedes_screw", "Lifting Water with an Archimedes Screw");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.75f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos head = f.at(3, 5, 1);
		BlockPos bottom = f.at(3, 1, 5);
		BlockPos out = f.at(3, 4, 0);
		Selection pond = f.box(1, 1, 5, 5, 1, 6).substract(util.select().position(bottom));
		Selection body = f.box(3, 1, 2, 3, 4, 5);
		Selection shafts = f.box(4, 5, 1, 6, 5, 1);
		scene.world().showSection(pond, Direction.UP);
		scene.idle(15);

		scene.world().showSection(body, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("The Archimedes Screw lifts water up a slope: a head at the top, and a body of sections running down into the water")
			.pointAt(util.vector().topOf(head))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(head), Pointing.DOWN, 50).rightClick()
			.withItem(new ItemStack(AqBlocks.ARCHIMEDES_SCREW_SEGMENT.get()));
		scene.overlay().showText(70)
			.text("Hold sections and right-click the head. Each click adds the next section at the bottom, one block back and one down")
			.pointAt(util.vector().centerOf(f.at(3, 3, 3)))
			.placeNearTarget();
		scene.idle(80);

		scene.overlay().showOutlineWithText(util.select().position(bottom), 70)
			.text("The bottom section must stand in water: at least 2 water blocks around or below it. River and pond water is never used up")
			.pointAt(util.vector().centerOf(bottom))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(80);

		outlet(scene, out, f.dir(Direction.NORTH));
		scene.world().showSection(f.box(3, 1, 0, 3, 4, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("The water comes up to the head's floor and runs out along its chute, into the block in front and one down: a TerraFirmaCraft aqueduct, a cistern or any tank")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(shafts, f.dir(Direction.WEST));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), RPM);
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fill(scene, util, out, f.dir(Direction.SOUTH));
		scene.overlay().showText(80)
			.text("Turn it with a shaft into either side of the head. Inside, a pair of bevel gears turns the screw on its slant")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.EAST)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("Each turn traps pockets of water between the flights and carries them up. Faster rotation moves more water, and each block of lift adds stress")
			.pointAt(util.vector().centerOf(f.at(3, 3, 3)))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
			.text("One screw lifts up to 6 blocks. For more height, pour into a cistern and start the next screw beside it")
			.pointAt(util.vector().topOf(head))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	public static void chainPump(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		Frame f = new Frame(util, 7, true);
		scene.title("chain_pump", "Lifting Water with a Chain Pump");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.85f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos head = f.at(3, 4, 1);
		BlockPos bottom = f.at(3, 1, 6);
		BlockPos out = f.at(3, 3, 0);
		Selection pond = f.box(1, 1, 5, 5, 1, 6).substract(f.box(3, 1, 6, 3, 1, 6));
		Selection body = f.box(3, 1, 2, 3, 3, 6);
		Selection shafts = f.box(4, 4, 1, 6, 4, 1);
		scene.world().showSection(pond, Direction.UP);
		scene.idle(15);
		scene.world().showSection(body, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("The Chain Pump is a long wooden trough rising one block for every two blocks back, with paddles on an endless chain")
			.pointAt(util.vector().centerOf(f.at(3, 2, 4)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(head), Pointing.DOWN, 50).rightClick()
			.withItem(new ItemStack(AqBlocks.CHAIN_PUMP_SEGMENT.get()));
		scene.overlay().showText(70)
			.text("Build it like the screw: right-click the head with trough sections, and keep the bottom end in water")
			.pointAt(util.vector().centerOf(bottom))
			.placeNearTarget();
		scene.idle(80);

		outlet(scene, out, f.dir(Direction.NORTH));
		scene.world().showSection(f.box(3, 1, 0, 3, 3, 0), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(shafts, f.dir(Direction.WEST));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), RPM * f.chainLift());
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fill(scene, util, out, f.dir(Direction.SOUTH));
		scene.overlay().showText(80)
			.text("The shaft turns the chain wheel in the head. Two chains keep the paddles square as they climb inside the trough and come back above it")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.EAST)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("Each paddle pushes a pocket of water up to the head, where it runs down the chute into the block in front and one down. It only lifts with the paddles climbing: if it turns backwards, reverse the rotation")
			.pointAt(util.vector().centerOf(f.at(3, 3, 3)))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(70)
			.text("One chain pump lifts up to 8 blocks")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void bucketChain(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		Frame f = new Frame(util, 7, true);
		scene.title("bucket_chain", "Lifting Water with a Bucket Chain");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.75f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos head = f.at(3, 5, 3);
		BlockPos out = f.at(3, 4, 2);
		Selection well = f.box(1, 1, 1, 5, 2, 5).substract(f.box(3, 1, 3, 3, 2, 3))
			.substract(f.box(3, 1, 2, 3, 2, 2));
		Selection body = f.box(3, 1, 3, 3, 4, 3);
		Selection shafts = f.box(4, 5, 3, 6, 5, 3);
		scene.world().showSection(well, Direction.UP);
		scene.idle(15);
		scene.world().showSection(body, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("The Bucket Chain lifts water straight up a shaft or a well, higher than any other lifter")
			.pointAt(util.vector().topOf(head))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(head), Pointing.DOWN, 50).rightClick()
			.withItem(new ItemStack(AqBlocks.BUCKET_CHAIN_SEGMENT.get()));
		scene.overlay().showText(70)
			.text("Right-click the head with shaft sections to build it down until the bottom one is in water")
			.pointAt(util.vector().centerOf(f.at(3, 1, 3)))
			.placeNearTarget();
		scene.idle(80);

		outlet(scene, out, f.dir(Direction.NORTH));
		scene.world().showSection(f.box(3, 1, 2, 3, 4, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(shafts, f.dir(Direction.WEST));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), -RPM * f.chainLift());
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fill(scene, util, out, f.dir(Direction.SOUTH));
		scene.overlay().showText(80)
			.text("Shafts at either side of the head turn the chains. The buckets scoop at the bottom, rise at the back, and tip forward over the top onto the chute")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.EAST)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("It must turn so the buckets rise at the back. It lifts up to 16 blocks, but slowly, and every block of lift costs more stress than the other lifters")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	public static void noria(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("noria", "The River-Driven Noria");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.6f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos hub = util.grid().at(4, 4, 4);
		BlockPos out = util.grid().at(5, 6, 4);
		scene.world().showSection(util.select().layer(1), Direction.UP);
		scene.idle(15);
		scene.world().showSection(util.select().position(hub), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("A Noria is a great wheel turned by the river itself. It needs no Create rotation and adds no stress")
			.pointAt(util.vector().centerOf(hub))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showOutlineWithText(util.select().fromTo(3, 1, 3, 4, 1, 5), 80)
			.colored(PonderPalette.BLUE)
			.text("Place the hub 3 blocks above moving water, such as a river or a stream. The current pushes the bottom of the wheel downstream")
			.pointAt(util.vector().topOf(4, 1, 4))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(70)
			.text("The wheel turns in the plane across the axle, and its 7 block disc must be free of solid blocks")
			.pointAt(util.vector().centerOf(4, 6, 4))
			.placeNearTarget();
		scene.idle(80);

		// the stream runs south (+z) under the wheel, so it turns with its bottom going south; the outlet is on the east (+x)
		scene.world().modifyBlockEntityNBT(util.select().position(hub), NoriaBlockEntity.class, nbt -> {
			nbt.putInt("Status", NoriaBlockEntity.Status.NO_OUTLET.ordinal());
			nbt.putFloat("Rpm", 2);
			nbt.putByte("Spin", (byte) 1);
			nbt.putByte("OutletSide", (byte) 1);
		});
		scene.idle(40);
		outlet(scene, out, Direction.EAST);
		scene.world().showSection(util.select().fromTo(5, 2, 4, 5, 6, 4), Direction.WEST);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(hub), NoriaBlockEntity.class,
			nbt -> nbt.putInt("Status", NoriaBlockEntity.Status.TURNING.ordinal()));
		fill(scene, util, out, Direction.WEST);
		scene.overlay().showText(80)
			.text("Its bamboo tubes are lashed on at a slant. They fill in the river, climb mouth up, and dump sideways at the top into a funnel")
			.pointAt(util.vector().centerOf(4, 7, 4))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(80)
			.text("The funnel stands on an aqueduct or tank beside the wheel, one block below its top: 2 blocks above the hub")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(70)
			.text("It lifts 5 blocks at a steady rate, day and night, as long as the river flows")
			.pointAt(util.vector().centerOf(hub))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void cistern(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		Frame f = new Frame(util, 9, true);
		scene.title("cistern", "Cisterns and Lifting in Stages");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.7f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos cistern = f.at(4, 2, 4);
		BlockPos low = f.at(4, 3, 5);
		BlockPos high = f.at(4, 5, 4);
		BlockPos out = f.at(4, 4, 3);
		Selection lowShafts = f.box(5, 3, 5, 8, 3, 5);
		Selection highShafts = f.box(5, 5, 4, 8, 5, 4);
		scene.world().showSection(f.box(2, 1, 7, 6, 1, 8).substract(f.pos(4, 1, 7)), Direction.UP);
		scene.idle(10);
		scene.world().showSection(f.box(4, 1, 6, 4, 2, 7), Direction.DOWN);
		scene.world().showSection(util.select().position(low), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(f.box(4, 1, 4, 4, 2, 4), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("A Cistern is a stone basin that holds 8 buckets. Lifters and norias pour into it")
			.pointAt(util.vector().topOf(cistern))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.world().showSection(lowShafts, f.dir(Direction.WEST));
		scene.idle(10);
		scene.world().setKineticSpeed(lowShafts.copy().add(util.select().position(low)), RPM);
		working(scene, low);
		fillCistern(scene, util.select().position(cistern), 4000);
		scene.overlay().showText(70)
			.text("The screw lifts water from the pond and pours it down its chute into the cistern")
			.pointAt(util.vector().centerOf(f.at(4, 2, 6)))
			.placeNearTarget();
		scene.idle(80);

		scene.overlay().showText(80)
			.text("Screws and chain pumps only take water from the world, never from a tank. For the next stage, use a bucket chain")
			.pointAt(util.vector().topOf(cistern))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.world().showSection(f.box(4, 3, 4, 4, 4, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(high), Direction.DOWN);
		outlet(scene, out, f.dir(Direction.NORTH));
		scene.world().showSection(f.box(4, 1, 3, 4, 4, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showOutlineWithText(util.select().position(cistern), 80)
			.text("Build the bucket chain down into the cistern: the cistern is its bottom section, and the buckets dip into its water")
			.pointAt(util.vector().centerOf(cistern))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(highShafts, f.dir(Direction.WEST));
		scene.idle(10);
		scene.world().setKineticSpeed(highShafts.copy().add(util.select().position(high)), -RPM * f.chainLift());
		working(scene, high);
		fill(scene, util, out, f.dir(Direction.SOUTH));
		scene.overlay().showText(70)
			.text("Stage after stage, the water climbs as high as you like")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(f.box(2, 1, 4, 3, 2, 4), f.dir(Direction.EAST));
		scene.idle(15);
		scene.world().modifyBlock(f.at(3, 2, 4), s -> s.setValue(BlockStateProperties.POWERED, true), false);
		scene.world().modifyBlock(f.at(2, 2, 4), s -> s.setValue(BlockStateProperties.LIT, true), false);
		scene.overlay().showText(70)
			.text("A comparator reads how full the cistern is")
			.pointAt(util.vector().topOf(f.at(3, 2, 4)))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void aqueductWell(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("aqueduct_well", "Aqueduct Wells");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.85f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos well = util.grid().at(3, 1, 3);
		BlockPos head = util.grid().at(3, 4, 3);
		BlockPos out = util.grid().at(3, 3, 2);
		scene.world().showSection(util.select().position(well), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("An Aqueduct Well is the bottom of a bucket chain that stands in an aqueduct line")
			.pointAt(util.vector().centerOf(well))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		// with TerraFirmaCraft: a full aqueduct line running into the well's west end
		if (tfc()) {
			Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("tfc", "rock/aqueduct/granite"));
			for (int x = 0; x < 3; x++) {
				BlockPos p = util.grid().at(x, 1, 3);
				BlockState s = block.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.EAST), true)
					.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.WEST), true);
				scene.world().setBlock(p, AqAqueducts.filled(s, "water", Direction.WEST), false);
				scene.world().showSection(util.select().position(p), Direction.DOWN);
			}
		}
		scene.world().modifyBlock(well, s -> s.setValue(dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.FED, true), false);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("Run a TerraFirmaCraft aqueduct into one of its open ends. While the line is full, the well fills, and it never lets the line spill")
			.pointAt(util.vector().topOf(well))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(3, 2, 3, 3, 3, 3), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		outlet(scene, out, Direction.NORTH);
		scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 3, 2), Direction.DOWN);
		scene.idle(10);
		Selection shafts = util.select().fromTo(4, 4, 3, 6, 4, 3);
		scene.world().showSection(shafts, Direction.WEST);
		scene.idle(10);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), -RPM);
		working(scene, head);
		fill(scene, util, out, Direction.SOUTH);
		scene.overlay().showText(80)
			.text("Build a bucket chain down into the well: its buckets scoop up the line's water and lift it into a higher aqueduct")
			.pointAt(util.vector().centerOf(out))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);
		scene.markAsFinished();
	}

	// ---------------------------------------------------------------- helpers

	/**
	 * Positions in a scene's own layout. Some builds are stored turned half round (see tools/genponder.py), so the machine
	 * climbs away from the camera; this turns the scene's positions and directions the same way.
	 */
	private record Frame(SceneBuildingUtil util, int size, boolean flip) {
		BlockPos at(int x, int y, int z) {
			return flip ? new BlockPos(size - 1 - x, y, size - 1 - z) : new BlockPos(x, y, z);
		}

		Selection pos(int x, int y, int z) {
			return util.select().position(at(x, y, z));
		}

		Selection box(int x0, int y0, int z0, int x1, int y1, int z1) {
			return util.select().fromTo(at(x0, y0, z0), at(x1, y1, z1));
		}

		Direction dir(Direction d) {
			return flip && d.getAxis().isHorizontal() ? d.getOpposite() : d;
		}

		/**
		 * The sign of rotation (about the positive x axis) that makes a chain machine facing north in the build lift: the
		 * paddles climb when Create's rotation about the head's cross axis, seen from its renderer, is positive. Turning the
		 * build half round turns the facing to south and flips that.
		 */
		float chainLift() {
			return flip ? -1 : 1;
		}
	}

	private static void working(CreateSceneBuilder scene, BlockPos head) {
		scene.world().modifyBlockEntity(head, LifterHeadBlockEntity.class, be -> be.showForPonder(new FluidStack(Fluids.WATER, 1)));
	}

	private static boolean tfc() {
		return ModList.get().isLoaded("tfc");
	}

	/**
	 * With TerraFirmaCraft, replaces the cistern at {@code pos} with a TFC aqueduct (open along {@code along}, the way the
	 * line runs from the machine). Without it the cistern stays.
	 */
	private static void outlet(CreateSceneBuilder scene, BlockPos pos, Direction along) {
		if (!tfc())
			return;
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("tfc", "rock/aqueduct/granite"));
		if (block == Blocks.AIR)
			return;
		BlockState s = block.defaultBlockState().setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along), true)
			.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(along.getOpposite()), true);
		scene.world().setBlock(pos, s, false);
	}

	/** Water arrives at the outlet: the aqueduct fills (fed from {@code towardsMachine}), or the cistern gets some water. */
	private static void fill(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, Direction towardsMachine) {
		if (tfc())
			scene.world().modifyBlock(pos, s -> AqAqueducts.isAqueduct(s) ? AqAqueducts.filled(s, "water", towardsMachine) : s, false);
		else
			fillCistern(scene, util.select().position(pos), 4000);
	}

	private static CompoundTag water(int amount) {
		CompoundTag tank = new CompoundTag();
		if (amount > 0) {
			CompoundTag fluid = new CompoundTag();
			fluid.putString("id", "minecraft:water");
			fluid.putInt("amount", amount);
			tank.put("Fluid", fluid);
		}
		return tank;
	}

	private static void fillCistern(CreateSceneBuilder scene, Selection sel, int amount) {
		scene.world().modifyBlockEntityNBT(sel, CisternBlockEntity.class, nbt -> nbt.put("Tank", water(amount)));
	}
}
