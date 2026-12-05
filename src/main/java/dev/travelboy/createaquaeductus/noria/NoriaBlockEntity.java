package dev.travelboy.createaquaeductus.noria;

import dev.travelboy.createaquaeductus.api.AquaeductusEvents;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import dev.travelboy.createaquaeductus.book.WaterworksTrigger;
import dev.travelboy.createaquaeductus.data.AqAqueducts;
import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The noria's hub. Once a second it checks that the wheel's disc is clear and that moving water runs under its bottom; while
 * it turns it fills a small tank with {@code flow} mB a tick and empties it into a TerraFirmaCraft aqueduct or a fluid
 * handler beside the top of the wheel. It needs no Create rotation: the stream turns it, in the stream's direction.
 */
public class NoriaBlockEntity extends BlockEntity implements IHaveGoggleInformation {
	public enum Status {
		TURNING, NO_CURRENT, BLOCKED, NO_OUTLET;

		public String key() {
			return "createaquaeductus.noria." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private final FluidTank tank = new FluidTank(1000, AqFluids::isLiftable) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};
	private Fluid riverFluid = Fluids.EMPTY;
	private Status status = Status.NO_CURRENT;
	private double carry;
	private int worldDrawn;
	/** A lifting hook (KubeJS) stopped the last intake: an aqueduct beside the wheel is not fed meanwhile. */
	private boolean heldByHook;
	private int checkCooldown;
	/** +1 when the stream under the wheel runs along {@link #across()}, -1 against it. Synced. */
	private int spin = 1;
	/** Which side along the axle the pots empty to: +1, -1, or 0 for none. Synced. */
	private int outletSide;
	private double flowSum;

	// client
	private float angle, lastAngle;
	private float clientRpm;

	public NoriaBlockEntity(BlockPos pos, BlockState state) {
		super(AqBlockEntities.NORIA.get(), pos, state);
	}

	public Direction.Axis axis() {
		return getBlockState().getValue(NoriaBlock.AXIS);
	}

	/** The horizontal direction within the wheel's plane. */
	public Direction across() {
		return axis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
	}

	public Status status() {
		return status;
	}

	/** What the pots carry, for drawing: the fluid in the wheel's tank, or plain water before it has any. */
	public FluidStack shownFluid() {
		return tank.isEmpty() ? new FluidStack(Fluids.WATER, 1000) : tank.getFluid();
	}

	public boolean isTurning() {
		return status == Status.TURNING || status == Status.NO_OUTLET;
	}

	/**
	 * The sign of the wheel's turn in the renderer's frame (axle along +Z, turning about it), chosen so the bottom of the
	 * wheel moves downstream: the current pushes the paddles, and the pots climb the downstream side.
	 */
	public int wheelSign() {
		return axis() == Direction.Axis.Z ? spin : -spin;
	}

	/** Which way along the axle the top pots pour (+1 = positive axis direction), or 0 when there is no outlet. */
	public int outletSide() {
		return outletSide;
	}

