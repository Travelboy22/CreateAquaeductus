package dev.travelboy.createaquaeductus.lifter;

import dev.travelboy.createaquaeductus.api.AquaeductusEvents;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import dev.travelboy.createaquaeductus.book.WaterworksTrigger;
import dev.travelboy.createaquaeductus.data.AqAqueducts;
import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * The head of a lifter (screw, chain pump or bucket chain): the Create kinetic block that does all the work. Once a second it
 * scans the body of segment blocks below and behind it and looks for water at the bottom end ({@link Intake}). Every tick
 * that it turns the right way it takes {@code flow_per_rpm * RPM} mB into a small tank and pours that out of its front: into
 * a TerraFirmaCraft aqueduct (which it keeps full), or into any fluid handler. Its stress impact grows with the height.
 * The status, the fluid and the flow are synced to the client for the renderer and the goggle tooltip.
 */
public class LifterHeadBlockEntity extends KineticBlockEntity {
	public enum Status {
		WORKING, NO_ROTATION, NO_BODY, TOO_TALL, NO_WATER, NO_OUTLET, OUTLET_FULL, OVERSTRESSED, BACKWARDS, OBSTRUCTED;

		public String key() {
			return "createaquaeductus.status." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int TANK = 1000;

	private final FluidTank tank = new FluidTank(TANK, AqFluids::isLiftable) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	/** What other blocks see on the front face: they may drain it, never fill it. */
	public final IFluidHandler output = new IFluidHandler() {
		@Override public int getTanks() { return 1; }
		@Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
		@Override public int getTankCapacity(int t) { return TANK; }
		@Override public boolean isFluidValid(int t, FluidStack s) { return false; }
		@Override public int fill(FluidStack s, FluidAction a) { return 0; }
		@Override public FluidStack drain(FluidStack s, FluidAction a) { return tank.drain(s, a); }
		@Override public FluidStack drain(int max, FluidAction a) { return tank.drain(max, a); }
	};

	/** The segments from the head down, in order (client and server). */
	private final List<BlockPos> body = new ArrayList<>();
	private Intake.Source source = Intake.Source.NONE;
	private int lift;
	private int scanCooldown;
	/** A screw whose tube would pass through a solid block (see {@link #obstructed}). */
	private boolean blocked;
	private double flowCarry;
	private int worldDrawn;
	private int pourTicks;
	/** A lifting hook (KubeJS) stopped the last intake: an aqueduct in front is not fed meanwhile. */
	private boolean heldByHook;

	// sent to the client
	private Status status = Status.NO_BODY;
	private float syncedImpact;
	private boolean pouring;
	private FluidStack shownFluid = FluidStack.EMPTY;
	private float lastFlowPerSecond;

	public LifterHeadBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public LifterKind kind() {
		return getBlockState().getBlock() instanceof LifterHeadBlock h ? h.kind : LifterKind.ARCHIMEDES_SCREW;
	}

	public Direction facing() {
		return getBlockState().getValue(LifterHeadBlock.HORIZONTAL_FACING);
	}

	public List<BlockPos> body() {
		return body;
	}

	public Status status() {
		return status;
	}

	public int lift() {
		return lift;
	}

	public boolean isPouring() {
		return pouring;
	}

	public FluidStack shownFluid() {
		return shownFluid;
	}

	public FluidTank tank() {
		return tank;
	}

	/** For the Ponder scenes, which never run the server side: draw the machine as if it were lifting {@code fluid}. */
	public void showForPonder(FluidStack fluid) {
		status = Status.WORKING;
		pouring = true;
		shownFluid = AqFluids.withAmount(fluid, 1);
		lastFlowPerSecond = (float) (kind().stats().flowPerRpm() * Math.abs(getSpeed()) * 20);
	}

	@Override
	public void initialize() {
		scan();
		super.initialize();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (--scanCooldown <= 0) {
			scanCooldown = 20;
			scan();
		}
		if (!level.isClientSide)
			serverTick();
	}

	/** Walks the segments down from the head and checks the intake at the bottom. */
	private void scan() {
		if (level == null)
			return;
		LifterKind kind = kind();
		Direction facing = facing();
		body.clear();
		BlockPos pos = worldPosition;
		boolean upper = kind.headUpper();
		int limit = kind.stats().maxLift() * 2 + 4;
		for (int i = 0; i < limit + 64; i++) {
			BlockPos next = kind.next(pos, facing, upper);
			boolean nextUpper = kind.nextUpper(upper);
			BlockState s = level.getBlockState(next);
			if (!(s.getBlock() instanceof LifterSegmentBlock seg) || seg.kind != kind || s.getValue(LifterSegmentBlock.FACING) != facing
					|| (kind == LifterKind.CHAIN_PUMP && s.getValue(LifterSegmentBlock.UPPER) != nextUpper))
				break;
			body.add(next);
			pos = next;
			upper = nextUpper;
		}
		// a bucket chain may stand with its bottom end in a cistern or an aqueduct well, below its last shaft section
		if (kind == LifterKind.BUCKET_CHAIN) {
			BlockPos below = (body.isEmpty() ? worldPosition : body.get(body.size() - 1)).below();
			if (Intake.isSump(level.getBlockState(below)))
				body.add(below);
		}
		BlockPos bottom = body.isEmpty() ? worldPosition : body.get(body.size() - 1);
		lift = worldPosition.getY() - bottom.getY();

		if (level.isClientSide)
			return;
		// the chain pump draws its trough along its sections: make sure they know (they hide their own loose trough)
		if (kind == LifterKind.CHAIN_PUMP)
			for (BlockPos p : body) {
				BlockState s = level.getBlockState(p);
				if (s.hasProperty(LifterSegmentBlock.LINKED) && !s.getValue(LifterSegmentBlock.LINKED)) {
					level.setBlock(p, s.setValue(LifterSegmentBlock.LINKED, true), 2);
					level.scheduleTick(p, s.getBlock(), 40);
				}
			}
		Set<BlockPos> structure = new HashSet<>(body);
		structure.add(worldPosition);
		blocked = kind == LifterKind.ARCHIMEDES_SCREW ? obstructed(structure)
			: kind == LifterKind.CHAIN_PUMP && troughObstructed(structure);
		source = body.isEmpty() ? Intake.Source.NONE : Intake.find(level, bottom, structure, kind.stats().minWaterBlocks(), kind);

		float impact = computeImpact();
		if (impact != syncedImpact) {
			syncedImpact = impact;
			if (hasNetwork())
				getOrCreateNetwork().updateStressFor(this, impact);
			sendData();
		}
	}

	/**
	 * The screw's tube runs diagonally, so between each block of its body and the next it passes through the corners of
	 * the two blocks beside that step: the one under the upper block and the one over the lower block. It won't turn while
	 * anything solid stands there (the ground, a pillar): it would be grinding through it. Water and plants are fine.
	 */
	private boolean obstructed(Set<BlockPos> structure) {
		BlockPos prev = worldPosition;
		for (BlockPos next : body) {
			for (BlockPos corner : new BlockPos[] { prev.below(), next.above() }) {
				if (structure.contains(corner))
					continue;
				if (!level.getBlockState(corner).getCollisionShape(level, corner).isEmpty())
					return true;
			}
			prev = next;
		}
		return false;
	}

	/**
	 * The chain pump's trough runs straight at its slope, so in a lower-half section it sinks below the back of the block
	 * into the one underneath. It won't run while that block is solid (the bottom section is left out: the trough ends in
	 * its middle).
	 */
	private boolean troughObstructed(Set<BlockPos> structure) {
		for (int i = 0; i < body.size() - 1; i++) {
			BlockPos p = body.get(i);
			BlockState s = level.getBlockState(p);
			if (!s.hasProperty(LifterSegmentBlock.UPPER) || s.getValue(LifterSegmentBlock.UPPER))
				continue;
			BlockPos below = p.below();
			if (!structure.contains(below) && !level.getBlockState(below).getCollisionShape(level, below).isEmpty())
				return true;
		}
		return false;
	}

	private float computeImpact() {
		return (float) (kind().stats().stressPerBlock() * Math.max(1, lift));
	}

	@Override
	public float calculateStressApplied() {
		float impact = level != null && level.isClientSide ? syncedImpact : computeImpact();
		lastStressApplied = impact;
		return impact;
	}

	private void serverTick() {
		AqStats.Lifter stats = kind().stats();
		float speed = Math.abs(getSpeed());
		Status now;
		int moved = 0;
		FluidStack liftedNow = FluidStack.EMPTY;
		if (body.isEmpty())
			now = Status.NO_BODY;
		else if (lift > stats.maxLift())
			now = Status.TOO_TALL;
		else if (blocked)
			now = Status.OBSTRUCTED;
		else if (speed == 0)
			now = Status.NO_ROTATION;
		else if (isOverStressed())
			now = Status.OVERSTRESSED;
		else if (!liftsThisWay())
			now = Status.BACKWARDS;
		else if (source.fluid() == net.minecraft.world.level.material.Fluids.EMPTY)
			now = Status.NO_WATER;
		else
			now = Status.WORKING;

		if (now == Status.WORKING) {
			flowCarry += stats.flowPerRpm() * speed;
			int want = (int) flowCarry;
			flowCarry -= want;
			if (want > 0 && AquaeductusEvents.hasListeners()) {
				want = AquaeductusEvents.lifting((ServerLevel) level, worldPosition, kind().getSerializedName(), source.fluid(), want);
				heldByHook = want == 0;
			}
			boolean sameFluid = tank.isEmpty() || tank.getFluid().getFluid().isSame(source.fluid());
			int space = tank.getCapacity() - tank.getFluidAmount();
			if (sameFluid && want > 0 && space > 0) {
				FluidStack got = Intake.take(level, source, Math.min(want, space), false);
				if (got.isEmpty()) {
					scanCooldown = 0;
				} else {
					tank.fill(got, IFluidHandler.FluidAction.EXECUTE);
					liftedNow = got;
					if (!source.isStaged() && stats.drainWorldWater()) {
						worldDrawn += got.getAmount();
						while (worldDrawn >= 1000) {
							worldDrawn -= 1000;
							Set<BlockPos> structure = new HashSet<>(body);
							BlockPos bottom = body.get(body.size() - 1);
							Intake.removeOneSource(level, bottom, structure, got.getFluid());
						}
					}
				}
			}
		} else {
			flowCarry = 0;
			heldByHook = false;
		}

		Direction facing = facing();
		BlockPos front = kind().outlet(worldPosition, facing);
		if (AqAqueducts.isAqueduct(level.getBlockState(front))) {
			// A TerraFirmaCraft aqueduct in front: the running machine is the water source at its open end, and the line
			// carries everything it lifts. When the machine stops the aqueduct empties and the line drains.
			if (now == Status.WORKING && !heldByHook && AqAqueducts.feed(level, front, facing.getOpposite(), source.fluid(), worldPosition, kind().getSerializedName())) {
				moved = tank.getFluidAmount();
				tank.setFluid(FluidStack.EMPTY);
				// the aqueduct's open end under the head would spill there: stop it, where the chute runs
				AqAqueducts.stopper(level, worldPosition.below(), true);
			} else {
				AqAqueducts.stopFeeding(level, front, facing.getOpposite());
				AqAqueducts.stopper(level, worldPosition.below(), false);
				if (now == Status.WORKING && tank.getFluidAmount() >= tank.getCapacity())
					now = Status.NO_OUTLET;
			}
		} else if (!tank.isEmpty()) {
			IFluidHandler target = AqFluids.handler(level, front, facing.getOpposite());
			if (target != null) {
				moved = target.fill(tank.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
				if (moved > 0)
					tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
			} else if (now == Status.WORKING && tank.getFluidAmount() >= tank.getCapacity()) {
				now = Status.NO_OUTLET;
			}
			if (now == Status.WORKING && moved == 0 && pourTicks <= 1 && tank.getFluidAmount() >= tank.getCapacity())
				now = Status.OUTLET_FULL;
		}
		if (moved > 0)
			pourTicks = 10;
		else if (pourTicks > 0)
			pourTicks--;
		boolean pouringNow = pourTicks > 0;
		float flowPerSecond = now == Status.WORKING ? (float) (stats.flowPerRpm() * speed * 20) : 0;

		// what the client draws along the body: the tank often pours out in the same tick it fills, so use what was lifted
		FluidStack fluidNow = !tank.isEmpty() ? AqFluids.withAmount(tank.getFluid(), 1)
			: liftedNow.isEmpty() ? FluidStack.EMPTY : AqFluids.withAmount(liftedNow, 1);
		if (now != status || pouringNow != pouring || flowPerSecond != lastFlowPerSecond
				|| !fluidNow.isFluidEqual(shownFluid)) {
			if (now == Status.WORKING && status != Status.WORKING) {
				WaterworksTrigger.fireNear(level, worldPosition, "water_lifted");
				if (lift >= 10)
					WaterworksTrigger.fireNear(level, worldPosition, "lifted_high");
				if (source.isStaged())
					WaterworksTrigger.fireNear(level, worldPosition, "staged_lift");
			}
			AquaeductusEvents.statusChanged((ServerLevel) level, worldPosition, kind().getSerializedName(), status, now);
			status = now;
			pouring = pouringNow;
			lastFlowPerSecond = flowPerSecond;
			if (!fluidNow.isEmpty() || !pouringNow)
				shownFluid = fluidNow.isEmpty() ? shownFluid : fluidNow;
			sendData();
		}
	}

	/**
	 * The screw lifts whichever way it turns (its flights suit its turning). The chain pump only lifts when its paddles climb
	 * the trough; the bucket chain only when its buckets rise at the back and tip forward over the drum, into the outlet.
	 */
	public boolean liftsThisWay() {
		return switch (kind()) {
			case ARCHIMEDES_SCREW -> true;
			case CHAIN_PUMP -> chainSign() * getSpeed() > 0;
			// the buckets must rise at the back, so they tip forward over the drum, out of the front of the head
			case BUCKET_CHAIN -> chainSign() * getSpeed() < 0;
		};
	}

	/**
	 * +1 or -1: the sign that turns Create's rotation about the positive cross axis into rotation about the renderer's
	 * cross axis (+X after turning to look down the body).
	 */
	public int chainSign() {
		return facing().getClockWise().getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.putDouble("FlowCarry", flowCarry);
		tag.putInt("WorldDrawn", worldDrawn);
		if (clientPacket) {
			tag.putInt("Status", status.ordinal());
			tag.putFloat("Impact", syncedImpact);
			tag.putBoolean("Pouring", pouring);
			tag.putFloat("FlowPerSecond", lastFlowPerSecond);
			if (!shownFluid.isEmpty())
				tag.put("ShownFluid", shownFluid.writeToNBT(new CompoundTag()));
		}
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		tank.readFromNBT(tag.getCompound("Tank"));
		flowCarry = tag.getDouble("FlowCarry");
		worldDrawn = tag.getInt("WorldDrawn");
		if (clientPacket) {
			status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
			syncedImpact = tag.getFloat("Impact");
			pouring = tag.getBoolean("Pouring");
			lastFlowPerSecond = tag.getFloat("FlowPerSecond");
			shownFluid = tag.contains("ShownFluid") ? FluidStack.loadFluidStackFromNBT(tag.getCompound("ShownFluid")) : FluidStack.EMPTY;
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		tooltip.add(Component.literal("    ").append(Component.translatable("block.createaquaeductus." + kind().getSerializedName()))
			.withStyle(ChatFormatting.GRAY));
		ChatFormatting statusColor = status == Status.WORKING ? ChatFormatting.AQUA : ChatFormatting.GOLD;
		tooltip.add(Component.literal("     ").append(Component.translatable(status.key())).withStyle(statusColor));
		tooltip.add(Component.literal("     ").append(Component.translatable("createaquaeductus.goggles.lift", lift))
			.withStyle(ChatFormatting.DARK_GRAY));
		if (lastFlowPerSecond > 0)
			tooltip.add(Component.literal("     ").append(Component.translatable("createaquaeductus.goggles.flow",
				Math.round(lastFlowPerSecond))).withStyle(ChatFormatting.DARK_GRAY));
		if (!shownFluid.isEmpty())
			tooltip.add(Component.literal("     ").append(shownFluid.getDisplayName()).withStyle(ChatFormatting.DARK_GRAY));
		return true;
	}

	private final LazyOptional<IFluidHandler> outputCap = LazyOptional.of(() -> output);

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side == facing()))
			return outputCap.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		outputCap.invalidate();
	}

	/** The renderer draws the whole body, which reaches well outside the head's block. */
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox() {
		net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(worldPosition).inflate(1);
		for (BlockPos p : body)
			box = box.minmax(new net.minecraft.world.phys.AABB(p).inflate(1));
		return box;
	}
}
