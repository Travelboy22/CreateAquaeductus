package dev.travelboy.createaquaeductus.aqueduct;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * The cistern's water: one tank (capacity from {@code AqStats.cistern()}) open to pipes on every side. It sends its level to
 * the client only when it changes enough to see, and gives comparators a signal for how full it is.
 */
public class CisternBlockEntity extends BlockEntity {
	private final FluidTank tank = new FluidTank(8000, AqFluids::isLiftable) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			changed = true;
		}
	};
	private boolean changed;
	private int syncedAmount = -1;
	private float shownLevel, lastShownLevel;

	public CisternBlockEntity(BlockPos pos, BlockState state) {
		super(AqBlockEntities.CISTERN.get(), pos, state);
	}

	public FluidTank tank() {
		return tank;
	}

	public float renderLevel(float partial) {
		return lastShownLevel + (shownLevel - lastShownLevel) * partial;
	}

	public FluidStack fluid() {
		return tank.getFluid();
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, CisternBlockEntity be) {
		be.lastShownLevel = be.shownLevel;
		float target = be.tank.isEmpty() ? 0 : Math.min(1f, be.tank.getFluidAmount() / (float) be.tank.getCapacity());
		be.shownLevel += (target - be.shownLevel) * 0.2f;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CisternBlockEntity be) {
		int cap = AqStats.cistern().capacity();
		if (be.tank.getCapacity() != cap)
			be.tank.setCapacity(cap);
		if (!be.changed)
			return;
		int amount = be.tank.getFluidAmount();
		boolean edge = (amount == 0) != (be.syncedAmount == 0);
		if (edge || (Math.abs(amount - be.syncedAmount) >= cap / 50 && level.getGameTime() % 4 == 0)) {
			be.syncedAmount = amount;
			be.changed = false;
			level.sendBlockUpdated(pos, state, state, 2);
			level.updateNeighbourForOutputSignal(pos, state.getBlock());
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.putInt("Capacity", tank.getCapacity());
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		if (tag.contains("Capacity"))
			tank.setCapacity(Math.max(1000, tag.getInt("Capacity")));
		tank.readFromNBT(tag.getCompound("Tank"));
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

	private final LazyOptional<IFluidHandler> fluidCap = LazyOptional.of(() -> tank);

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable net.minecraft.core.Direction side) {
		if (cap == ForgeCapabilities.FLUID_HANDLER)
			return fluidCap.cast();
		return super.getCapability(cap, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		fluidCap.invalidate();
	}
}
