package dev.travelboy.createaquaeductus.aqueduct;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.createaquaeductus.book.WaterworksTrigger;
import dev.travelboy.createaquaeductus.data.AqFluids;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

/**
 * The water in one channel block.
 * <p>
 * Flow rules: water spreads to neighbouring channels on the same level by levelling out (it moves from fuller to emptier
 * channels), but only up to {@code max_level_run} blocks away from the place where it last entered or dropped. A channel
 * open towards a channel one block lower pours into it, and that resets the count: so a long aqueduct needs a gentle
 * slope, one step down every {@code max_level_run} blocks. Channels also pour into tanks beside them, and outlets pour into
 * whatever is below them.
 */
public class ChannelBlockEntity extends BlockEntity {
	public static final int NO_SOURCE = Integer.MAX_VALUE / 2;

	private final Tank tank = new Tank();
	/** Blocks of level channel between here and the nearest place water came in. */
	private int dist = NO_SOURCE;
	private int fedTicks;
	private int rotate;
	/** Outlet only: water collected towards the next source block it places. */
	private int pourPending;
	private long lastStepEvent = -1000;
	private net.minecraft.world.level.material.Fluid pourFluid = net.minecraft.world.level.material.Fluids.EMPTY;

	// client side
	private int syncedAmount = -1;
	private float shownLevel, lastShownLevel;
	private int clientCapacity = 1000;
	private FluidStack clientFluid = FluidStack.EMPTY;

	public ChannelBlockEntity(BlockPos pos, BlockState state) {
		super(AqBlockEntities.CHANNEL.get(), pos, state);
	}

	public IFluidHandler handler() {
		return tank;
	}

	public int dist() {
		return dist;
	}

	public FluidStack fluid() {
		return tank.getFluid();
	}

	public boolean isOutlet() {
		return getBlockState().getBlock() instanceof ChannelBlock c && c.outlet;
	}

	/** Fill level 0..1 for drawing. */
	public float renderLevel(float partial) {
		return lastShownLevel + (shownLevel - lastShownLevel) * partial;
	}

	public FluidStack renderFluid() {
		return clientFluid;
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, ChannelBlockEntity be) {
		be.lastShownLevel = be.shownLevel;
		float target = be.clientFluid.isEmpty() ? 0 : Math.min(1f, be.clientFluid.getAmount() / (float) be.clientCapacity);
		be.shownLevel += (target - be.shownLevel) * 0.2f;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ChannelBlockEntity be) {
		be.tickServer(level, pos, state);
	}

	private void tickServer(Level level, BlockPos pos, BlockState state) {
		AqStats.Aqueduct stats = AqStats.aqueduct();
		if (tank.getCapacity() != stats.channelCapacity())
			tank.setCapacity(stats.channelCapacity());

		if ((level.getGameTime() + pos.hashCode()) % 20 == 0) {
			BlockState updated = ChannelBlock.withConnections(level, pos, state);
			if (updated != state) {
				level.setBlock(pos, updated, 3);
				state = updated;
			}
		}

		// distance from the nearest inflow, over level channels
		if (fedTicks > 0) {
			fedTicks--;
			dist = 0;
		} else {
			int best = NO_SOURCE;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (!state.getValue(ChannelBlock.SIDES.get(d)))
					continue;
				if (level.getBlockEntity(pos.relative(d)) instanceof ChannelBlockEntity n && !n.tank.isEmpty()
						&& (tank.isEmpty() || n.tank.getFluid().getFluid().isSame(tank.getFluid().getFluid())))
					best = Math.min(best, n.dist + 1);
			}
			dist = Math.min(best, NO_SOURCE);
		}