	public float renderAngle(float partial) {
		return lastAngle + (angle - lastAngle) * partial;
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, NoriaBlockEntity be) {
		be.lastAngle = be.angle;
		if (be.status == Status.TURNING || be.status == Status.NO_OUTLET) {
			be.angle += be.wheelSign() * be.clientRpm * 360f / 1200f;
			if (be.angle > 360) {
				be.angle -= 360;
				be.lastAngle -= 360;
			} else if (be.angle < 0) {
				be.angle += 360;
				be.lastAngle += 360;
			}
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, NoriaBlockEntity be) {
		be.tickServer(level, pos);
	}

	private void tickServer(Level level, BlockPos pos) {
		AqStats.Noria stats = AqStats.noria();
		Status before = status;
		int spinBefore = spin, sideBefore = outletSide;
		if (--checkCooldown <= 0) {
			checkCooldown = 20;
			if (!discClear(level, pos)) {
				status = Status.BLOCKED;
				riverFluid = Fluids.EMPTY;
			} else {
				flowSum = 0;
				riverFluid = current(level, pos, stats.minCurrentBlocks());
				status = riverFluid == Fluids.EMPTY ? Status.NO_CURRENT : Status.TURNING;
				if (Math.abs(flowSum) > 1.0e-3)
					spin = flowSum > 0 ? 1 : -1;
			}
		}

		boolean turning = status == Status.TURNING || status == Status.NO_OUTLET;
		if (turning) {
			carry += stats.flow();
			int want = (int) carry;
			carry -= want;
			if (want > 0 && AquaeductusEvents.hasListeners()) {
				want = AquaeductusEvents.lifting((ServerLevel) level, pos, "noria", riverFluid, want);
				heldByHook = want == 0;
			}
			if (want > 0 && (tank.isEmpty() || tank.getFluid().getFluid().isSame(riverFluid))) {
				int got = tank.fill(new FluidStack(riverFluid, want), IFluidHandler.FluidAction.EXECUTE);
				if (stats.drainWorldWater()) {
					// the pack wants the river used up: one source block under the wheel per bucket lifted
					worldDrawn += got;
					while (worldDrawn >= 1000) {
						worldDrawn -= 1000;
						dev.travelboy.createaquaeductus.lifter.Intake.removeOneSource(level, pos.below(3), java.util.Set.of(), riverFluid);
					}
				}
			}
			Direction aqueductSide = feedAqueduct(level, pos, true, !heldByHook);
			IFluidHandler out = aqueductSide != null ? null : outlet(level, pos);
			if (aqueductSide != null) {
				tank.setFluid(FluidStack.EMPTY); // the aqueduct carries all the pots bring up
			} else if (out != null && !tank.isEmpty()) {
				int moved = out.fill(tank.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
				if (moved > 0)
					tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
			}
			status = out == null && aqueductSide == null ? Status.NO_OUTLET : Status.TURNING;
		} else {
			heldByHook = false;
			feedAqueduct(level, pos, false, false);
		}
		if (status != before || spin != spinBefore || outletSide != sideBefore) {
			AquaeductusEvents.statusChanged((ServerLevel) level, pos, "noria", before, status);
			if (status == Status.TURNING && before != Status.NO_OUTLET)
				WaterworksTrigger.fireNear(level, pos, "noria_turning");
			sync(level, pos);
		}
	}

	private void sync(Level level, BlockPos pos) {
		setChanged();
		level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
	}

	/** The wheel's disc (radius 3 around the hub, in the plane across the axle) must hold no solid blocks. */
	private boolean discClear(Level level, BlockPos pos) {
		Direction across = across();
		for (int a = -NoriaBlock.RADIUS; a <= NoriaBlock.RADIUS; a++)
			for (int b = -NoriaBlock.RADIUS; b <= NoriaBlock.RADIUS; b++) {
				if ((a == 0 && b == 0) || a * a + b * b > 12)
					continue;
				BlockPos p = pos.relative(across, a).above(b);
				BlockState s = level.getBlockState(p);
				if (!s.getCollisionShape(level, p).isEmpty() && s.getFluidState().isEmpty())
					return false;
			}
		return true;
	}

	/** The fluid of moving water under the wheel's bottom (3 blocks below the hub), or EMPTY. */
	private Fluid current(Level level, BlockPos pos, int minBlocks) {
		Direction across = across();
		Fluid found = Fluids.EMPTY;
		int count = 0;
		for (int a = -1; a <= 1; a++) {
			for (int dy = 3; dy <= 4; dy++) {
				BlockPos p = pos.relative(across, a).below(dy);
				FluidState fs = level.getFluidState(p);
				Fluid f = AqFluids.collected(fs);
				if (f == Fluids.EMPTY || !AqFluids.hasCurrent(level, p, fs))
					continue;
				var flow = fs.getFlow(level, p);
				flowSum += flow.x * across.getStepX() + flow.z * across.getStepZ();
				if (found == Fluids.EMPTY)
					found = f;
				if (found.isSame(f)) {
					count++;
					break;
				}
			}
		}
		return count >= minBlocks ? found : Fluids.EMPTY;
	}

	/**
	 * A TerraFirmaCraft aqueduct beside the top of the wheel, on either side along the axle: while {@code turning} the wheel
	 * keeps it full (the pots pour into its open end) unless {@code feed} is false, otherwise it lets it empty. Returns the side it feeds, or null.
	 */
	@Nullable
	private Direction feedAqueduct(Level level, BlockPos pos, boolean turning, boolean feed) {
		Direction fed = null;
		for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
			Direction side = Direction.fromAxisAndDirection(axis(), ad);
			BlockPos p = pos.above(NoriaBlock.OUTLET_HEIGHT).relative(side);
			if (!AqAqueducts.isAqueduct(level.getBlockState(p)))
				continue;
			Fluid fluid = riverFluid == Fluids.EMPTY ? Fluids.WATER : riverFluid;
			if (turning && feed && fed == null && AqAqueducts.feed(level, p, side.getOpposite(), fluid, pos, "noria"))
				fed = side;
			else
				AqAqueducts.stopFeeding(level, p, side.getOpposite());
		}
		// stop the aqueduct's open end towards the wheel from pouring back down through it
		AqAqueducts.stopper(level, pos.above(NoriaBlock.OUTLET_HEIGHT), fed != null);
		Direction shown = fed;
		if (shown == null && turning)
			for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
				Direction side = Direction.fromAxisAndDirection(axis(), ad);
				BlockPos p = pos.above(NoriaBlock.OUTLET_HEIGHT).relative(side);
				if (AqFluids.handler(level, p, side.getOpposite()) != null || AqAqueducts.isAqueduct(level.getBlockState(p))) {
					shown = side;
					break;
				}
			}
		outletSide = shown == null ? 0 : shown.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
		return fed;
	}

	/** Where the pots empty: a tank at hub + 3 up, beside the wheel on either side along the axle. */
	@Nullable
	private IFluidHandler outlet(Level level, BlockPos pos) {
		for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
			Direction side = Direction.fromAxisAndDirection(axis(), ad);
			BlockPos p = pos.above(NoriaBlock.OUTLET_HEIGHT).relative(side);
			IFluidHandler h = AqFluids.handler(level, p, side.getOpposite());
			if (h != null)
				return h;
		}
		return null;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		tooltip.add(Component.literal("    ").append(Component.translatable("block.createaquaeductus.noria")).withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal("     ").append(Component.translatable(status.key()))
			.withStyle(status == Status.TURNING ? ChatFormatting.AQUA : ChatFormatting.GOLD));
		tooltip.add(Component.literal("     ").append(Component.translatable("createaquaeductus.goggles.lift", NoriaBlock.RADIUS + NoriaBlock.OUTLET_HEIGHT))
			.withStyle(ChatFormatting.DARK_GRAY));
		return true;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
		tag.putInt("Status", status.ordinal());
		tag.putFloat("Rpm", AqStats.noria().rpm());
		tag.putByte("Spin", (byte) spin);
		tag.putByte("OutletSide", (byte) outletSide);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		tank.readFromNBT(registries, tag.getCompound("Tank"));
		status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
		clientRpm = tag.getFloat("Rpm");
		spin = tag.contains("Spin") && tag.getByte("Spin") < 0 ? -1 : 1;
		outletSide = tag.getByte("OutletSide");
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		saveAdditional(tag, registries);
		return tag;
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
