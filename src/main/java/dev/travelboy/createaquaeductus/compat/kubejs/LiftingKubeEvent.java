package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.level.KubeLevelEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** {@code AquaeductusEvents.lifting}: read or change how much water a machine takes this tick, or cancel it. */
public class LiftingKubeEvent implements KubeLevelEvent {
	private final ServerLevel level;
	private final BlockPos pos;
	private final String machine;
	private final Fluid fluid;
	private int amount;

	public LiftingKubeEvent(ServerLevel level, BlockPos pos, String machine, Fluid fluid, int amount) {
		this.level = level;
		this.pos = pos;
		this.machine = machine;
		this.fluid = fluid;
		this.amount = amount;
	}

	@Override public Level getLevel() { return level; }
	/** The lifter's head or the noria's hub. */
	public BlockPos getPos() { return pos; }
	/** archimedes_screw, chain_pump, bucket_chain or noria. */
	public String getMachine() { return machine; }
	public Fluid getFluid() { return fluid; }
	/** Millibuckets it is about to take this tick. */
	public int getAmount() { return amount; }
	public void setAmount(int amount) { this.amount = Math.max(0, amount); }
}