		if (!tank.isEmpty()) {
			if (isOutlet())
				pourDown(level, pos, stats);
			spread(level, pos, state, stats);
		}
		syncIfNeeded(level, pos, state);
	}

	private void pourDown(Level level, BlockPos pos, AqStats.Aqueduct stats) {
		BlockPos below = pos.below();
		IFluidHandler target = AqFluids.handler(level, below, Direction.UP);
		if (target != null) {
			FluidStack offer = AqFluids.withAmount(tank.getFluid(), Math.min(stats.outletPourRate(), tank.getFluidAmount()));
			int filled = target.fill(offer, IFluidHandler.FluidAction.EXECUTE);
			if (filled > 0)
				tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
			return;
		}
		if (!stats.outletPlacesSources())
			return;
		// Collect a bucketful in the spout, then make (or refill) a source block below. A source that is already there
		// is left alone and costs nothing.
		net.minecraft.world.level.material.Fluid fluid = tank.getFluid().getFluid();
		var there = level.getFluidState(below);
		if (there.isSource() && there.getType().isSame(fluid))
			return;
		if (pourPending > 0 && !pourFluid.isSame(fluid))
			pourPending = 0;
		pourFluid = fluid;
		int take = Math.min(Math.min(stats.outletPourRate(), tank.getFluidAmount()), 1000 - pourPending);
		if (take > 0) {
			tank.drain(take, IFluidHandler.FluidAction.EXECUTE);
			pourPending += take;
		}
		if (pourPending >= 1000 && AqFluids.placeSource(level, below, fluid)) {
			pourPending -= 1000;
			WaterworksTrigger.fireNear(level, pos, "fountain");
		}
	}

	private void spread(Level level, BlockPos pos, BlockState state, AqStats.Aqueduct stats) {
		rotate = (rotate + 1) & 3;
		for (int i = 0; i < 4 && !tank.isEmpty(); i++) {
			Direction d = Direction.from2DDataValue((i + rotate) & 3);
			if (!state.getValue(ChannelBlock.SIDES.get(d)))
				continue;
			BlockPos n = pos.relative(d);
			BlockEntity nbe = level.getBlockEntity(n);
			if (nbe instanceof ChannelBlockEntity other) {
				// level neighbour: even out, within the allowed run
				if (dist >= stats.maxLevelRun())
					continue;
				if (!other.tank.isEmpty() && !other.tank.getFluid().getFluid().isSame(tank.getFluid().getFluid()))
					continue;
				int diff = tank.getFluidAmount() - other.tank.getFluidAmount();
				int move = Math.min(stats.transferRate(), diff / 2);
				if (move <= 0)
					continue;
				int filled = other.tank.fillInternal(AqFluids.withAmount(tank.getFluid(), move));
				tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
			} else if (nbe == null && level.getBlockEntity(n.below()) instanceof ChannelBlockEntity lower) {
				// cascade: pour over the edge into the channel one block down
				FluidStack offer = AqFluids.withAmount(tank.getFluid(), Math.min(stats.transferRate(), tank.getFluidAmount()));
				int filled = lower.tank.fill(offer, IFluidHandler.FluidAction.EXECUTE);
				tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
				if (filled > 0 && level.getGameTime() - lastStepEvent > 200) {
					lastStepEvent = level.getGameTime();
					WaterworksTrigger.fireNear(level, pos, "aqueduct_step");
				}
			} else if (nbe != null) {
				IFluidHandler target = AqFluids.handler(level, n, d.getOpposite());
				if (target == null)
					continue;
				FluidStack offer = AqFluids.withAmount(tank.getFluid(), Math.min(stats.transferRate(), tank.getFluidAmount()));
				int filled = target.fill(offer, IFluidHandler.FluidAction.EXECUTE);
				if (filled > 0)
					tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
			}
		}
	}

	private void syncIfNeeded(Level level, BlockPos pos, BlockState state) {
		int amount = tank.getFluidAmount();
		boolean big = Math.abs(amount - syncedAmount) >= Math.max(1, tank.getCapacity() / 20);
		boolean edge = (amount == 0) != (syncedAmount == 0);
		if (edge || (big && (level.getGameTime() + pos.hashCode()) % 4 == 0)) {
			syncedAmount = amount;
			setChanged();
			level.sendBlockUpdated(pos, state, state, 2);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.put("Tank", tank.writeToNBT(new CompoundTag()));
		tag.putInt("Dist", Math.min(dist, 1_000_000));
		tag.putInt("Capacity", tank.getCapacity());
		if (pourPending > 0) {
			tag.putInt("PourPending", pourPending);
			tag.putString("PourFluid", net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(pourFluid).toString());
		}
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		tank.readFromNBT(tag.getCompound("Tank"));
		dist = tag.contains("Dist") ? tag.getInt("Dist") : NO_SOURCE;
		if (tag.contains("Capacity"))
			clientCapacity = Math.max(1, tag.getInt("Capacity"));
		clientFluid = tank.getFluid().copy();
		pourPending = tag.getInt("PourPending");
		pourFluid = tag.contains("PourFluid")
			? net.minecraft.core.registries.BuiltInRegistries.FLUID.get(new net.minecraft.resources.ResourceLocation(tag.getString("PourFluid")))
			: net.minecraft.world.level.material.Fluids.EMPTY;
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

	/** The channel's water. Filling from outside counts as an inflow (it resets the level-run count). */
	private final class Tank extends net.minecraftforge.fluids.capability.templates.FluidTank {
		Tank() {
			super(1000, AqFluids::isLiftable);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			int filled = super.fill(resource, action);
			// Any real attempt to pour water in counts as an inflow, even when this channel is full and takes nothing:
			// a full line must keep knowing where its water comes from.
			if (action.execute() && AqFluids.isLiftable(resource))
				fedTicks = 20;
			return filled;
		}

		/** Spreading between level channels: does not count as an inflow. */
		int fillInternal(FluidStack resource) {
			return super.fill(resource, FluidAction.EXECUTE);
		}

		@Override
		protected void onContentsChanged() {
			setChanged();
		}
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
