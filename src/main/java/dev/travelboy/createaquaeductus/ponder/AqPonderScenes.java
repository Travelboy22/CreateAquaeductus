package dev.travelboy.createaquaeductus.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import dev.travelboy.createaquaeductus.aqueduct.ArchBlock;
import dev.travelboy.createaquaeductus.aqueduct.ChannelBlockEntity;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The Ponder scenes. The builds come from assets/createaquaeductus/ponder/*.nbt, made by tools/genponder.py; the scene
 * text is copied into the lang file by tools/genresources.py, in the order the text appears in each scene.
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
		Selection pond = f.box(1, 1, 5, 5, 1, 6).substract(util.select().position(bottom));
		Selection body = f.box(3, 1, 2, 3, 4, 5);
		Selection shafts = f.box(3, 5, 2, 3, 5, 6);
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

		scene.world().showSection(f.box(3, 1, 0, 3, 5, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(60)
			.text("The head pours out of its front into a channel, a cistern, a barrel or any other tank")
			.pointAt(util.vector().centerOf(f.at(3, 5, 0)))
			.placeNearTarget();
		scene.idle(70);

		scene.world().showSection(shafts, f.dir(Direction.NORTH));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), RPM);
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fillChannel(scene, f.pos(3, 5, 0), 500);
		scene.overlay().showText(80)
			.text("Turn it with Create rotation: a shaft into the back of the head, from a water wheel, a windmill or any other source")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.SOUTH)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("Water now rides up between the flights. Faster rotation moves more water, and each block of lift adds stress to the network")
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
		BlockPos head = f.at(3, 3, 1);
		BlockPos bottom = f.at(3, 1, 6);
		Selection pond = f.box(1, 1, 5, 5, 1, 6).substract(f.box(3, 1, 5, 3, 1, 6));
		Selection body = f.box(3, 1, 2, 3, 3, 6);
		Selection shafts = f.box(4, 3, 1, 6, 3, 1);
		scene.world().showSection(pond, Direction.UP);
		scene.idle(15);
		scene.world().showSection(body, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("The Chain Pump drags square paddles up a wooden trough. The trough rises one block for every two blocks back")
			.pointAt(util.vector().centerOf(f.at(3, 2, 4)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(head), Pointing.DOWN, 50).rightClick()
			.withItem(new ItemStack(AqBlocks.CHAIN_PUMP_SEGMENT.get()));
		scene.overlay().showText(70)
			.text("Build it like the screw: right-click the head with troughs, and keep the bottom end in water")
			.pointAt(util.vector().centerOf(bottom))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(f.box(3, 1, 0, 3, 3, 0), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(shafts, f.dir(Direction.WEST));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), RPM);
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fillChannel(scene, f.pos(3, 3, 0), 500);
		scene.overlay().showText(80)
			.text("Its rotation comes in through shafts at either side of the head, across the trough")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.EAST)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("Each paddle carries a pocket of water up to the head, which pours it into the channel. One pump lifts up to 8 blocks")
			.pointAt(util.vector().centerOf(f.at(3, 3, 0)))
			.placeNearTarget();
		scene.idle(100);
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
		Selection well = f.box(1, 1, 1, 5, 2, 5).substract(f.box(3, 1, 3, 3, 2, 3))
			.substract(f.box(3, 2, 2, 3, 2, 2));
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

		scene.world().showSection(f.box(3, 2, 2, 3, 5, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(shafts, f.dir(Direction.WEST));
		scene.idle(15);
		scene.world().setKineticSpeed(shafts.copy().add(util.select().position(head)), RPM);
		scene.effects().rotationSpeedIndicator(head);
		working(scene, head);
		fillCistern(scene, f.pos(3, 5, 2), 4000);
		scene.overlay().showText(80)
			.text("Shafts at either side of the head turn the drum. Full buckets rise on the front and empty out of the head")
			.pointAt(util.vector().blockSurface(head, f.dir(Direction.EAST)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(90)
			.text("It lifts up to 16 blocks, but slowly, and every block of lift costs more stress than the other lifters")
			.pointAt(util.vector().centerOf(f.at(3, 5, 2)))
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
		scene.world().showSection(util.select().layer(1), Direction.UP);
		scene.idle(15);
		scene.world().showSection(util.select().position(hub), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("A Noria is a great wheel with clay pots, turned by the river itself. It needs no Create rotation and adds no stress")
			.pointAt(util.vector().centerOf(hub))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showOutlineWithText(util.select().fromTo(3, 1, 3, 4, 1, 5), 80)
			.colored(PonderPalette.BLUE)
			.text("Place the hub 3 blocks above moving water, such as a river or a stream. Still water does not turn it")
			.pointAt(util.vector().topOf(4, 1, 4))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(70)
			.text("The wheel turns in the plane across the axle, and its 7 block disc must be free of solid blocks")
			.pointAt(util.vector().centerOf(4, 6, 4))
			.placeNearTarget();
		scene.idle(80);

		scene.world().modifyBlockEntityNBT(util.select().position(hub), NoriaBlockEntity.class, nbt -> {
			nbt.putInt("Status", NoriaBlockEntity.Status.NO_OUTLET.ordinal());
			nbt.putFloat("Rpm", 2);
		});
		scene.idle(40);
		scene.world().showSection(util.select().fromTo(5, 2, 4, 6, 7, 4), Direction.WEST);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(hub), NoriaBlockEntity.class,
			nbt -> nbt.putInt("Status", NoriaBlockEntity.Status.TURNING.ordinal()));
		fillChannel(scene, util.select().fromTo(5, 7, 4, 6, 7, 4), 500);
		scene.overlay().showText(80)
			.text("The pots fill in the river and empty at the top, 3 blocks above the hub, into a channel or tank beside the wheel")
			.pointAt(util.vector().centerOf(5, 7, 4))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(70)
			.text("It lifts 6 blocks at a steady rate, day and night, as long as the river flows")
			.pointAt(util.vector().centerOf(hub))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	// ---------------------------------------------------------------- the aqueduct

	public static void channel(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("aqueduct_channel", "Carrying Water in Aqueduct Channels");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.8f);
		scene.showBasePlate();
		scene.idle(5);
		Selection upper = util.select().fromTo(2, 3, 4, 4, 3, 4);
		Selection lower = util.select().fromTo(5, 2, 4, 6, 2, 4);
		scene.world().showSection(util.select().fromTo(1, 1, 4, 1, 3, 4), Direction.DOWN);
		scene.world().showSection(util.select().fromTo(2, 1, 4, 4, 2, 4), Direction.UP);
		scene.idle(10);
		scene.world().showSection(upper, Direction.DOWN);
		scene.idle(15);
		fillCistern(scene, util.select().position(1, 3, 4), 8000);

		scene.overlay().showText(80)
			.text("Aqueduct Channels are open stone channels. They join up with their neighbours and with tanks beside them")
			.pointAt(util.vector().topOf(3, 3, 4))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		fillChannel(scene, upper, 600);
		scene.overlay().showText(80)
			.text("Water spreads along level channels for 32 blocks from where it came in")
			.pointAt(util.vector().topOf(4, 3, 4))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(5, 1, 4, 7, 2, 4), Direction.DOWN);
		scene.idle(15);
		fillChannel(scene, lower, 600);
		scene.overlay().showText(90)
			.text("After that it needs a step down: a channel one block lower, beside the last one. The water pours over the edge and runs on")
			.pointAt(util.vector().topOf(5, 2, 4))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);

		fillCistern(scene, util.select().position(7, 2, 4), 4000);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(7, 1, 5, 7, 2, 6), Direction.NORTH);
		scene.idle(15);
		scene.overlay().showText(90)
			.text("Channels, outlets and cisterns are fluid tanks to Create: pipes, pumps and buckets fill and drain them")
			.pointAt(util.vector().centerOf(7, 2, 5))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);
		scene.markAsFinished();
	}

	public static void outlet(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("aqueduct_outlet", "Aqueduct Outlets and Fountains");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.9f);
		scene.showBasePlate();
		scene.idle(5);
		BlockPos first = util.grid().at(3, 2, 3);
		BlockPos second = util.grid().at(5, 2, 3);
		scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 2, 3), Direction.DOWN);
		scene.world().showSection(util.select().position(3, 1, 3), Direction.UP);
		scene.idle(10);
		scene.world().showSection(util.select().position(first), Direction.DOWN);
		scene.idle(15);
		fillCistern(scene, util.select().position(1, 2, 3), 8000);
		fillChannel(scene, util.select().fromTo(2, 2, 3, 3, 2, 3), 600);

		scene.overlay().showText(80)
			.text("An Aqueduct Outlet is a channel with a bronze spout in its floor. It fills whatever stands below it")
			.pointAt(util.vector().topOf(first))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.overlay().showText(80)
			.text("Below it can stand a barrel, a Create basin or fluid tank, a TFC barrel, or any other block that holds fluid")
			.pointAt(util.vector().centerOf(3, 1, 3))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(4, 1, 2, 6, 1, 4).substract(util.select().position(5, 1, 3)), Direction.UP);
		scene.world().showSection(util.select().position(4, 2, 3), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(second), Direction.DOWN);
		scene.idle(15);
		fillChannel(scene, util.select().fromTo(4, 2, 3, 5, 2, 3), 600);
		scene.idle(20);
		scene.world().setBlock(util.grid().at(5, 1, 3), Blocks.WATER.defaultBlockState(), false);
		scene.world().showSection(util.select().position(5, 1, 3), Direction.DOWN);
		scene.overlay().showText(90)
			.text("With nothing below, it collects a bucketful and keeps a real water source block there, for a fountain, a pool or a farm")
			.pointAt(util.vector().centerOf(5, 1, 3))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);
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
		BlockPos cistern = f.at(4, 3, 4);
		BlockPos low = f.at(4, 3, 5);
		BlockPos high = f.at(4, 5, 1);
		Selection lowShafts = f.box(4, 3, 6, 4, 3, 8);
		Selection highShafts = f.box(4, 5, 2, 4, 5, 8);
		scene.world().showSection(f.box(2, 1, 7, 6, 1, 8).substract(f.pos(4, 1, 7)), Direction.UP);
		scene.idle(10);
		scene.world().showSection(f.box(4, 1, 6, 4, 2, 7), Direction.DOWN);
		scene.world().showSection(util.select().position(low), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(f.box(4, 1, 4, 4, 3, 4), Direction.DOWN);
		scene.idle(15);

		scene.overlay().showText(80)
			.text("A Cistern is a stone basin that holds 8 buckets. It sits between stages of a lift, or at the end of an aqueduct")
			.pointAt(util.vector().topOf(cistern))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.world().showSection(lowShafts, f.dir(Direction.NORTH));
		scene.idle(10);
		scene.world().setKineticSpeed(lowShafts.copy().add(util.select().position(low)), RPM);
		working(scene, low);
		fillCistern(scene, util.select().position(cistern), 4000);
		scene.overlay().showText(70)
			.text("The first screw lifts water from the pond and pours it into the cistern")
			.pointAt(util.vector().centerOf(f.at(4, 2, 6)))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(f.box(4, 3, 3, 4, 4, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(high), Direction.DOWN);
		scene.world().showSection(f.box(4, 1, 0, 4, 5, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showOutlineWithText(f.pos(4, 3, 3), 80)
			.text("Need more height? Stand the next lifter's bottom section beside the cistern. It draws from the cistern instead of a river")
			.pointAt(util.vector().centerOf(f.at(4, 3, 3)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);

		scene.world().showSection(highShafts, f.dir(Direction.NORTH));
		scene.idle(10);
		scene.world().setKineticSpeed(highShafts.copy().add(util.select().position(high)), RPM);
		working(scene, high);
		fillChannel(scene, f.pos(4, 5, 0), 500);
		scene.overlay().showText(70)
			.text("Stage after stage, the water climbs as high as you like")
			.pointAt(util.vector().centerOf(f.at(4, 5, 0)))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(f.box(2, 1, 4, 3, 3, 4), f.dir(Direction.EAST));
		scene.idle(15);
		scene.world().modifyBlock(f.at(3, 3, 4), s -> s.setValue(BlockStateProperties.POWERED, true), false);
		scene.world().modifyBlock(f.at(2, 3, 4), s -> s.setValue(BlockStateProperties.LIT, true), false);
		scene.overlay().showText(70)
			.text("A comparator reads how full the cistern is")
			.pointAt(util.vector().topOf(f.at(3, 3, 4)))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void arch(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("aqueduct_arch", "Aqueduct Arches");
		scene.configureBasePlate(0, 0, 7);
		scene.showBasePlate();
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(0, 1, 3, 0, 2, 3).add(util.select().fromTo(2, 1, 3, 2, 2, 3))
			.add(util.select().fromTo(5, 1, 3, 5, 2, 3)), Direction.UP);
		scene.idle(15);
		scene.world().showSection(util.select().position(1, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("Aqueduct Arches carry an aqueduct across a valley. One arch spans a one block opening")
			.pointAt(util.vector().centerOf(1, 2, 3))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(3, 2, 3, 4, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("Place a second arch beside it on the same line and the two pair up to span two blocks")
			.pointAt(util.vector().centerOf(4, 2, 3))
			.placeNearTarget();
		scene.idle(90);

		BlockPos single = util.grid().at(1, 2, 3);
		scene.overlay().showControls(util.vector().blockSurface(single, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
			.withItem(AllItems.WRENCH.asStack());
		scene.idle(10);
		scene.world().cycleBlockProperty(single, ArchBlock.SHAPE);
		scene.idle(20);
		scene.world().cycleBlockProperty(single, ArchBlock.SHAPE);
		scene.idle(20);
		scene.world().cycleBlockProperty(single, ArchBlock.SHAPE);
		scene.overlay().showText(70)
			.text("A Create wrench cycles an arch's shape by hand")
			.pointAt(util.vector().blockSurface(single, Direction.NORTH))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(0, 3, 3, 5, 3, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(60)
			.text("Arches are only for looks: lay the channels along the top")
			.pointAt(util.vector().topOf(3, 3, 3))
			.placeNearTarget();
		scene.idle(70);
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
	}

	private static void working(CreateSceneBuilder scene, BlockPos head) {
		scene.world().modifyBlockEntity(head, LifterHeadBlockEntity.class, be -> be.showForPonder(new FluidStack(Fluids.WATER, 1)));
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

	private static void fillChannel(CreateSceneBuilder scene, Selection sel, int amount) {
		scene.world().modifyBlockEntityNBT(sel, ChannelBlockEntity.class, nbt -> {
			nbt.put("Tank", water(amount));
			nbt.putInt("Dist", 0);
		});
	}

	private static void fillCistern(CreateSceneBuilder scene, Selection sel, int amount) {
		scene.world().modifyBlockEntityNBT(sel, CisternBlockEntity.class, nbt -> nbt.put("Tank", water(amount)));
	}
}
