package dev.travelboy.createaquaeductus.noria;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import dev.travelboy.createaquaeductus.book.WaterworksTrigger;
import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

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
	private int checkCooldown;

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

	public float renderAngle(float partial) {
		return lastAngle + (angle - lastAngle) * partial;
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, NoriaBlockEntity be) {
		be.lastAngle = be.angle;
		if (be.status == Status.TURNING || be.status == Status.NO_OUTLET) {
			be.angle += be.clientRpm * 360f / 1200f;
			if (be.angle > 360) {
				be.angle -= 360;
				be.lastAngle -= 360;
			}
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, NoriaBlockEntity be) {
		be.tickServer(level, pos);
	}

	private void tickServer(Level level, BlockPos pos) {
		AqStats.Noria stats = AqStats.noria();
		Status before = status;
		if (--checkCooldown <= 0) {
			checkCooldown = 20;
			if (!discClear(level, pos)) {
				status = Status.BLOCKED;
				riverFluid = Fluids.EMPTY;
			} else {
				riverFluid = current(level, pos, stats.minCurrentBlocks());
				status = riverFluid == Fluids.EMPTY ? Status.NO_CURRENT : Status.TURNING;
			}
		}

		boolean turning = status == Status.TURNING || status == Status.NO_OUTLET;
		if (turning) {
			carry += stats.flow();
			int want = (int) carry;
			carry -= want;
			if (want > 0 && (tank.isEmpty() || tank.getFluid().getFluid().isSame(riverFluid)))
				tank.fill(new FluidStack(riverFluid, want), IFluidHandler.FluidAction.EXECUTE);
			IFluidHandler out = outlet(level, pos);
			if (out != null && !tank.isEmpty()) {
				int moved = out.fill(tank.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
				if (moved > 0)
					tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
			}
			status = out == null ? Status.NO_OUTLET : Status.TURNING;
		}
		if (status != before) {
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

	/** Where the pots empty: a tank at hub + 3 up, beside the wheel on either side along the axle. */
	@Nullable
	private IFluidHandler outlet(Level level, BlockPos pos) {
		for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
			Direction side = Direction.fromAxisAndDirection(axis(), ad);
			BlockPos p = pos.above(NoriaBlock.RADIUS).relative(side);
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
		tooltip.add(Component.literal("     ").append(Component.translatable("createaquaeductus.goggles.lift", NoriaBlock.RADIUS * 2))
			.withStyle(ChatFormatting.DARK_GRAY));
		return true;
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.putInt("Status", status.ordinal());
		tag.putFloat("Rpm", AqStats.noria().rpm());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		tank.readFromNBT(tag.getCompound("Tank"));
		status = Status.values()[Math.floorMod(tag.getInt("Status"), Status.values().length)];
		clientRpm = tag.getFloat("Rpm");
	}

	@Override
	public CompoundTag getUpdateTag() {
		CompoundTag tag = new CompoundTag();
		saveAdditional(tag);
		return tag;
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The wheel reaches 3 blocks out from the hub. */
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox() {
		return new net.minecraft.world.phys.AABB(worldPosition).inflate(NoriaBlock.RADIUS + 1);
	}
}
